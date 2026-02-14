package com.example.rssreader.infra.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.rssreader.domain.model.ParsedArticle
import com.example.rssreader.domain.model.ParsedFeed
import com.example.rssreader.domain.parser.RssParser
import com.example.rssreader.domain.repository.ArticleRepository
import com.example.rssreader.domain.repository.CacheRepository
import com.example.rssreader.domain.repository.FeedRepository
import com.example.rssreader.generators.RssGenerators.article
import com.example.rssreader.generators.RssGenerators.parsedFeed
import com.example.rssreader.generators.RssGenerators.validRssUrl
import com.example.rssreader.infra.database.AppDatabase
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Feature: android-rss-reader
 * 仓储实现的属性测试
 * 
 * 本测试类包含以下属性测试：
 * - 属性 2: 订阅源删除级联清理
 * - 属性 6: 解析后数据持久化
 * - 属性 16: 文章内容缓存往返一致性
 * 
 * 注意：属性 1（订阅源添加往返一致性）已在 FeedRoundTripPropertyTest.kt 中实现
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class RepositoryPropertyTest {
    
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
        
        // 初始化仓储
        val mockParser = createMockParser()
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
    
    /**
     * 属性 2: 订阅源删除级联清理
     * 
     * 验证需求: 1.2
     * 
     * 属性描述：
     * 对于任何订阅源，删除该订阅源后，该订阅源及其所有关联文章都不应该在数据库中存在
     */
    @Test
    fun `property 2 - feed deletion cascades to articles`() = runTest {
        checkAll(100, Arb.validRssUrl()) { url ->
            // 添加订阅源（会自动添加文章）
            val addResult = feedRepository.addFeed(url)
            addResult.isSuccess shouldBe true
            
            val feed = addResult.getOrThrow()
            
            // 验证订阅源存在
            val getFeedResult = feedRepository.getFeed(feed.id)
            getFeedResult.isSuccess shouldBe true
            
            // 获取该订阅源的文章
            val articlesBeforeDelete = articleRepository.getArticlesByFeed(feed.id)
            articlesBeforeDelete.isSuccess shouldBe true
            val articlesBefore = articlesBeforeDelete.getOrThrow()
            articlesBefore.shouldNotBeEmpty()
            
            // 删除订阅源
            val deleteResult = feedRepository.deleteFeed(feed.id)
            deleteResult.isSuccess shouldBe true
            
            // 验证订阅源不存在
            val getFeedAfterDelete = feedRepository.getFeed(feed.id)
            getFeedAfterDelete.isFailure shouldBe true
            
            // 验证所有关联文章也被删除（级联删除）
            val articlesAfterDelete = articleRepository.getArticlesByFeed(feed.id)
            articlesAfterDelete.isSuccess shouldBe true
            val articlesAfter = articlesAfterDelete.getOrThrow()
            articlesAfter.shouldBeEmpty()
            
            // 验证getAllFeeds不包含已删除的订阅源
            val allFeeds = feedRepository.getAllFeeds().getOrThrow()
            allFeeds.none { it.id == feed.id } shouldBe true
        }
    }
    
    /**
     * 属性 6: 解析后数据持久化
     * 
     * 验证需求: 2.3
     * 
     * 属性描述：
     * 对于任何成功解析的RSS订阅源，刷新操作应该将所有解析的文章保存到数据库，
     * 并且可以通过查询检索到
     */
    @Test
    fun `property 6 - parsed data is persisted after refresh`() = runTest {
        checkAll(100, Arb.validRssUrl(), Arb.parsedFeed(articleCount = 3..5)) { url, parsedFeed ->
            // 创建带有特定解析结果的mock解析器
            // 注意：必须在这里捕获parsedFeed，确保每次parse返回相同的对象
            val customParser = object : RssParser {
                override suspend fun parse(url: String): Result<ParsedFeed> {
                    return Result.success(parsedFeed)
                }
                
                override suspend fun parseXml(xmlContent: String): Result<ParsedFeed> {
                    return Result.success(parsedFeed)
                }
            }
            
            // 使用自定义解析器创建仓储
            val customFeedRepository = FeedRepositoryImpl(
                database.feedDao(),
                database.articleDao(),
                customParser
            )
            
            // 添加订阅源
            val addResult = customFeedRepository.addFeed(url)
            addResult.isSuccess shouldBe true
            val feed = addResult.getOrThrow()
            
            try {
                // 验证初始文章已保存
                val initialArticles = articleRepository.getArticlesByFeed(feed.id).getOrThrow()
                initialArticles shouldHaveSize parsedFeed.articles.size
                
                // 验证每篇文章的数据正确持久化
                // 注意：由于生成器可能创建重复标题，我们需要匹配title+link+description
                parsedFeed.articles.forEach { parsedArticle ->
                    val matchingArticles = initialArticles.filter { 
                        it.title == parsedArticle.title &&
                        it.link == parsedArticle.link &&
                        it.description == parsedArticle.description
                    }
                    matchingArticles.shouldNotBeEmpty()
                    val matchingArticle = matchingArticles.first()
                    matchingArticle.author shouldBe parsedArticle.author
                    matchingArticle.feedId shouldBe feed.id
                }
                
                // 刷新订阅源
                val refreshResult = customFeedRepository.refreshFeed(feed.id)
                refreshResult.isSuccess shouldBe true
                val refreshedArticles = refreshResult.getOrThrow()
                
                // 验证刷新返回的文章数据
                refreshedArticles shouldHaveSize parsedFeed.articles.size
                
                // 验证刷新后的文章可以从数据库检索
                val articlesFromDb = articleRepository.getArticlesByFeed(feed.id).getOrThrow()
                
                // 验证数据库中包含所有解析的文章
                // 由于每次生成新UUID，会有初始文章 + 刷新文章
                articlesFromDb.size shouldBe parsedFeed.articles.size * 2
                
                // 验证所有解析的文章都能在数据库中找到
                // 每篇文章应该出现2次（初始 + 刷新）
                parsedFeed.articles.forEach { parsedArticle ->
                    val matchingArticles = articlesFromDb.filter { 
                        it.title == parsedArticle.title &&
                        it.link == parsedArticle.link &&
                        it.description == parsedArticle.description &&
                        it.feedId == feed.id
                    }
                    // 应该有2篇匹配的文章（初始 + 刷新）
                    matchingArticles shouldHaveSize 2
                }
            } finally {
                // 清理：确保删除添加的订阅源
                customFeedRepository.deleteFeed(feed.id)
            }
        }
    }
    
    /**
     * 属性 16: 文章内容缓存往返一致性
     * 
     * 验证需求: 5.1, 5.4
     * 
     * 属性描述：
     * 对于任何文章内容，缓存后再读取应该返回相同的内容字符串
     */
    @Test
    fun `property 16 - article content cache round trip consistency`() = runTest {
        checkAll(
            100,
            Arb.article(),
            Arb.string(minSize = 100, maxSize = 5000)
        ) { article, content ->
            // 缓存文章内容
            val cacheResult = cacheRepository.cacheArticleContent(article.id, content)
            cacheResult.isSuccess shouldBe true
            
            // 读取缓存内容
            val getCachedResult = cacheRepository.getCachedContent(article.id)
            getCachedResult.isSuccess shouldBe true
            
            val cachedContent = getCachedResult.getOrThrow()
            cachedContent.shouldNotBeNull()
            
            // 验证往返一致性
            cachedContent shouldBe content
            
            // 再次读取，验证持久性
            val secondRead = cacheRepository.getCachedContent(article.id).getOrThrow()
            secondRead shouldBe content
            
            // 清理缓存文件
            val cacheFile = File(cacheDir, "${article.id}.txt")
            if (cacheFile.exists()) {
                cacheFile.delete()
            }
        }
    }
    
    /**
     * 额外测试：验证不存在的文章缓存返回null
     */
    @Test
    fun `cache returns null for non-existent article`() = runTest {
        checkAll(50, Arb.article()) { article ->
            // 读取不存在的缓存
            val result = cacheRepository.getCachedContent(article.id)
            result.isSuccess shouldBe true
            
            val content = result.getOrThrow()
            content.shouldBeNull()
        }
    }
    
    /**
     * 创建mock解析器，返回固定的测试数据
     */
    private fun createMockParser(): RssParser {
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
