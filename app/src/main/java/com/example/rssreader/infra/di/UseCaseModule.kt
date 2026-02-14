package com.example.rssreader.infra.di

import com.example.rssreader.domain.repository.ArticleRepository
import com.example.rssreader.domain.repository.CacheRepository
import com.example.rssreader.domain.repository.FeedRepository
import com.example.rssreader.domain.usecase.AddFeedUseCase
import com.example.rssreader.domain.usecase.RefreshFeedUseCase
import com.example.rssreader.domain.usecase.SearchArticlesUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Use case dependency injection module.
 * 
 * Provides use case instances with their required dependencies.
 */
@Module
@InstallIn(SingletonComponent::class)
object UseCaseModule {
    
    /**
     * Provides AddFeedUseCase instance.
     */
    @Provides
    @Singleton
    fun provideAddFeedUseCase(
        feedRepository: FeedRepository
    ): AddFeedUseCase {
        return AddFeedUseCase(feedRepository)
    }
    
    /**
     * Provides RefreshFeedUseCase instance.
     */
    @Provides
    @Singleton
    fun provideRefreshFeedUseCase(
        feedRepository: FeedRepository,
        cacheRepository: CacheRepository
    ): RefreshFeedUseCase {
        return RefreshFeedUseCase(feedRepository, cacheRepository)
    }
    
    /**
     * Provides SearchArticlesUseCase instance.
     */
    @Provides
    @Singleton
    fun provideSearchArticlesUseCase(
        articleRepository: ArticleRepository
    ): SearchArticlesUseCase {
        return SearchArticlesUseCase(articleRepository)
    }
}
