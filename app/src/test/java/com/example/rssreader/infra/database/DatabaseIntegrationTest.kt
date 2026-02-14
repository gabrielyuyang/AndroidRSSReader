package com.example.rssreader.infra.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.rssreader.infra.database.dao.ArticleDao
import com.example.rssreader.infra.database.dao.FeedDao
import com.example.rssreader.infra.database.entity.ArticleEntity
import com.example.rssreader.infra.database.entity.FeedEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Integration tests for Room database layer
 * Feature: android-rss-reader
 * Tests CRUD operations and foreign key cascade deletion
 * Validates: Requirements 1.2
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DatabaseIntegrationTest {
    
    private lateinit var database: AppDatabase
    private lateinit var feedDao: FeedDao
    private lateinit var articleDao: ArticleDao
    
    @Before
    fun setup() {
        // Create in-memory database for testing
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        
        feedDao = database.feedDao()
        articleDao = database.articleDao()
    }
    
    @After
    fun teardown() {
        database.close()
    }
    
    // CRUD Tests for FeedDao
    
    @Test
    fun `insert feed and retrieve by id`() = runTest {
        // Given
        val feed = createTestFeed("feed1")
        
        // When
        feedDao.insert(feed)
        val retrieved = feedDao.getById("feed1")
        
        // Then
        assertNotNull(retrieved)
        assertEquals(feed.id, retrieved!!.id)
        assertEquals(feed.url, retrieved.url)
        assertEquals(feed.title, retrieved.title)
        assertEquals(feed.description, retrieved.description)
    }
    
    @Test
    fun `insert multiple feeds and retrieve all`() = runTest {
        // Given
        val feed1 = createTestFeed("feed1", lastUpdated = 1000L)
        val feed2 = createTestFeed("feed2", lastUpdated = 2000L)
        val feed3 = createTestFeed("feed3", lastUpdated = 3000L)
        
        // When
        feedDao.insert(feed1)
        feedDao.insert(feed2)
        feedDao.insert(feed3)
        val allFeeds = feedDao.getAll()
        
        // Then
        assertEquals(3, allFeeds.size)
        // Should be ordered by lastUpdated DESC
        assertEquals("feed3", allFeeds[0].id)
        assertEquals("feed2", allFeeds[1].id)
        assertEquals("feed1", allFeeds[2].id)
    }
    
    @Test
    fun `update feed modifies existing record`() = runTest {
        // Given
        val feed = createTestFeed("feed1", title = "Original Title")
        feedDao.insert(feed)
        
        // When
        val updatedFeed = feed.copy(title = "Updated Title", description = "New Description")
        feedDao.update(updatedFeed)
        val retrieved = feedDao.getById("feed1")
        
        // Then
        assertNotNull(retrieved)
        assertEquals("Updated Title", retrieved!!.title)
        assertEquals("New Description", retrieved.description)
        assertEquals(feed.url, retrieved.url) // URL should remain unchanged
    }
    
    @Test
    fun `delete feed removes record from database`() = runTest {
        // Given
        val feed = createTestFeed("feed1")
        feedDao.insert(feed)
        
        // When
        feedDao.delete(feed)
        val retrieved = feedDao.getById("feed1")
        
        // Then
        assertNull(retrieved)
    }
    
    @Test
    fun `insert with REPLACE strategy updates existing feed`() = runTest {
        // Given
        val feed1 = createTestFeed("feed1", title = "Original")
        feedDao.insert(feed1)
        
        // When
        val feed2 = createTestFeed("feed1", title = "Replaced")
        feedDao.insert(feed2)
        val allFeeds = feedDao.getAll()
        
        // Then
        assertEquals(1, allFeeds.size)
        assertEquals("Replaced", allFeeds[0].title)
    }
    
    // CRUD Tests for ArticleDao
    
    @Test
    fun `insert articles and retrieve by id`() = runTest {
        // Given
        val feed = createTestFeed("feed1")
        feedDao.insert(feed)
        val article = createTestArticle("article1", "feed1")
        
        // When
        articleDao.insertAll(listOf(article))
        val retrieved = articleDao.getById("article1")
        
        // Then
        assertNotNull(retrieved)
        assertEquals(article.id, retrieved!!.id)
        assertEquals(article.feedId, retrieved.feedId)
        assertEquals(article.title, retrieved.title)
        assertEquals(article.link, retrieved.link)
    }
    
    @Test
    fun `retrieve articles by feed id`() = runTest {
        // Given
        val feed1 = createTestFeed("feed1")
        val feed2 = createTestFeed("feed2")
        feedDao.insert(feed1)
        feedDao.insert(feed2)
        
        val article1 = createTestArticle("article1", "feed1", publishedAt = 1000L)
        val article2 = createTestArticle("article2", "feed1", publishedAt = 2000L)
        val article3 = createTestArticle("article3", "feed2", publishedAt = 3000L)
        
        // When
        articleDao.insertAll(listOf(article1, article2, article3))
        val feed1Articles = articleDao.getByFeedId("feed1")
        
        // Then
        assertEquals(2, feed1Articles.size)
        // Should be ordered by publishedAt DESC
        assertEquals("article2", feed1Articles[0].id)
        assertEquals("article1", feed1Articles[1].id)
    }
    
    @Test
    fun `retrieve all articles with pagination`() = runTest {
        // Given
        val feed = createTestFeed("feed1")
        feedDao.insert(feed)
        
        val articles = (1..10).map { i ->
            createTestArticle("article$i", "feed1", publishedAt = i.toLong() * 1000)
        }
        
        // When
        articleDao.insertAll(articles)
        val page1 = articleDao.getAll(limit = 3, offset = 0)
        val page2 = articleDao.getAll(limit = 3, offset = 3)
        
        // Then
        assertEquals(3, page1.size)
        assertEquals(3, page2.size)
        // Should be ordered by publishedAt DESC
        assertEquals("article10", page1[0].id)
        assertEquals("article9", page1[1].id)
        assertEquals("article8", page1[2].id)
        assertEquals("article7", page2[0].id)
    }
    
    @Test
    fun `mark article as read updates isRead flag`() = runTest {
        // Given
        val feed = createTestFeed("feed1")
        feedDao.insert(feed)
        val article = createTestArticle("article1", "feed1", isRead = false)
        articleDao.insertAll(listOf(article))
        
        // When
        articleDao.markAsRead("article1")
        val retrieved = articleDao.getById("article1")
        
        // Then
        assertNotNull(retrieved)
        assertTrue(retrieved!!.isRead)
    }
    
    @Test
    fun `toggle favorite switches isFavorite flag`() = runTest {
        // Given
        val feed = createTestFeed("feed1")
        feedDao.insert(feed)
        val article = createTestArticle("article1", "feed1", isFavorite = false)
        articleDao.insertAll(listOf(article))
        
        // When - toggle to true
        articleDao.toggleFavorite("article1")
        val retrieved1 = articleDao.getById("article1")
        
        // Then
        assertNotNull(retrieved1)
        assertTrue(retrieved1!!.isFavorite)
        
        // When - toggle back to false
        articleDao.toggleFavorite("article1")
        val retrieved2 = articleDao.getById("article1")
        
        // Then
        assertNotNull(retrieved2)
        assertEquals(false, retrieved2!!.isFavorite)
    }
    
    @Test
    fun `get favorites returns only favorited articles`() = runTest {
        // Given
        val feed = createTestFeed("feed1")
        feedDao.insert(feed)
        
        val article1 = createTestArticle("article1", "feed1", isFavorite = true)
        val article2 = createTestArticle("article2", "feed1", isFavorite = false)
        val article3 = createTestArticle("article3", "feed1", isFavorite = true)
        
        // When
        articleDao.insertAll(listOf(article1, article2, article3))
        val favorites = articleDao.getFavorites()
        
        // Then
        assertEquals(2, favorites.size)
        assertTrue(favorites.all { it.isFavorite })
        assertTrue(favorites.any { it.id == "article1" })
        assertTrue(favorites.any { it.id == "article3" })
    }
    
    @Test
    fun `search articles matches title, description, and content`() = runTest {
        // Given
        val feed = createTestFeed("feed1")
        feedDao.insert(feed)
        
        val article1 = createTestArticle(
            "article1", "feed1",
            title = "Kotlin Programming",
            description = "Learn Kotlin",
            content = "Kotlin is great"
        )
        val article2 = createTestArticle(
            "article2", "feed1",
            title = "Java Tutorial",
            description = "Kotlin comparison",
            content = "Java vs others"
        )
        val article3 = createTestArticle(
            "article3", "feed1",
            title = "Python Guide",
            description = "Python basics",
            content = "Python programming"
        )
        
        // When
        articleDao.insertAll(listOf(article1, article2, article3))
        val results = articleDao.search("Kotlin")
        
        // Then
        assertEquals(2, results.size)
        assertTrue(results.any { it.id == "article1" }) // matches title and content
        assertTrue(results.any { it.id == "article2" }) // matches description
    }
    
    // Foreign Key Cascade Deletion Tests
    
    @Test
    fun `deleting feed cascades to delete associated articles`() = runTest {
        // Given
        val feed = createTestFeed("feed1")
        feedDao.insert(feed)
        
        val article1 = createTestArticle("article1", "feed1")
        val article2 = createTestArticle("article2", "feed1")
        val article3 = createTestArticle("article3", "feed1")
        articleDao.insertAll(listOf(article1, article2, article3))
        
        // Verify articles exist
        assertEquals(3, articleDao.getByFeedId("feed1").size)
        
        // When
        feedDao.delete(feed)
        
        // Then
        val remainingArticles = articleDao.getByFeedId("feed1")
        assertEquals(0, remainingArticles.size)
        assertNull(articleDao.getById("article1"))
        assertNull(articleDao.getById("article2"))
        assertNull(articleDao.getById("article3"))
    }
    
    @Test
    fun `deleting feed does not affect articles from other feeds`() = runTest {
        // Given
        val feed1 = createTestFeed("feed1")
        val feed2 = createTestFeed("feed2")
        feedDao.insert(feed1)
        feedDao.insert(feed2)
        
        val article1 = createTestArticle("article1", "feed1")
        val article2 = createTestArticle("article2", "feed1")
        val article3 = createTestArticle("article3", "feed2")
        val article4 = createTestArticle("article4", "feed2")
        articleDao.insertAll(listOf(article1, article2, article3, article4))
        
        // When
        feedDao.delete(feed1)
        
        // Then
        assertEquals(0, articleDao.getByFeedId("feed1").size)
        assertEquals(2, articleDao.getByFeedId("feed2").size)
        assertNotNull(articleDao.getById("article3"))
        assertNotNull(articleDao.getById("article4"))
    }
    
    // Helper functions
    
    private fun createTestFeed(
        id: String,
        url: String = "https://example.com/feed/$id",
        title: String = "Test Feed $id",
        description: String = "Description for $id",
        lastUpdated: Long = System.currentTimeMillis(),
        iconUrl: String? = null
    ): FeedEntity {
        return FeedEntity(
            id = id,
            url = url,
            title = title,
            description = description,
            lastUpdated = lastUpdated,
            iconUrl = iconUrl
        )
    }
    
    private fun createTestArticle(
        id: String,
        feedId: String,
        title: String = "Test Article $id",
        link: String = "https://example.com/article/$id",
        description: String = "Description for $id",
        content: String? = "Content for $id",
        author: String? = "Author $id",
        publishedAt: Long = System.currentTimeMillis(),
        isRead: Boolean = false,
        isFavorite: Boolean = false
    ): ArticleEntity {
        return ArticleEntity(
            id = id,
            feedId = feedId,
            title = title,
            link = link,
            description = description,
            content = content,
            author = author,
            publishedAt = publishedAt,
            isRead = isRead,
            isFavorite = isFavorite
        )
    }
}
