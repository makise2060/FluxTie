package com.dawn.aurora.adapters.base

import com.dawn.aurora.components.MyViewHolder

interface OnItemClickListener<Item> {
    fun onClick(viewHolder: MyViewHolder, item: Item, position: Int)
}

interface OnItemLongClickListener<Item> {
    fun onLongClick(viewHolder: MyViewHolder, item: Item, position: Int): Boolean
}

interface OnItemChildClickListener<Item> {
    fun onItemChildClick(viewHolder: MyViewHolder, item: Item, position: Int)
}