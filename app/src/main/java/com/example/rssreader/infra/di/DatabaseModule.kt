package com.example.rssreader.infra.di

import android.content.Context
import androidx.room.Room
import com.example.rssreader.infra.database.AppDatabase
import com.example.rssreader.infra.database.dao.ArticleDao
import com.example.rssreader.infra.database.dao.FeedDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * 数据库依赖注入模块
 * 
 * 提供AppDatabase单例和DAO实例
 * 配置Room数据库的创建和访问
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    
    /**
     * 提供AppDatabase单例
     * 
     * 创建Room数据库实例，使用应用上下文
     * 数据库名称为"rss_reader_database"
     * 
     * @param context 应用上下文
     * @return AppDatabase 数据库实例
     */
    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "rss_reader_database"
        ).build()
    }
    
    /**
     * 提供FeedDao
     * 
     * 从AppDatabase获取FeedDao实例
     * 
     * @param database AppDatabase实例
     * @return FeedDao 订阅源数据访问对象
     */
    @Provides
    fun provideFeedDao(database: AppDatabase): FeedDao {
        return database.feedDao()
    }
    
    /**
     * 提供ArticleDao
     * 
     * 从AppDatabase获取ArticleDao实例
     * 
     * @param database AppDatabase实例
     * @return ArticleDao 文章数据访问对象
     */
    @Provides
    fun provideArticleDao(database: AppDatabase): ArticleDao {
        return database.articleDao()
    }
}
