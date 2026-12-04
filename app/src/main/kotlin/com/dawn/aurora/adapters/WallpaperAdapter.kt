package com.dawn.aurora.adapters

import android.content.Context
import com.dawn.aurora.R
import com.dawn.aurora.adapters.base.BaseSingleTypeAdapter
import com.dawn.aurora.components.MyViewHolder
import com.dawn.aurora.utils.ImageUtil

class WallpaperAdapter(context: Context) : BaseSingleTypeAdapter<String>(context) {
    override fun getItemLayoutId(): Int = R.layout.item_wallpaper

    override fun convert(viewHolder: MyViewHolder, item: String, position: Int) {
        ImageUtil.load(
            viewHolder.getView(R.id.image_view),
            ImageUtil.LOAD_TYPE_SMALL_PIC,
            item,
            true
        )
    }
}