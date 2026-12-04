package com.dawn.aurora.api.models

import com.google.gson.annotations.SerializedName
import com.dawn.aurora.models.BaseBean
import com.dawn.aurora.models.ErrorBean

class MsgBean : ErrorBean() {
    val message: MessageBean? = null

    inner class MessageBean : BaseBean() {
        @SerializedName("replyme")
        val replyMe: String? = null

        @SerializedName("atme")
        val atMe: String? = null
        val fans: String? = null

    }
}