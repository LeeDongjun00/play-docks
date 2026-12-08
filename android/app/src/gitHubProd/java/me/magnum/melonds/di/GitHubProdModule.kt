package me.magnum.melonds.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import me.magnum.melonds.domain.repositories.UpdatesRepository
import me.magnum.melonds.domain.model.appupdate.AppUpdate
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object GitHubProdModule {

    @Provides
    @Singleton
    // Upstream APKs cannot update this separately signed and packaged UI fork.
    fun provideUpdatesRepository(): UpdatesRepository = object : UpdatesRepository {
        override suspend fun checkNewUpdate(): Result<AppUpdate?> = Result.success(null)
        override fun skipUpdate(update: AppUpdate) = Unit
        override fun notifyUpdateDownloaded(update: AppUpdate) = Unit
    }
}
