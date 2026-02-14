package com.example.rssreader.infra.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.rssreader.infra.database.entity.ArticleEntity

@Dao
interface ArticleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(articles: List<ArticleEntity>)
    
    @Query("SELECT * FROM articles WHERE id = :articleId")
    suspend fun getById(articleId: String): ArticleEntity?
    
    @Query("SELECT * FROM articles WHERE feedId = :feedId ORDER BY publishedAt DESC")
    suspend fun getByFeedId(feedId: String): List<ArticleEntity>
    
    @Query("SELECT * FROM articles ORDER BY publishedAt DESC LIMIT :limit OFFSET :offset")
    suspend fun getAll(limit: Int, offset: Int): List<ArticleEntity>
    
    @Query("UPDATE articles SET isRead = 1 WHERE id = :articleId")
    suspend fun markAsRead(articleId: String)
    
    @Query("UPDATE articles SET isFavorite = NOT isFavorite WHERE id = :articleId")
    suspend fun toggleFavorite(articleId: String)
    
    @Query("SELECT * FROM articles WHERE isFavorite = 1 ORDER BY publishedAt DESC")
    suspend fun getFavorites(): List<ArticleEntity>
    
    @Query("""
        SELECT * FROM articles 
        WHERE title LIKE '%' || :query || '%' 
           OR description LIKE '%' || :query || '%'
           OR content LIKE '%' || :query || '%'
        ORDER BY publishedAt DESC
    """)
    suspend fun search(query: String): List<ArticleEntity>
}
