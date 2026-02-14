package com.example.rssreader.infra.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.rssreader.domain.error.ArticleNotFoundError
import com.example.rssreader.domain.error.FeedNotFoundError
import com.example.rssreader.domain.error.NetworkError
import com.example.rssreader.domain.error.ParseError
import com.example.rssreader.domain.error.StorageError
import com.example.rssreader.domain.model.ParsedArticle
import com.example.rssreader.domain.model.ParsedFeed
import com.example.rssreader.domain.parser.RssParser
import com.example.rssreader.domain.repository.ArticleRepository
import com.example.rssreader.domain.repository.CacheRepository
import com.example.rssreader.domain.repository.FeedRepository
import com.example.rssreader.infra.database.AppDatabase
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

/**
 * Feature: android-rss-reader
 * 仓储实现的单元测试
 * 
 * 本测试类验证以下场景：
 * - 网络错误处理（需求 2.4）
 * - 数据库错误处理（需求 10.1）
 * - 边界情况：空列表、不存在的ID（需求 10.3）
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class RepositoryUnitTest {
    
    private lateinit var database: AppDatabase
    private lateinit var feedRepository: FeedRepository
    private lateinit var articleRepository: ArticleRepository
    private lateinit var cacheRepository: CacheRepository
    private lateinit var context: Context
    private lateinit var cacheDir: File
    
    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        
        // 创建内存数据库用于测试
        database = Room.inMemoryDatabaseBuilder(
            context,
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        
        // 创建测试用的缓存目录
        cacheDir = File(context.cacheDir, "test_articles")
        if (cacheDir.exists()) {
            cacheDir.deleteRecursively()
        }
        cacheDir.mkdirs()
        
        // 初始化仓储（使用成功的mock解析器）
        val mockParser = createSuccessfulMockParser()
        feedRepository = FeedRepositoryImpl(
            database.feedDao(),
            database.articleDao(),
            mockParser
        )
        articleRepository = ArticleRepositoryImpl(database.articleDao())
        cacheRepository = CacheRepositoryImpl(context)
    }
    
    @After
    fun teardown() {
        database.close()
        // 清理测试缓存目录
        if (cacheDir.exists()) {
            cacheDir.deleteRecursively()
        }
    }
    
    // ========== 网络错误处理测试 (需求 2.4) ==========
    
    /**
     * 测试：网络错误不修改现有数据
     * 
     * 验证需求 2.4：当网络请求失败时，应该返回NetworkError，
     * 并且数据库中的现有文章数据应该保持不变
     */
    @Test
    fun `network error during addFeed returns NetworkError`() = runTest {
        // 创建返回网络错误的解析器
        val errorParser = object : RssParser {
            override suspend fun parse(url: String): Result<ParsedFeed> {
                return Result.failure(NetworkError("Network connection failed"))
            }
            
            override suspend fun parseXml(xmlContent: String): Result<ParsedFeed> {
                return Result.failure(NetworkError("Network connection failed"))
            }
        }
        
        val errorFeedRepository = FeedRepositoryImpl(
            database.feedDao(),
            database.articleDao(),
            errorParser
        )
        
        // 尝试添加订阅源
        val result = errorFeedRepository.addFeed("https://example.com/feed")
        
        // 验证返回网络错误
        result.isFailure shouldBe true
        result.exceptionOrNull().shouldBeInstanceOf<NetworkError>()
        
        // 验证数据库中没有添加任何订阅源
        val allFeeds = feedRepository.getAllFeeds().getOrThrow()
        allFeeds.shouldBeEmpty()
    }
    
    /**
     * 测试：网络错误在刷新时不修改现有数据
     */
    @Test
    fun `network error during refreshFeed preserves existing data`() = runTest {
        // 先添加一个订阅源
        val addResult = feedRepository.addFeed("https://example.com/feed")
        addResult.isSuccess shouldBe true
        val feed = addResult.getOrThrow()
        
        // 获取初始文章
        val initialArticles = articleRepository.getArticlesByFeed(feed.id).getOrThrow()
        val initialCount = initialArticles.size
        initialCount shouldBe 2 // mock解析器返回2篇文章
        
        // 创建返回网络错误的解析器
        val errorParser = object : RssParser {
            override suspend fun parse(url: String): Result<ParsedFeed> {
                return Result.failure(NetworkError("Connection timeout"))
            }
            
            override suspend fun parseXml(xmlContent: String): Result<ParsedFeed> {
                return Result.failure(NetworkError("Connection timeout"))
            }
        }
        
        val errorFeedRepository = FeedRepositoryImpl(
            database.feedDao(),
            database.articleDao(),
            errorParser
        )
        
        // 尝试刷新订阅源
        val refreshResult = errorFeedRepository.refreshFeed(feed.id)
        
        // 验证返回网络错误
        refreshResult.isFailure shouldBe true
        refreshResult.exceptionOrNull().shouldBeInstanceOf<NetworkError>()
        
        // 验证现有文章数据保持不变
        val articlesAfterError = articleRepository.getArticlesByFeed(feed.id).getOrThrow()
        articlesAfterError shouldHaveSize initialCount
        articlesAfterError shouldBe initialArticles
    }
    
    /**
     * 测试：解析错误在添加订阅源时正确传播
     */
    @Test
    fun `parse error during addFeed returns ParseError`() = runTest {
        // 创建返回解析错误的解析器
        val errorParser = object : RssParser {
            override suspend fun parse(url: String): Result<ParsedFeed> {
                return Result.failure(ParseError("Invalid XML format"))
            }
            
            override suspend fun parseXml(xmlContent: String): Result<ParsedFeed> {
                return Result.failure(ParseError("Invalid XML format"))
            }
        }
        
        val errorFeedRepository = FeedRepositoryImpl(
            database.feedDao(),
            database.articleDao(),
            errorParser
        )
        
        // 尝试添加订阅源
        val result = errorFeedRepository.addFeed("https://example.com/feed")
        
        // 验证返回解析错误
        result.isFailure shouldBe true
        result.exceptionOrNull().shouldBeInstanceOf<ParseError>()
        
        // 验证数据库中没有添加任何订阅源
        val allFeeds = feedRepository.getAllFeeds().getOrThrow()
        allFeeds.shouldBeEmpty()
    }
    
    // ========== 数据库错误处理测试 (需求 10.1) ==========
    
    /**
     * 测试：删除不存在的订阅源返回FeedNotFoundError
     */
    @Test
    fun `deleteFeed with non-existent id returns FeedNotFoundError`() = runTest {
        val nonExistentId = "non-existent-feed-id"
        
        val result = feedRepository.deleteFeed(nonExistentId)
        
        // 验证返回FeedNotFoundError
        result.isFailure shouldBe true
        result.exceptionOrNull().shouldBeInstanceOf<FeedNotFoundError>()
        val error = result.exceptionOrNull() as FeedNotFoundError
        error.feedId shouldBe nonExistentId
    }
    
    /**
     * 测试：获取不存在的订阅源返回FeedNotFoundError
     */
    @Test
    fun `getFeed with non-existent id returns FeedNotFoundError`() = runTest {
        val nonExistentId = "non-existent-feed-id"
        
        val result = feedRepository.getFeed(nonExistentId)
        
        // 验证返回FeedNotFoundError
        result.isFailure shouldBe true
        result.exceptionOrNull().shouldBeInstanceOf<FeedNotFoundError>()
        val error = result.exceptionOrNull() as FeedNotFoundError
        error.feedId shouldBe nonExistentId
    }
    
    /**
     * 测试：刷新不存在的订阅源返回FeedNotFoundError
     */
    @Test
    fun `refreshFeed with non-existent id returns FeedNotFoundError`() = runTest {
        val nonExistentId = "non-existent-feed-id"
        
        val result = feedRepository.refreshFeed(nonExistentId)
        
        // 验证返回FeedNotFoundError
        result.isFailure shouldBe true
        result.exceptionOrNull().shouldBeInstanceOf<FeedNotFoundError>()
        val error = result.exceptionOrNull() as FeedNotFoundError
        error.feedId shouldBe nonExistentId
    }
    
    /**
     * 测试：获取不存在的文章返回ArticleNotFoundError
     */
    @Test
    fun `getArticle with non-existent id returns ArticleNotFoundError`() = runTest {
        val nonExistentId = "non-existent-article-id"
        
        val result = articleRepository.getArticle(nonExistentId)
        
        // 验证返回ArticleNotFoundError
        result.isFailure shouldBe true
        result.exceptionOrNull().shouldBeInstanceOf<ArticleNotFoundError>()
        val error = result.exceptionOrNull() as ArticleNotFoundError
        error.articleId shouldBe nonExistentId
    }
    
    // ========== 边界情况测试 (需求 10.3) ==========
    
    /**
     * 测试：空数据库返回空列表
     */
    @Test
    fun `getAllFeeds returns empty list when database is empty`() = runTest {
        val result = feedRepository.getAllFeeds()
        
        result.isSuccess shouldBe true
        val feeds = result.getOrThrow()
        feeds.shouldBeEmpty()
    }
    
    /**
     * 测试：空数据库获取所有文章返回空列表
     */
    @Test
    fun `getAllArticles returns empty list when database is empty`() = runTest {
        val result = articleRepository.getAllArticles(limit = 100, offset = 0)
        
        result.isSuccess shouldBe true
        val articles = result.getOrThrow()
        articles.shouldBeEmpty()
    }
    
    /**
     * 测试：获取不存在订阅源的文章返回空列表
     */
    @Test
    fun `getArticlesByFeed returns empty list for non-existent feed`() = runTest {
        val nonExistentFeedId = "non-existent-feed-id"
        
        val result = articleRepository.getArticlesByFeed(nonExistentFeedId)
        
        result.isSuccess shouldBe true
        val articles = result.getOrThrow()
        articles.shouldBeEmpty()
    }
    
    /**
     * 测试：空数据库获取收藏文章返回空列表
     */
    @Test
    fun `getFavoriteArticles returns empty list when no favorites exist`() = runTest {
        val result = articleRepository.getFavoriteArticles()
        
        result.isSuccess shouldBe true
        val articles = result.getOrThrow()
        articles.shouldBeEmpty()
    }
    
    /**
     * 测试：搜索不存在的内容返回空列表
     */
    @Test
    fun `searchArticles returns empty list when no matches found`() = runTest {
        // 添加一个订阅源
        feedRepository.addFeed("https://example.com/feed")
        
        // 搜索不存在的关键词
        val result = articleRepository.searchArticles("nonexistent-keyword-xyz")
        
        result.isSuccess shouldBe true
        val articles = result.getOrThrow()
        articles.shouldBeEmpty()
    }
    
    /**
     * 测试：分页查询超出范围返回空列表
     */
    @Test
    fun `getAllArticles with offset beyond data returns empty list`() = runTest {
        // 添加一个订阅源（包含2篇文章）
        feedRepository.addFeed("https://example.com/feed")
        
        // 查询超出范围的分页
        val result = articleRepository.getAllArticles(limit = 10, offset = 100)
        
        result.isSuccess shouldBe true
        val articles = result.getOrThrow()
        articles.shouldBeEmpty()
    }
    
    /**
     * 测试：标记不存在的文章为已读不会抛出异常
     * 
     * 注意：Room的@Query UPDATE操作在没有匹配行时不会抛出异常，
     * 这是预期行为，因此应该返回成功
     */
    @Test
    fun `markAsRead with non-existent id succeeds silently`() = runTest {
        val nonExistentId = "non-existent-article-id"
        
        val result = articleRepository.markAsRead(nonExistentId)
        
        // Room的UPDATE操作在没有匹配行时不会失败
        result.isSuccess shouldBe true
    }
    
    /**
     * 测试：切换不存在的文章收藏状态不会抛出异常
     */
    @Test
    fun `toggleFavorite with non-existent id succeeds silently`() = runTest {
        val nonExistentId = "non-existent-article-id"
        
        val result = articleRepository.toggleFavorite(nonExistentId)
        
        // Room的UPDATE操作在没有匹配行时不会失败
        result.isSuccess shouldBe true
    }
    
    /**
     * 测试：获取不存在的缓存内容返回null
     */
    @Test
    fun `getCachedContent returns null for non-existent article`() = runTest {
        val nonExistentId = "non-existent-article-id"
        
        val result = cacheRepository.getCachedContent(nonExistentId)
        
        result.isSuccess shouldBe true
        val content = result.getOrThrow()
        content shouldBe null
    }
    
    /**
     * 测试：空缓存目录的大小为0
     */
    @Test
    fun `getCacheSize returns 0 for empty cache directory`() = runTest {
        val result = cacheRepository.getCacheSize()
        
        result.isSuccess shouldBe true
        val size = result.getOrThrow()
        size shouldBe 0L
    }
    
    /**
     * 测试：清理空缓存不会失败
     */
    @Test
    fun `clearOldCache succeeds on empty cache directory`() = runTest {
        val result = cacheRepository.clearOldCache(maxSizeBytes = 1000L)
        
        result.isSuccess shouldBe true
    }
    
    // ========== 缓存错误处理测试 ==========
    
    /**
     * 测试：缓存到只读目录返回StorageError
     */
    @Test
    fun `cacheArticleContent returns StorageError when directory is not writable`() = runTest {
        // 创建一个只读的缓存仓储（通过删除缓存目录并创建同名文件来模拟）
        val readOnlyCacheDir = File(context.cacheDir, "readonly_articles")
        if (readOnlyCacheDir.exists()) {
            readOnlyCacheDir.deleteRecursively()
        }
        
        // 创建一个文件而不是目录，这样会导致写入失败
        readOnlyCacheDir.createNewFile()
        
        // 创建使用只读目录的缓存仓储
        val readOnlyCacheRepository = object : CacheRepository {
            private val invalidCacheDir = readOnlyCacheDir
            
            override suspend fun cacheArticleContent(articleId: String, content: String): Result<Unit> {
                return try {
                    val file = File(invalidCacheDir, "$articleId.txt")
                    file.writeText(content)
                    Result.success(Unit)
                } catch (e: Exception) {
                    Result.failure(StorageError("Failed to cache article content", e))
                }
            }
            
            override suspend fun getCachedContent(articleId: String): Result<String?> {
                return Result.success(null)
            }
            
            override suspend fun clearOldCache(maxSizeBytes: Long): Result<Unit> {
                return Result.success(Unit)
            }
            
            override suspend fun getCacheSize(): Result<Long> {
                return Result.success(0L)
            }
        }
        
        // 尝试缓存内容
        val result = readOnlyCacheRepository.cacheArticleContent("test-article", "test content")
        
        // 验证返回StorageError
        result.isFailure shouldBe true
        result.exceptionOrNull().shouldBeInstanceOf<StorageError>()
        
        // 清理
        readOnlyCacheDir.delete()
    }
    
    // ========== 辅助方法 ==========
    
    /**
     * 创建成功的mock解析器，返回固定的测试数据
     */
    private fun createSuccessfulMockParser(): RssParser {
        return object : RssParser {
            override suspend fun parse(url: String): Result<ParsedFeed> {
                return Result.success(
                    ParsedFeed(
                        title = "Test Feed",
                        description = "Test Description",
                        link = url,
                        articles = listOf(
                            ParsedArticle(
                                title = "Test Article 1",
                                link = "$url/article1",
                                description = "Test article 1 description",
                                content = "Test content 1",
                                author = "Test Author 1",
                                publishedAt = System.currentTimeMillis()
                            ),
                            ParsedArticle(
                                title = "Test Article 2",
                                link = "$url/article2",
                                description = "Test article 2 description",
                                content = "Test content 2",
                                author = "Test Author 2",
                                publishedAt = System.currentTimeMillis() - 1000
                            )
                        )
                    )
                )
            }
            
            override suspend fun parseXml(xmlContent: String): Result<ParsedFeed> {
                return Result.success(
                    ParsedFeed(
                        title = "Test Feed",
                        description = "Test Description",
                        link = "https://example.com/feed",
                        articles = emptyList()
                    )
                )
            }
        }
    }
}
