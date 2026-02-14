package com.example.rssreader.generators

import com.example.rssreader.domain.model.Article
import com.example.rssreader.domain.model.Feed
import com.example.rssreader.domain.model.ParsedArticle
import com.example.rssreader.domain.model.ParsedFeed
import io.kotest.property.Arb
import io.kotest.property.arbitrary.arbitrary
import io.kotest.property.arbitrary.bool
import io.kotest.property.arbitrary.choice
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.orNull
import io.kotest.property.arbitrary.string
import io.kotest.property.arbitrary.uuid
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Kotest Arb生成器集合
 * 
 * 为属性测试提供测试数据生成器，包括：
 * - validRssUrl: 有效的RSS订阅源URL
 * - feed: Feed领域实体
 * - article: Article领域实体
 * - parsedFeed: ParsedFeed数据类
 * - parsedArticle: ParsedArticle数据类
 * - validRssXml: 有效的RSS 2.0 XML字符串
 * - validAtomXml: 有效的Atom 1.0 XML字符串
 * - invalidXml: 无效的XML字符串
 */
object RssGenerators {
    
    /**
     * 生成有效的RSS订阅源URL
     * 
     * 生成格式为 https://example.com/feed{number}.xml 的URL
     */
    fun Arb.Companion.validRssUrl(): Arb<String> = arbitrary {
        val domain = listOf(
            "example.com",
            "blog.example.org",
            "news.example.net",
            "feeds.example.io"
        ).random()
        val feedId = it.random.nextInt(1, 10000)
        "https://$domain/feed$feedId.xml"
    }
    
    /**
     * 生成Feed领域实体
     * 
     * 生成包含所有必需字段的Feed对象，iconUrl可能为null
     */
    fun Arb.Companion.feed(): Arb<Feed> = arbitrary {
        Feed(
            id = Arb.uuid().bind().toString(),
            url = Arb.validRssUrl().bind(),
            title = Arb.string(minSize = 10, maxSize = 50).bind(),
            description = Arb.string(minSize = 20, maxSize = 200).bind(),
            lastUpdated = Arb.long(min = 0, max = System.currentTimeMillis()).bind(),
            iconUrl = Arb.validRssUrl().orNull(0.3).bind()
        )
    }
    
    /**
     * 生成Article领域实体
     * 
     * @param feedId 指定的订阅源ID，如果不提供则生成随机UUID
     */
    fun Arb.Companion.article(feedId: String? = null): Arb<Article> = arbitrary {
        Article(
            id = Arb.uuid().bind().toString(),
            feedId = feedId ?: Arb.uuid().bind().toString(),
            title = Arb.string(minSize = 10, maxSize = 100).bind(),
            link = Arb.validRssUrl().bind(),
            description = Arb.string(minSize = 50, maxSize = 500).bind(),
            content = Arb.string(minSize = 100, maxSize = 2000).orNull(0.3).bind(),
            author = Arb.string(minSize = 5, maxSize = 50).orNull(0.3).bind(),
            publishedAt = Arb.long(min = 0, max = System.currentTimeMillis()).bind(),
            isRead = Arb.bool().bind(),
            isFavorite = Arb.bool().bind()
        )
    }
    
    /**
     * 生成ParsedArticle数据类
     */
    fun Arb.Companion.parsedArticle(): Arb<ParsedArticle> = arbitrary {
        ParsedArticle(
            title = Arb.string(minSize = 10, maxSize = 100).bind(),
            link = Arb.validRssUrl().bind(),
            description = Arb.string(minSize = 50, maxSize = 500).bind(),
            content = Arb.string(minSize = 100, maxSize = 2000).orNull(0.3).bind(),
            author = Arb.string(minSize = 5, maxSize = 50).orNull(0.3).bind(),
            publishedAt = Arb.long(min = 0, max = System.currentTimeMillis()).bind()
        )
    }
    
    /**
     * 生成ParsedFeed数据类
     * 
     * @param articleCount 生成的文章数量范围
     */
    fun Arb.Companion.parsedFeed(articleCount: IntRange = 1..10): Arb<ParsedFeed> = arbitrary {
        val numArticles = Arb.int(articleCount).bind()
        val articles = List(numArticles) { Arb.parsedArticle().bind() }
        
        ParsedFeed(
            title = Arb.string(minSize = 10, maxSize = 50).bind(),
            description = Arb.string(minSize = 20, maxSize = 200).bind(),
            link = Arb.validRssUrl().bind(),
            articles = articles
        )
    }
    
    /**
     * 生成有效的RSS 2.0 XML字符串
     * 
     * 生成符合RSS 2.0规范的XML文档，包含1-5篇文章
     */
    fun Arb.Companion.validRssXml(): Arb<String> = arbitrary {
        val title = Arb.string(minSize = 10, maxSize = 50).bind()
        val description = Arb.string(minSize = 20, maxSize = 200).bind()
        val link = Arb.validRssUrl().bind()
        
        val numItems = Arb.int(1..5).bind()
        val itemsList = List(numItems) {
            val itemTitle = Arb.string(minSize = 10, maxSize = 100).bind()
            val itemLink = Arb.validRssUrl().bind()
            val itemDescription = Arb.string(minSize = 50, maxSize = 500).bind()
            val itemAuthor = Arb.string(minSize = 5, maxSize = 50).bind()
            val pubDate = formatRfc822Date(Arb.long(min = 0, max = System.currentTimeMillis()).bind())
            
            """
            <item>
                <title>${escapeXml(itemTitle)}</title>
                <link>$itemLink</link>
                <description>${escapeXml(itemDescription)}</description>
                <author>${escapeXml(itemAuthor)}</author>
                <pubDate>$pubDate</pubDate>
            </item>
            """.trimIndent()
        }
        val items = itemsList.joinToString("\n")
        
        """
        <?xml version="1.0" encoding="UTF-8"?>
        <rss version="2.0">
            <channel>
                <title>${escapeXml(title)}</title>
                <description>${escapeXml(description)}</description>
                <link>$link</link>
                $items
            </channel>
        </rss>
        """.trimIndent()
    }
    
    /**
     * 生成有效的Atom 1.0 XML字符串
     * 
     * 生成符合Atom 1.0规范的XML文档，包含1-5篇文章
     */
    fun Arb.Companion.validAtomXml(): Arb<String> = arbitrary {
        val title = Arb.string(minSize = 10, maxSize = 50).bind()
        val subtitle = Arb.string(minSize = 20, maxSize = 200).bind()
        val link = Arb.validRssUrl().bind()
        val updated = formatIso8601Date(System.currentTimeMillis())
        
        val numEntries = Arb.int(1..5).bind()
        val entriesList = List(numEntries) {
            val entryTitle = Arb.string(minSize = 10, maxSize = 100).bind()
            val entryLink = Arb.validRssUrl().bind()
            val entrySummary = Arb.string(minSize = 50, maxSize = 500).bind()
            val entryAuthor = Arb.string(minSize = 5, maxSize = 50).bind()
            val entryUpdated = formatIso8601Date(Arb.long(min = 0, max = System.currentTimeMillis()).bind())
            val entryId = Arb.uuid().bind().toString()
            
            """
            <entry>
                <title>${escapeXml(entryTitle)}</title>
                <link href="$entryLink"/>
                <id>urn:uuid:$entryId</id>
                <updated>$entryUpdated</updated>
                <summary>${escapeXml(entrySummary)}</summary>
                <author>
                    <name>${escapeXml(entryAuthor)}</name>
                </author>
            </entry>
            """.trimIndent()
        }
        val entries = entriesList.joinToString("\n")
        
        """
        <?xml version="1.0" encoding="UTF-8"?>
        <feed xmlns="http://www.w3.org/2005/Atom">
            <title>${escapeXml(title)}</title>
            <subtitle>${escapeXml(subtitle)}</subtitle>
            <link href="$link"/>
            <updated>$updated</updated>
            <id>urn:uuid:${Arb.uuid().bind()}</id>
            $entries
        </feed>
        """.trimIndent()
    }
    
    /**
     * 生成无效的XML字符串
     * 
     * 生成各种格式错误的XML，用于测试错误处理
     */
    fun Arb.Companion.invalidXml(): Arb<String> = Arb.choice(
        arbitrary { "<invalid>" },
        arbitrary { "not xml at all" },
        arbitrary { "<?xml version='1.0'?><unclosed>" },
        arbitrary { "" },
        arbitrary { "<rss><channel><title>Missing closing tags" },
        arbitrary { "<?xml version='1.0'?><rss><channel></rss></channel>" },
        arbitrary { "<rss version='2.0'><channel><item><title>Test</title></channel></rss>" },
        arbitrary { "   \n\t   " }
    )
    
    /**
     * 转义XML特殊字符
     */
    private fun escapeXml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
    
    /**
     * 格式化时间戳为RFC 822日期格式（RSS 2.0使用）
     */
    private fun formatRfc822Date(timestamp: Long): String {
        val formatter = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm:ss Z")
            .withZone(ZoneOffset.UTC)
        return formatter.format(Instant.ofEpochMilli(timestamp))
    }
    
    /**
     * 格式化时间戳为ISO 8601日期格式（Atom 1.0使用）
     */
    private fun formatIso8601Date(timestamp: Long): String {
        return Instant.ofEpochMilli(timestamp).toString()
    }
}
