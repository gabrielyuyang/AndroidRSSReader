package com.example.rssreader.infra.di

import com.example.rssreader.domain.repository.ArticleRepository
import com.example.rssreader.domain.repository.CacheRepository
import com.example.rssreader.domain.repository.FeedRepository
import com.example.rssreader.infra.repository.ArticleRepositoryImpl
import com.example.rssreader.infra.repository.CacheRepositoryImpl
import com.example.rssreader.infra.repository.FeedRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * 仓储依赖注入模块
 * 
 * 绑定Repository接口到具体实现
 * 使用@Binds注解进行接口绑定，提高性能
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    
    /**
     * 绑定FeedRepository接口到FeedRepositoryImpl实现
     * 
     * @param feedRepositoryImpl FeedRepository的具体实现
     * @return FeedRepository 订阅源仓储接口
     */
    @Binds
    @Singleton
    abstract fun bindFeedRepository(
        feedRepositoryImpl: FeedRepositoryImpl
    ): FeedRepository
    
    /**
     * 绑定ArticleRepository接口到ArticleRepositoryImpl实现
     * 
     * @param articleRepositoryImpl ArticleRepository的具体实现
     * @return ArticleRepository 文章仓储接口
     */
    @Binds
    @Singleton
    abstract fun bindArticleRepository(
        articleRepositoryImpl: ArticleRepositoryImpl
    ): ArticleRepository
    
    /**
     * 绑定CacheRepository接口到CacheRepositoryImpl实现
     * 
     * @param cacheRepositoryImpl CacheRepository的具体实现
     * @return CacheRepository 缓存仓储接口
     */
    @Binds
    @Singleton
    abstract fun bindCacheRepository(
        cacheRepositoryImpl: CacheRepositoryImpl
    ): CacheRepository
}
