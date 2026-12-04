package com.dawn.aurora.models

import com.dawn.aurora.toJson

open class BaseBean {
    override fun toString(): String {
        return toJson()
    }
}