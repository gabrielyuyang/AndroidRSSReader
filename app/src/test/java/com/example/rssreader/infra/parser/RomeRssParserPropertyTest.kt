package com.example.rssreader.infra.parser

import com.example.rssreader.domain.error.ParseError
import com.example.rssreader.generators.RssGenerators.invalidXml
import com.example.rssreader.generators.RssGenerators.validAtomXml
import com.example.rssreader.generators.RssGenerators.validRssXml
import com.example.rssreader.infra.network.RssApiService
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.result.shouldBeFailure
import io.kotest.matchers.result.shouldBeSuccess
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeBlank
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.property.Arb
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/**
 * RomeRssParser属性测试
 * 
 * 验证RSS解析器在各种输入下的正确性属性
 */
class RomeRssParserPropertyTest {
    
    private lateinit var parser: RomeRssParser
    
    @BeforeEach
    fun setup() {
        // 创建不依赖网络的解析器实例（仅测试parseXml方法）
        // apiService在parseXml中不会被使用，但需要提供一个非null实例
        parser = RomeRssParser(
            apiService = object : RssApiService {
                override suspend fun fetchRssFeed(url: String) = throw UnsupportedOperationException("Not used in parseXml tests")
            }
        )
    }
    
    /**
     * Feature: android-rss-reader, Property 5: RSS解析提取完整信息
     * 
     * 对于任何有效的RSS 2.0或Atom 1.0 XML文档，
     * 解析器应该成功提取文章的标题、链接、描述、发布时间（可选：作者、内容）
     * 
     * 验证需求: 2.2, 2.6
     */
    @Test
    fun `property 5 - RSS parsing extracts complete information from valid RSS 2_0 XML`() = runTest {
        checkAll(100, Arb.validRssXml()) { xmlContent ->
            // 解析应该成功
            val result = parser.parseXml(xmlContent)
            result.shouldBeSuccess()
            
            val parsedFeed = result.getOrThrow()
            
            // 验证订阅源信息被提取
            parsedFeed.title.shouldNotBeBlank()
            parsedFeed.description.shouldNotBeBlank()
            parsedFeed.link.shouldNotBeBlank()
            
            // 验证至少有一篇文章
            parsedFeed.articles.shouldNotBeEmpty()
            
            // 验证每篇文章的必需字段都被提取
            parsedFeed.articles.forEach { article ->
                article.title.shouldNotBeBlank()
                article.link.shouldNotBeBlank()
                article.description.shouldNotBeBlank()
                // publishedAt应该是有效的时间戳（大于0）
                (article.publishedAt > 0) shouldBe true
            }
        }
    }
    
    /**
     * Feature: android-rss-reader, Property 5: RSS解析提取完整信息
     * 
     * 对于任何有效的Atom 1.0 XML文档，
     * 解析器应该成功提取文章的标题、链接、描述、发布时间（可选：作者、内容）
     * 
     * 验证需求: 2.2, 2.6
     */
    @Test
    fun `property 5 - RSS parsing extracts complete information from valid Atom 1_0 XML`() = runTest {
        checkAll(100, Arb.validAtomXml()) { xmlContent ->
            // 解析应该成功
            val result = parser.parseXml(xmlContent)
            result.shouldBeSuccess()
            
            val parsedFeed = result.getOrThrow()
            
            // 验证订阅源信息被提取
            parsedFeed.title.shouldNotBeBlank()
            parsedFeed.link.shouldNotBeBlank()
            // Atom使用subtitle而不是description，可能为空
            
            // 验证至少有一篇文章
            parsedFeed.articles.shouldNotBeEmpty()
            
            // 验证每篇文章的必需字段都被提取
            parsedFeed.articles.forEach { article ->
                article.title.shouldNotBeBlank()
                article.link.shouldNotBeBlank()
                // Atom的summary对应description
                article.description.shouldNotBeBlank()
                // publishedAt应该是有效的时间戳（大于0）
                (article.publishedAt > 0) shouldBe true
            }
        }
    }
    
    /**
     * Feature: android-rss-reader, Property 8: 无效XML返回解析错误
     * 
     * 对于任何格式无效的XML字符串，
     * 解析器应该返回ParseError而不是崩溃或返回部分数据
     * 
     * 验证需求: 2.5
     */
    @Test
    fun `property 8 - invalid XML returns parse error without crashing`() = runTest {
        checkAll(100, Arb.invalidXml()) { invalidXmlContent ->
            // 解析器不应该抛出未捕获的异常
            val result = shouldNotThrowAny {
                parser.parseXml(invalidXmlContent)
            }
            
            // 结果应该是失败
            result.shouldBeFailure()
            
            // 错误类型应该是ParseError
            val exception = result.exceptionOrNull()
            exception.shouldBeInstanceOf<ParseError>()
            
            // ParseError应该包含有意义的错误消息
            exception.message.shouldNotBeBlank()
        }
    }
}
