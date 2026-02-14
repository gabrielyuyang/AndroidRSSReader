package com.example.rssreader.generators

import com.example.rssreader.generators.RssGenerators.article
import com.example.rssreader.generators.RssGenerators.feed
import com.example.rssreader.generators.RssGenerators.invalidXml
import com.example.rssreader.generators.RssGenerators.parsedArticle
import com.example.rssreader.generators.RssGenerators.parsedFeed
import com.example.rssreader.generators.RssGenerators.validAtomXml
import com.example.rssreader.generators.RssGenerators.validRssUrl
import com.example.rssreader.generators.RssGenerators.validRssXml
import io.kotest.matchers.comparables.shouldBeGreaterThanOrEqualTo
import io.kotest.matchers.comparables.shouldBeLessThanOrEqualTo
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.longs.shouldBeInRange
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldStartWith
import io.kotest.property.Arb
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * 测试RssGenerators生成器
 * 
 * 验证生成的测试数据符合约束条件
 */
class RssGeneratorsTest {
    
    @Test
    fun `validRssUrl generates valid HTTPS URLs`() = runTest {
        checkAll(100, Arb.validRssUrl()) { url ->
            url shouldStartWith "https://"
            url shouldContain ".xml"
        }
    }
    
    @Test
    fun `feed generator creates valid Feed objects`() = runTest {
        checkAll(100, Arb.feed()) { feed ->
            feed.id shouldNotBe ""
            feed.url shouldStartWith "https://"
            feed.title.length.shouldBeInRange(10..50)
            feed.description.length.shouldBeInRange(20..200)
            feed.lastUpdated.shouldBeGreaterThanOrEqualTo(0L)
            feed.lastUpdated.shouldBeLessThanOrEqualTo(System.currentTimeMillis())
        }
    }
    
    @Test
    fun `article generator creates valid Article objects`() = runTest {
        val testFeedId = "test-feed-123"
        checkAll(100, Arb.article(testFeedId)) { article ->
            article.id shouldNotBe ""
            article.feedId shouldBe testFeedId
            article.title.length.shouldBeInRange(10..100)
            article.link shouldStartWith "https://"
            article.description.length.shouldBeInRange(50..500)
            article.publishedAt.shouldBeGreaterThanOrEqualTo(0L)
            article.publishedAt.shouldBeLessThanOrEqualTo(System.currentTimeMillis())
        }
    }
    
    @Test
    fun `parsedArticle generator creates valid ParsedArticle objects`() = runTest {
        checkAll(100, Arb.parsedArticle()) { article ->
            article.title.length.shouldBeInRange(10..100)
            article.link shouldStartWith "https://"
            article.description.length.shouldBeInRange(50..500)
            article.publishedAt.shouldBeGreaterThanOrEqualTo(0L)
            article.publishedAt.shouldBeLessThanOrEqualTo(System.currentTimeMillis())
        }
    }
    
    @Test
    fun `parsedFeed generator creates valid ParsedFeed objects`() = runTest {
        checkAll(100, Arb.parsedFeed(1..5)) { feed ->
            feed.title.length.shouldBeInRange(10..50)
            feed.description.length.shouldBeInRange(20..200)
            feed.link shouldStartWith "https://"
            feed.articles.size.shouldBeInRange(1..5)
            feed.articles.forEach { article ->
                article.title shouldNotBe ""
                article.link shouldStartWith "https://"
            }
        }
    }
    
    @Test
    fun `validRssXml generates valid RSS 2_0 XML`() = runTest {
        checkAll(50, Arb.validRssXml()) { xml ->
            xml shouldContain "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
            xml shouldContain "<rss version=\"2.0\">"
            xml shouldContain "<channel>"
            xml shouldContain "<title>"
            xml shouldContain "<description>"
            xml shouldContain "<link>"
            xml shouldContain "<item>"
            xml shouldContain "</channel>"
            xml shouldContain "</rss>"
        }
    }
    
    @Test
    fun `validAtomXml generates valid Atom 1_0 XML`() = runTest {
        checkAll(50, Arb.validAtomXml()) { xml ->
            xml shouldContain "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
            xml shouldContain "<feed xmlns=\"http://www.w3.org/2005/Atom\">"
            xml shouldContain "<title>"
            xml shouldContain "<subtitle>"
            xml shouldContain "<link href="
            xml shouldContain "<entry>"
            xml shouldContain "</feed>"
        }
    }
    
    @Test
    fun `invalidXml generates various invalid XML formats`() = runTest {
        val generatedXmls = mutableSetOf<String>()
        
        // 收集所有生成的XML字符串
        checkAll(100, Arb.invalidXml()) { xml ->
            generatedXmls.add(xml)
        }
        
        // 验证生成器产生了多种不同的无效XML格式
        // 至少应该有3种不同的格式（实际上生成器定义了8种）
        generatedXmls.size shouldBeGreaterThanOrEqualTo 3
        
        // 验证这些字符串的"无效性"由 RomeRssParserPropertyTest 中的 property 8 测试负责
        // 这里只需确保生成器能产生多样化的测试数据
    }
}
