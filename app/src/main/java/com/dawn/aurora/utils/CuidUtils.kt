package com.dawn.aurora.utils

import com.dawn.aurora.utils.helios.Base32
import com.dawn.aurora.utils.helios.Hasher

object CuidUtils {
    fun getNewCuid(): String {
        val cuid = UIDUtil.cUID
        val encode = Base32.encode(Hasher.hash(cuid.toByteArray()))
        return "$cuid|V$encode"
    }
}