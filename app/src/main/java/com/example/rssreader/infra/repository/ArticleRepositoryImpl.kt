package com.example.rssreader.infra.repository

import com.example.rssreader.domain.error.ArticleNotFoundError
import com.example.rssreader.domain.error.StorageError
import com.example.rssreader.domain.model.Article
import com.example.rssreader.domain.repository.ArticleRepository
import com.example.rssreader.infra.database.dao.ArticleDao
import com.example.rssreader.infra.mapper.toDomain
import javax.inject.Inject

/**
 * 文章仓储实现
 * 
 * 实现ArticleRepository接口，提供文章管理的具体实现
 * 使用Room数据库进行数据持久化
 */
class ArticleRepositoryImpl @Inject constructor(
    private val articleDao: ArticleDao
) : ArticleRepository {
    
    override suspend fun getArticle(articleId: String): Result<Article> {
        return try {
            val article = articleDao.getById(articleId)?.toDomain()
                ?: return Result.failure(ArticleNotFoundError(articleId))
            Result.success(article)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to get article", e))
        }
    }
    
    override suspend fun getArticlesByFeed(feedId: String): Result<List<Article>> {
        return try {
            val articles = articleDao.getByFeedId(feedId).map { it.toDomain() }
            Result.success(articles)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to get articles by feed", e))
        }
    }
    
    override suspend fun getAllArticles(limit: Int, offset: Int): Result<List<Article>> {
        return try {
            val articles = articleDao.getAll(limit, offset).map { it.toDomain() }
            Result.success(articles)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to get all articles", e))
        }
    }
    
    override suspend fun markAsRead(articleId: String): Result<Unit> {
        return try {
            articleDao.markAsRead(articleId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to mark article as read", e))
        }
    }
    
    override suspend fun toggleFavorite(articleId: String): Result<Unit> {
        return try {
            articleDao.toggleFavorite(articleId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to toggle favorite", e))
        }
    }
    
    override suspend fun getFavoriteArticles(): Result<List<Article>> {
        return try {
            val articles = articleDao.getFavorites().map { it.toDomain() }
            Result.success(articles)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to get favorite articles", e))
        }
    }
    
    override suspend fun searchArticles(query: String): Result<List<Article>> {
        return try {
            val articles = articleDao.search(query).map { it.toDomain() }
            Result.success(articles)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to search articles", e))
        }
    }
}
