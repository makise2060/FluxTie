package com.huanchengfly.tieba.post.repository

import android.util.Log
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.MemePic
import com.huanchengfly.tieba.post.api.models.MemeShopPackage
import com.huanchengfly.tieba.post.api.models.MemeShopPic
import com.huanchengfly.tieba.post.models.database.MemeEmoticon
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.DatabaseUtil
import com.huanchengfly.tieba.post.utils.EmoticonManager
import com.huanchengfly.tieba.post.utils.MD5Util
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

/**
 * 贴吧个人表情包（收藏 / DIY）业务仓库。
 *
 * 协议要点：
 * - 拉取：`c/e/meme/getAllMeme`（cmd=1003351），返回收藏与 DIY 的全量数据
 * - 上传：`c/e/meme/collect`（收藏 cmd=1003339 / DIY cmd=1003532），全量覆盖，空列表传 "all_delete"
 * - 本地 sharpText：`#(meme,{collect_|diy_}{pkgId_}{picId},{w},{h},{md5})`
 * - 发送格式：官方客户端发帖前会将 `meme,collect_` / `meme,diy_` 替换为 `meme,`（lf6.c），
 *   即服务端只接受 `#(meme,{pkgId_}{picId},{w},{h},{md5})`（无类型前缀），md5 不变
 *   其中 md5 = MD5("meme,{idPart},{w},{h},7S6wbXjEKL9N").toLowerCase()
 */
object MemeRepository {
    private const val SIGN_SALT = "7S6wbXjEKL9N"
    private const val MEME_PREFIX = "#(meme,"
    private const val CACHE_TTL_MS = 5 * 60 * 1000L

    @Volatile
    private var lastSyncUid: String? = null
    @Volatile
    private var lastSyncAt: Long = 0L
    @Volatile
    private var shopCache: List<MemeShopPackage> = emptyList()
    @Volatile
    private var shopCacheAt: Long = 0L

    private val _collectedPackageIds = MutableStateFlow<Set<String>>(emptySet())
    val collectedPackageIds: StateFlow<Set<String>> = _collectedPackageIds.asStateFlow()

    /** 生成表情的本地标识（与 [MemeEmoticon] 的 type/pkgId/picId 对应），用于渲染时查找 URL */
    fun sharpKeyOf(m: MemeEmoticon): String {
        val idPart = idPartOf(m)
        return if (m.type == MemeEmoticon.TYPE_DIY) "diy_$idPart" else "collect_$idPart"
    }

    /** 构造发送用的表情文本（混入帖子 content 字段，无 collect_/diy_ 前缀） */
    fun buildSharpText(m: MemeEmoticon): String {
        val idPart = idPartOf(m)
        val md5 = MD5Util.toMd5("meme,$idPart,${m.width},${m.height},$SIGN_SALT").lowercase()
        return "$MEME_PREFIX$idPart,${m.width},${m.height},$md5)"
    }

    /** 构造官方商店表情包发送文本，同时将图片 URL 写入内存映射供输入框/帖内实时预览 */
    fun buildShopSharpText(pkgId: String, pic: MemeShopPic): String {
        val idPart = if (pkgId.isBlank() || pkgId == "0") pic.id else "${pkgId}_${pic.id}"
        val w = pic.width.takeIf { it > 0 } ?: 240
        val h = pic.height.takeIf { it > 0 } ?: 240
        val preview = pic.thumbnail?.takeIf { it.isNotBlank() } ?: pic.url
        EmoticonManager.registerMemeUrl(idPart, preview)
        val md5 = MD5Util.toMd5("meme,$idPart,$w,$h,$SIGN_SALT").lowercase()
        return "$MEME_PREFIX$idPart,$w,$h,$md5)"
    }

    /** 5 分钟 TTL 缓存同步个人云表情，打开回复表情面板时静默调用 */
    suspend fun syncCached(uid: String, force: Boolean = false): Result<Unit> {
        val now = System.currentTimeMillis()
        if (!force && lastSyncUid == uid && now - lastSyncAt < CACHE_TTL_MS) {
            return Result.success(Unit)
        }
        return sync(uid)
    }

    /** 5 分钟 TTL 缓存拉取官方表情包商店列表，已收藏表情包优先排序 */
    suspend fun loadShopCached(force: Boolean = false): Result<List<MemeShopPackage>> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!force && shopCache.isNotEmpty() && now - shopCacheAt < CACHE_TTL_MS) {
            return@withContext Result.success(sortShopPackages(shopCache))
        }
        runCatching {
            val raw = withTimeout(12_000L) {
                TiebaApi.getInstance().getMemeShopRawFlow().first().use { it.string() }
            }
            val list = parseShopPackages(raw)
            if (list.isNotEmpty()) {
                list.forEach { pkg ->
                    pkg.pics.forEach { pic ->
                        val idPart = if (pkg.id.isBlank() || pkg.id == "0") pic.id else "${pkg.id}_${pic.id}"
                        val preview = pic.thumbnail?.takeIf { it.isNotBlank() } ?: pic.url
                        EmoticonManager.registerMemeUrl(idPart, preview)
                    }
                }
                shopCache = list
                shopCacheAt = System.currentTimeMillis()
            }
            sortShopPackages(shopCache)
        }.onFailure { err ->
            Log.w("MemeRepository", "loadShopCached failed: ${err.message}", err)
        }.recoverCatching { err ->
            if (shopCache.isNotEmpty()) sortShopPackages(shopCache) else throw err
        }
    }

    private fun parseShopPackages(raw: String): List<MemeShopPackage> {
        val root = JSONObject(raw)
        val data = root.optJSONObject("data") ?: return emptyList()
        val arr = data.optJSONArray("package_list") ?: return emptyList()
        val out = ArrayList<MemeShopPackage>(arr.length())
        for (i in 0 until arr.length()) {
            val p = arr.optJSONObject(i) ?: continue
            val rawPics = p.optJSONArray("pics") ?: continue
            val pics = ArrayList<MemeShopPic>(rawPics.length())
            for (k in 0 until rawPics.length()) {
                val pic = rawPics.optJSONObject(k) ?: continue
                val picId = pic.optString("id", "").ifBlank { pic.optString("pic_id", "") }
                val url = pic.optString("url", "").ifBlank { pic.optString("pic_url", "") }
                if (picId.isBlank() || url.isBlank()) continue
                pics.add(
                    MemeShopPic(
                        id = picId,
                        url = url,
                        thumbnail = pic.optString("thumbnail", "").ifBlank { url },
                        width = pic.optString("width", "0").toIntOrNull() ?: pic.optInt("width", 0),
                        height = pic.optString("height", "0").toIntOrNull() ?: pic.optInt("height", 0),
                    )
                )
            }
            if (pics.isNotEmpty()) {
                out.add(
                    MemeShopPackage(
                        id = p.optString("id", ""),
                        name = p.optString("name", ""),
                        cover = p.optString("cover", ""),
                        num = p.optString("num", "").toIntOrNull() ?: p.optInt("num", pics.size),
                        pics = pics,
                    )
                )
            }
        }
        return out
    }

    private fun sortShopPackages(list: List<MemeShopPackage>): List<MemeShopPackage> {
        val collected = _collectedPackageIds.value
        if (collected.isEmpty()) return list
        val (mine, others) = list.partition { it.id in collected }
        return mine + others
    }

    /** 当前账号的表情列表 Flow（收集时自动刷新 EmoticonManager 内存映射） */
    fun memeFlow(uid: String): Flow<List<MemeEmoticon>> =
        DatabaseUtil.getMemeEmoticonFlow(uid)
            .onEach { EmoticonManager.updateMemeEmoticons(it) }

    /** 启动 / 切号时从本地数据库载入表情到内存映射 */
    suspend fun ensureLoaded() {
        val uid = AccountUtil.getUid() ?: return
        runCatching {
            EmoticonManager.updateMemeEmoticons(DatabaseUtil.getMemeEmoticons(uid))
        }
    }

    /** 从云端拉取全量表情并覆盖本地 */
    suspend fun sync(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val data = TiebaApi.getInstance().getAllMemeFlow().first().data
                ?: return@runCatching
            val items = buildList {
                data.picIds.forEachIndexed { index, pic ->
                    add(pic.toMemeEmoticon(uid, MemeEmoticon.TYPE_COLLECT, index))
                }
                data.diyPicIds.forEachIndexed { index, pic ->
                    add(pic.toMemeEmoticon(uid, MemeEmoticon.TYPE_DIY, index))
                }
            }
            val pkgSet = data.packageIds.split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() && it != "0" }
                .toSet()
            _collectedPackageIds.value = pkgSet
            DatabaseUtil.replaceMemeEmoticons(uid, items)
            EmoticonManager.updateMemeEmoticons(DatabaseUtil.getMemeEmoticons(uid))
            lastSyncUid = uid
            lastSyncAt = System.currentTimeMillis()
        }
    }

    /**
     * 添加收藏表情：先经 `c/e/meme/pic2idJson` 将图片 URL 换取表情 pic_id
     * （直接提交帖子图片的 picId 会因服务端不认识而失败），
     * 再上传（含新条目的全量列表），成功后落库。
     */
    suspend fun addMeme(
        uid: String,
        picUrl: String,
        thumbnail: String?,
        width: Int,
        height: Int,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val picInfo = TiebaApi.getInstance().pic2IdFlow(listOf(picUrl)).first()
                .emotionPics.firstOrNull()
                ?: throw IllegalStateException("获取表情信息失败")
            val item = MemeEmoticon(
                uid = uid,
                picId = picInfo.picId,
                picUrl = picInfo.picUrl.ifEmpty { picUrl },
                thumbnail = picInfo.thumbnail ?: thumbnail,
                width = picInfo.width.takeIf { it > 0 } ?: width,
                height = picInfo.height.takeIf { it > 0 } ?: height,
                type = MemeEmoticon.TYPE_COLLECT,
                orderId = -1,
            )
            val current = DatabaseUtil.getMemeEmoticons(uid, MemeEmoticon.TYPE_COLLECT)
            val newList = listOf(item) + current.filterNot { it.picId == item.picId }
            uploadList(uid, MemeEmoticon.TYPE_COLLECT, newList)
            DatabaseUtil.upsertMemeEmoticon(item)
            EmoticonManager.updateMemeEmoticons(DatabaseUtil.getMemeEmoticons(uid))
        }
    }

    /** 删除表情：先上传（不含被删条目的全量列表），成功后删除本地 */
    suspend fun removeMeme(uid: String, picId: String, type: Int): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val current = DatabaseUtil.getMemeEmoticons(uid, type)
                val newList = current.filterNot { it.picId == picId }
                uploadList(uid, type, newList)
                DatabaseUtil.deleteMemeEmoticon(uid, picId, type)
                EmoticonManager.updateMemeEmoticons(DatabaseUtil.getMemeEmoticons(uid))
            }
        }

    private suspend fun uploadList(uid: String, type: Int, items: List<MemeEmoticon>) {
        val picIds = items.map { it.picId }
        if (type == MemeEmoticon.TYPE_DIY) {
            TiebaApi.getInstance().collectDiyMemeFlow(picIds).first()
        } else {
            TiebaApi.getInstance().collectMemeFlow(picIds).first()
        }
    }

    private fun idPartOf(m: MemeEmoticon): String =
        if (m.pkgId.isEmpty()) m.picId else "${m.pkgId}_${m.picId}"

    private fun MemePic.toMemeEmoticon(uid: String, type: Int, orderId: Int) = MemeEmoticon(
        uid = uid,
        picId = picId,
        pkgId = pckId.takeIf { !it.isNullOrEmpty() && it != "0" }.orEmpty(),
        picUrl = picUrl,
        thumbnail = thumbnail,
        width = width,
        height = height,
        type = type,
        orderId = orderId,
    )
}
