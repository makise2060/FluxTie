package com.dawn.aurora.api

import com.dawn.aurora.api.interfaces.ITiebaApi
import com.dawn.aurora.api.interfaces.impls.MixedTiebaApiImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TiebaApi {

    @Provides
    @Singleton
    @JvmStatic
    fun getInstance(): ITiebaApi = MixedTiebaApiImpl
}