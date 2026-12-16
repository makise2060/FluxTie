package com.huanchengfly.tieba.post.utils

import android.util.LruCache
import com.huanchengfly.tieba.post.api.models.protos.User

/**
 * 轻量内存用户 IP 属地缓存：
 * - 主帖 `pb/page` 的 `user_list` 自带 `ip_address`，解析时顺手写入本缓存（零额外请求）；
 * - 楼层回复接口 `/c/f/pb/floor` 服务端不下发 `ip_address`，楼中楼页首帧直接命中缓存，
 *   未命中的用户异步去重补拉并记录负缓存（避免对无属地用户重复请求）（issue #47）。
 */
object UserIpCache {
    private val ipCache = LruCache<Long, String>(1024)
    private val queriedCache = LruCache<Long, Boolean>(1024)

    fun put(uid: Long, ipAddress: String?) {
        if (uid <= 0L) return
        val ip = ipAddress?.trim().orEmpty()
        if (ip.isNotEmpty()) {
            ipCache.put(uid, ip)
            queriedCache.put(uid, true)
        }
    }

    fun putUsers(users: Iterable<User?>) {
        for (user in users) {
            if (user != null) {
                put(user.id, user.ip_address)
            }
        }
    }

    fun get(uid: Long): String? = if (uid > 0L) ipCache.get(uid) else null

    fun isQueried(uid: Long): Boolean = uid > 0L && queriedCache.get(uid) == true

    fun markQueried(uid: Long) {
        if (uid > 0L) {
            queriedCache.put(uid, true)
        }
    }
}
