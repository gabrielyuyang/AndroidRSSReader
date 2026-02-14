package com.example.rssreader.infra.di

import com.example.rssreader.domain.parser.RssParser
import com.example.rssreader.infra.parser.RomeRssParser
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * 解析器依赖注入模块
 * 
 * 绑定RssParser接口到RomeRssParser实现
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class ParserModule {
    
    /**
     * 绑定RssParser接口到RomeRssParser实现
     * 
     * @param romeRssParser RomeRssParser实现
     * @return RssParser 解析器接口
     */
    @Binds
    @Singleton
    abstract fun bindRssParser(romeRssParser: RomeRssParser): RssParser
}
