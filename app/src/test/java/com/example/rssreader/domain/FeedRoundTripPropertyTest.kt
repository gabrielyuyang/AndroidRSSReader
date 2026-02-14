package com.example.rssreader.domain

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.rssreader.domain.model.ParsedArticle
import com.example.rssreader.domain.model.ParsedFeed
import com.example.rssreader.domain.parser.RssParser
import com.example.rssreader.domain.repository.FeedRepository
import com.example.rssreader.generators.RssGenerators.validRssUrl
import com.example.rssreader.infra.database.AppDatabase
import com.example.rssreader.infra.database.dao.ArticleDao
import com.example.rssreader.infra.database.dao.FeedDao
import com.example.rssreader.infra.repository.FeedRepositoryImpl
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.property.Arb
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Feature: android-rss-reader
 * Property 1: 订阅源添加往返一致性
 * 
 * 验证需求: 1.1, 1.5
 * 
 * 属性描述：
 * 对于任何有效的RSS订阅源URL，添加订阅源后从数据库读取应该返回具有相同URL和解析信息的订阅源记录
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class FeedRoundTripPropertyTest {
    
    private lateinit var database: AppDatabase
    private lateinit var feedDao: FeedDao
    private lateinit var articleDao: ArticleDao
    private lateinit var feedRepository: FeedRepository
    private lateinit var mockParser: RssParser
    
    @Before
    fun setup() {
        // 创建内存数据库用于测试
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        
        feedDao = database.feedDao()
        articleDao = database.articleDao()
        
        // 创建mock解析器
        mockParser = object : RssParser {
            override suspend fun parse(url: String): Result<ParsedFeed> {
                // 为测试返回固定的解析结果
                return Result.success(
                    ParsedFeed(
                        title = "Test Feed",
                        description = "Test Description",
                        link = url,
                        articles = listOf(
                            ParsedArticle(
                                title = "Test Article",
                                link = "$url/article1",
                                description = "Test article description",
                                content = "Test content",
                                author = "Test Author",
                                publishedAt = System.currentTimeMillis()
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
        
        feedRepository = FeedRepositoryImpl(feedDao, articleDao, mockParser)
    }
    
    @After
    fun teardown() {
        database.close()
    }
    
    /**
     * 属性 1: 订阅源添加往返一致性
     * 
     * 验证：添加订阅源后，通过getFeed和getAllFeeds检索到的订阅源应该包含相同的URL和解析信息
     */
    @Test
    fun `property 1 - feed addition round trip consistency`() = runTest {
        checkAll(100, Arb.validRssUrl()) { url ->
            // 添加订阅源
            val addResult = feedRepository.addFeed(url)
            addResult.isSuccess shouldBe true
            
            val addedFeed = addResult.getOrNull()
            addedFeed shouldNotBe null
            addedFeed!!
            
            // 验证添加的订阅源包含正确的URL
            addedFeed.url shouldBe url
            addedFeed.title shouldBe "Test Feed"
            addedFeed.description shouldBe "Test Description"
            addedFeed.id shouldNotBe ""
            
            // 通过getFeed检索订阅源
            val getResult = feedRepository.getFeed(addedFeed.id)
            getResult.isSuccess shouldBe true
            
            val retrievedFeed = getResult.getOrNull()
            retrievedFeed shouldNotBe null
            retrievedFeed!!
            
            // 验证往返一致性
            retrievedFeed.id shouldBe addedFeed.id
            retrievedFeed.url shouldBe addedFeed.url
            retrievedFeed.title shouldBe addedFeed.title
            retrievedFeed.description shouldBe addedFeed.description
            retrievedFeed.iconUrl shouldBe addedFeed.iconUrl
            
            // 通过getAllFeeds检索订阅源
            val allFeedsResult = feedRepository.getAllFeeds()
            allFeedsResult.isSuccess shouldBe true
            
            val allFeeds = allFeedsResult.getOrNull()
            allFeeds shouldNotBe null
            allFeeds!!
            
            // 验证订阅源在列表中
            val feedInList = allFeeds.find { it.id == addedFeed.id }
            feedInList shouldNotBe null
            feedInList!!
            
            feedInList.url shouldBe addedFeed.url
            feedInList.title shouldBe addedFeed.title
            feedInList.description shouldBe addedFeed.description
            
            // 清理：删除添加的订阅源
            feedRepository.deleteFeed(addedFeed.id)
        }
    }
}
