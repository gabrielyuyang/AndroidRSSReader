package com.example.rssreader.domain.usecase

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.rssreader.domain.error.DuplicateFeedError
import com.example.rssreader.domain.error.InvalidUrlError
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
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.property.Arb
import io.kotest.property.arbitrary.arbitrary
import io.kotest.property.arbitrary.choice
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
 * Property 4: 重复订阅源拒绝
 * Property 28: 无效URL返回格式错误
 * 
 * 验证需求: 1.4, 10.4
 * 
 * 属性描述：
 * - 属性 4: 对于任何已存在的订阅源URL，尝试再次添加相同URL应该返回DuplicateFeedError错误
 * - 属性 28: 对于任何不符合URL格式的字符串（不以http://或https://开头），添加订阅源应该返回InvalidUrlError
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AddFeedUseCasePropertyTest {
    
    private lateinit var database: AppDatabase
    private lateinit var feedDao: FeedDao
    private lateinit var articleDao: ArticleDao
    private lateinit var feedRepository: FeedRepository
    private lateinit var mockParser: RssParser
    private lateinit var addFeedUseCase: AddFeedUseCase
    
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
        addFeedUseCase = AddFeedUseCase(feedRepository)
    }
    
    @After
    fun teardown() {
        database.close()
    }
    
    /**
     * 属性 4: 重复订阅源拒绝
     * 
     * 验证：对于任何已存在的订阅源URL，尝试再次添加相同URL应该返回DuplicateFeedError错误
     */
    @Test
    fun `property 4 - duplicate feed rejection`() = runTest {
        checkAll(100, Arb.validRssUrl()) { url ->
            // 第一次添加应该成功
            val firstResult = addFeedUseCase(url)
            firstResult.isSuccess shouldBe true
            
            val addedFeed = firstResult.getOrNull()!!
            
            // 第二次添加相同URL应该失败
            val secondResult = addFeedUseCase(url)
            secondResult.isFailure shouldBe true
            
            // 验证返回的是DuplicateFeedError
            val exception = secondResult.exceptionOrNull()
            exception.shouldBeInstanceOf<DuplicateFeedError>()
            
            val duplicateError = exception as DuplicateFeedError
            duplicateError.url shouldBe url
            
            // 清理：删除添加的订阅源
            feedRepository.deleteFeed(addedFeed.id)
        }
    }
    
    /**
     * 属性 28: 无效URL返回格式错误
     * 
     * 验证：对于任何不符合URL格式的字符串（不以http://或https://开头），
     * 添加订阅源应该返回InvalidUrlError
     */
    @Test
    fun `property 28 - invalid URL returns format error`() = runTest {
        checkAll(100, Arb.invalidUrl()) { invalidUrl ->
            // 尝试添加无效URL
            val result = addFeedUseCase(invalidUrl)
            result.isFailure shouldBe true
            
            // 验证返回的是InvalidUrlError
            val exception = result.exceptionOrNull()
            exception.shouldBeInstanceOf<InvalidUrlError>()
            
            val invalidUrlError = exception as InvalidUrlError
            invalidUrlError.url shouldBe invalidUrl
        }
    }
    
    /**
     * 生成无效的URL字符串
     * 
     * 生成不以http://或https://开头的各种字符串
     */
    private fun Arb.Companion.invalidUrl(): Arb<String> = Arb.choice(
        arbitrary { "ftp://example.com/feed.xml" },
        arbitrary { "example.com/feed.xml" },
        arbitrary { "www.example.com/feed.xml" },
        arbitrary { "//example.com/feed.xml" },
        arbitrary { "htp://example.com/feed.xml" },
        arbitrary { "htps://example.com/feed.xml" },
        arbitrary { "file:///path/to/feed.xml" },
        arbitrary { "javascript:alert('xss')" },
        arbitrary { "" },
        arbitrary { "   " },
        arbitrary { "not a url at all" },
        arbitrary { "mailto:user@example.com" },
        arbitrary { "tel:+1234567890" }
    )
}
