package com.example.rssreader.infra.repository

import com.example.rssreader.domain.error.FeedNotFoundError
import com.example.rssreader.domain.error.StorageError
import com.example.rssreader.domain.model.Article
import com.example.rssreader.domain.model.Feed
import com.example.rssreader.domain.parser.RssParser
import com.example.rssreader.domain.repository.FeedRepository
import com.example.rssreader.infra.database.dao.ArticleDao
import com.example.rssreader.infra.database.dao.FeedDao
import com.example.rssreader.infra.mapper.toArticle
import com.example.rssreader.infra.mapper.toDomain
import com.example.rssreader.infra.mapper.toEntity
import java.util.UUID
import javax.inject.Inject

/**
 * 订阅源仓储实现
 * 
 * 实现FeedRepository接口，提供订阅源管理的具体实现
 * 使用Room数据库进行数据持久化，使用RssParser进行RSS解析
 */
class FeedRepositoryImpl @Inject constructor(
    private val feedDao: FeedDao,
    private val articleDao: ArticleDao,
    private val rssParser: RssParser
) : FeedRepository {
    
    override suspend fun addFeed(url: String): Result<Feed> {
        return try {
            // 解析RSS订阅源
            val parsedFeed = rssParser.parse(url).getOrElse {
                return Result.failure(it)
            }
            
            // 创建订阅源实体
            val feed = Feed(
                id = UUID.randomUUID().toString(),
                url = url,
                title = parsedFeed.title,
                description = parsedFeed.description,
                lastUpdated = System.currentTimeMillis(),
                iconUrl = null
            )
            
            // 保存订阅源到数据库
            feedDao.insert(feed.toEntity())
            
            // 保存初始文章
            val articles = parsedFeed.articles.map { it.toArticle(feed.id) }
            if (articles.isNotEmpty()) {
                articleDao.insertAll(articles.map { it.toEntity() })
            }
            
            Result.success(feed)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to add feed", e))
        }
    }
    
    override suspend fun deleteFeed(feedId: String): Result<Unit> {
        return try {
            val feedEntity = feedDao.getById(feedId)
                ?: return Result.failure(FeedNotFoundError(feedId))
            
            feedDao.delete(feedEntity)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to delete feed", e))
        }
    }
    
    override suspend fun updateFeed(feed: Feed): Result<Unit> {
        return try {
            feedDao.update(feed.toEntity())
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to update feed", e))
        }
    }
    
    override suspend fun getFeed(feedId: String): Result<Feed> {
        return try {
            val feed = feedDao.getById(feedId)?.toDomain()
                ?: return Result.failure(FeedNotFoundError(feedId))
            Result.success(feed)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to get feed", e))
        }
    }
    
    override suspend fun getAllFeeds(): Result<List<Feed>> {
        return try {
            val feeds = feedDao.getAll().map { it.toDomain() }
            Result.success(feeds)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to get all feeds", e))
        }
    }
    
    override suspend fun refreshFeed(feedId: String): Result<List<Article>> {
        return try {
            // 获取订阅源
            val feed = feedDao.getById(feedId)?.toDomain()
                ?: return Result.failure(FeedNotFoundError(feedId))
            
            // 解析最新的RSS内容
            val parsedFeed = rssParser.parse(feed.url).getOrElse {
                return Result.failure(it)
            }
            
            // 转换并保存文章
            val articles = parsedFeed.articles.map { it.toArticle(feedId) }
            if (articles.isNotEmpty()) {
                articleDao.insertAll(articles.map { it.toEntity() })
            }
            
            // 更新订阅源的最后更新时间
            feedDao.update(feed.copy(lastUpdated = System.currentTimeMillis()).toEntity())
            
            Result.success(articles)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to refresh feed", e))
        }
    }
}
