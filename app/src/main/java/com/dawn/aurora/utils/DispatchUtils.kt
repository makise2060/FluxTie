package com.dawn.aurora.utils

import com.dawn.aurora.App

val officialClientPackages = arrayOf("com.baidu.tieba", "com.baidu.tieba_mini")

fun isOfficialClientInstalled(): Boolean {
    return App.INSTANCE.isAnyPackageInstalled(officialClientPackages)
}