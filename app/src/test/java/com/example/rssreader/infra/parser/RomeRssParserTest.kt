package com.example.rssreader.infra.parser

import com.example.rssreader.domain.error.NetworkError
import com.example.rssreader.domain.error.ParseError
import com.example.rssreader.infra.network.RssApiService
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import retrofit2.Retrofit
import java.net.HttpURLConnection

/**
 * Feature: android-rss-reader
 * 单元测试 - RSS解析器
 * 
 * 测试RomeRssParser的核心功能：
 * - 有效RSS 2.0 XML解析
 * - 有效Atom 1.0 XML解析
 * - 无效XML错误处理
 * - 网络错误处理
 * 
 * 使用MockWebServer模拟网络响应
 * 
 * 验证需求: 2.2, 2.5, 2.6
 */
class RomeRssParserTest {
    
    private lateinit var mockWebServer: MockWebServer
    private lateinit var apiService: RssApiService
    private lateinit var parser: RomeRssParser
    
    @BeforeEach
    fun setup() {
        mockWebServer = MockWebServer()
        mockWebServer.start()
        
        val retrofit = Retrofit.Builder()
            .baseUrl(mockWebServer.url("/"))
            .build()
        
        apiService = retrofit.create(RssApiService::class.java)
        parser = RomeRssParser(apiService)
    }
    
    @AfterEach
    fun tearDown() {
        mockWebServer.shutdown()
    }
    
    /**
     * 测试有效RSS 2.0 XML解析
     * 
     * 验证需求: 2.2, 2.6
     * 
     * 验证解析器能够：
     * 1. 成功解析标准RSS 2.0格式
     * 2. 提取订阅源标题、描述、链接
     * 3. 提取文章标题、链接、描述、作者、发布时间
     * 4. 返回正确数量的文章
     */
    @Test
    fun `parseXml should successfully parse valid RSS 2_0 XML`() = runTest {
        // Given: 有效的RSS 2.0 XML
        val rssXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0">
                <channel>
                    <title>Test Feed</title>
                    <description>Test Description</description>
                    <link>https://example.com</link>
                    <item>
                        <title>Article 1</title>
                        <link>https://example.com/article1</link>
                        <description>Article 1 description</description>
                        <author>John Doe</author>
                        <pubDate>Mon, 01 Jan 2024 12:00:00 +0000</pubDate>
                    </item>
                    <item>
                        <title>Article 2</title>
                        <link>https://example.com/article2</link>
                        <description>Article 2 description</description>
                        <author>Jane Smith</author>
                        <pubDate>Tue, 02 Jan 2024 12:00:00 +0000</pubDate>
                    </item>
                </channel>
            </rss>
        """.trimIndent()
        
        // When: 解析XML
        val result = parser.parseXml(rssXml)
        
        // Then: 解析成功
        assertTrue(result.isSuccess)
        
        val parsedFeed = result.getOrNull()
        assertNotNull(parsedFeed)
        
        // 验证订阅源信息
        assertEquals("Test Feed", parsedFeed!!.title)
        assertEquals("Test Description", parsedFeed.description)
        assertEquals("https://example.com", parsedFeed.link)
        
        // 验证文章数量
        assertEquals(2, parsedFeed.articles.size)
        
        // 验证第一篇文章
        val article1 = parsedFeed.articles[0]
        assertEquals("Article 1", article1.title)
        assertEquals("https://example.com/article1", article1.link)
        assertEquals("Article 1 description", article1.description)
        assertEquals("John Doe", article1.author)
        assertTrue(article1.publishedAt > 0)
        
        // 验证第二篇文章
        val article2 = parsedFeed.articles[1]
        assertEquals("Article 2", article2.title)
        assertEquals("https://example.com/article2", article2.link)
        assertEquals("Article 2 description", article2.description)
        assertEquals("Jane Smith", article2.author)
        assertTrue(article2.publishedAt > 0)
    }

    /**
     * 测试有效Atom 1.0 XML解析
     * 
     * 验证需求: 2.2, 2.6
     * 
     * 验证解析器能够：
     * 1. 成功解析标准Atom 1.0格式
     * 2. 提取订阅源标题、副标题（作为描述）、链接
     * 3. 提取文章标题、链接、摘要、作者、更新时间
     * 4. 返回正确数量的文章
     */
    @Test
    fun `parseXml should successfully parse valid Atom 1_0 XML`() = runTest {
        // Given: 有效的Atom 1.0 XML
        val atomXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom">
                <title>Test Atom Feed</title>
                <subtitle>Test Atom Description</subtitle>
                <link href="https://example.com"/>
                <updated>2024-01-01T12:00:00Z</updated>
                <id>urn:uuid:12345</id>
                <entry>
                    <title>Atom Article 1</title>
                    <link href="https://example.com/atom1"/>
                    <id>urn:uuid:article1</id>
                    <updated>2024-01-01T12:00:00Z</updated>
                    <summary>Atom article 1 summary</summary>
                    <author>
                        <name>Alice Johnson</name>
                    </author>
                </entry>
                <entry>
                    <title>Atom Article 2</title>
                    <link href="https://example.com/atom2"/>
                    <id>urn:uuid:article2</id>
                    <updated>2024-01-02T12:00:00Z</updated>
                    <summary>Atom article 2 summary</summary>
                    <author>
                        <name>Bob Williams</name>
                    </author>
                </entry>
            </feed>
        """.trimIndent()
        
        // When: 解析XML
        val result = parser.parseXml(atomXml)
        
        // Then: 解析成功
        assertTrue(result.isSuccess)
        
        val parsedFeed = result.getOrNull()
        assertNotNull(parsedFeed)
        
        // 验证订阅源信息
        assertEquals("Test Atom Feed", parsedFeed!!.title)
        assertEquals("Test Atom Description", parsedFeed.description)
        assertEquals("https://example.com", parsedFeed.link)
        
        // 验证文章数量
        assertEquals(2, parsedFeed.articles.size)
        
        // 验证第一篇文章
        val article1 = parsedFeed.articles[0]
        assertEquals("Atom Article 1", article1.title)
        assertEquals("https://example.com/atom1", article1.link)
        assertEquals("Atom article 1 summary", article1.description)
        assertEquals("Alice Johnson", article1.author)
        assertTrue(article1.publishedAt > 0)
        
        // 验证第二篇文章
        val article2 = parsedFeed.articles[1]
        assertEquals("Atom Article 2", article2.title)
        assertEquals("https://example.com/atom2", article2.link)
        assertEquals("Atom article 2 summary", article2.description)
        assertEquals("Bob Williams", article2.author)
        assertTrue(article2.publishedAt > 0)
    }
    
    /**
     * 测试RSS 2.0 XML解析 - 包含内容字段
     * 
     * 验证需求: 2.2
     * 
     * 验证解析器能够提取文章的content字段（如果存在）
     */
    @Test
    fun `parseXml should extract content field from RSS 2_0`() = runTest {
        // Given: 包含content字段的RSS 2.0 XML
        val rssXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0" xmlns:content="http://purl.org/rss/1.0/modules/content/">
                <channel>
                    <title>Test Feed</title>
                    <description>Test Description</description>
                    <link>https://example.com</link>
                    <item>
                        <title>Article with Content</title>
                        <link>https://example.com/article</link>
                        <description>Short description</description>
                        <content:encoded><![CDATA[<p>Full HTML content here</p>]]></content:encoded>
                        <pubDate>Mon, 01 Jan 2024 12:00:00 +0000</pubDate>
                    </item>
                </channel>
            </rss>
        """.trimIndent()
        
        // When: 解析XML
        val result = parser.parseXml(rssXml)
        
        // Then: 解析成功并提取content
        assertTrue(result.isSuccess)
        val parsedFeed = result.getOrNull()!!
        
        assertEquals(1, parsedFeed.articles.size)
        val article = parsedFeed.articles[0]
        assertNotNull(article.content)
        assertTrue(article.content!!.contains("Full HTML content here"))
    }
    
    /**
     * 测试无效XML错误处理 - 格式错误的XML
     * 
     * 验证需求: 2.5
     * 
     * 验证解析器能够：
     * 1. 检测格式错误的XML
     * 2. 返回ParseError而不是崩溃
     * 3. 错误消息包含有用信息
     */
    @Test
    fun `parseXml should return ParseError for malformed XML`() = runTest {
        // Given: 格式错误的XML（缺少闭合标签）
        val invalidXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0">
                <channel>
                    <title>Unclosed Tag
                </channel>
            </rss>
        """.trimIndent()
        
        // When: 解析XML
        val result = parser.parseXml(invalidXml)
        
        // Then: 返回ParseError
        assertTrue(result.isFailure)
        
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception is ParseError)
        
        val parseError = exception as ParseError
        assertEquals("Failed to parse RSS XML", parseError.message)
        assertNotNull(parseError.cause)
    }
    
    /**
     * 测试无效XML错误处理 - 非XML内容
     * 
     * 验证需求: 2.5
     * 
     * 验证解析器能够处理完全不是XML的内容
     */
    @Test
    fun `parseXml should return ParseError for non-XML content`() = runTest {
        // Given: 非XML内容
        val notXml = "This is just plain text, not XML at all"
        
        // When: 解析
        val result = parser.parseXml(notXml)
        
        // Then: 返回ParseError
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is ParseError)
    }
    
    /**
     * 测试无效XML错误处理 - 空字符串
     * 
     * 验证需求: 2.5
     * 
     * 验证解析器能够处理空输入
     */
    @Test
    fun `parseXml should return ParseError for empty string`() = runTest {
        // Given: 空字符串
        val emptyXml = ""
        
        // When: 解析
        val result = parser.parseXml(emptyXml)
        
        // Then: 返回ParseError
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is ParseError)
    }
    
    /**
     * 测试无效XML错误处理 - 标签不匹配
     * 
     * 验证需求: 2.5
     * 
     * 验证解析器能够检测标签不匹配的XML
     */
    @Test
    fun `parseXml should return ParseError for mismatched tags`() = runTest {
        // Given: 标签不匹配的XML
        val mismatchedXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0">
                <channel>
                    <title>Test</title>
                </rss>
            </channel>
        """.trimIndent()
        
        // When: 解析
        val result = parser.parseXml(mismatchedXml)
        
        // Then: 返回ParseError
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is ParseError)
    }

    /**
     * 测试从URL解析 - 成功场景
     * 
     * 验证需求: 2.2, 2.6
     * 
     * 使用MockWebServer模拟网络响应
     * 验证parse方法能够：
     * 1. 发起网络请求
     * 2. 获取响应内容
     * 3. 解析RSS XML
     */
    @Test
    fun `parse should fetch and parse RSS from URL successfully`() = runTest {
        // Given: MockWebServer返回有效的RSS XML
        val rssXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0">
                <channel>
                    <title>Network Feed</title>
                    <description>Feed from network</description>
                    <link>https://example.com</link>
                    <item>
                        <title>Network Article</title>
                        <link>https://example.com/article</link>
                        <description>Article from network</description>
                        <pubDate>Mon, 01 Jan 2024 12:00:00 +0000</pubDate>
                    </item>
                </channel>
            </rss>
        """.trimIndent()
        
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(HttpURLConnection.HTTP_OK)
                .setBody(rssXml)
        )
        
        val url = mockWebServer.url("/feed.xml").toString()
        
        // When: 从URL解析
        val result = parser.parse(url)
        
        // Then: 解析成功
        assertTrue(result.isSuccess)
        
        val parsedFeed = result.getOrNull()!!
        assertEquals("Network Feed", parsedFeed.title)
        assertEquals("Feed from network", parsedFeed.description)
        assertEquals(1, parsedFeed.articles.size)
        assertEquals("Network Article", parsedFeed.articles[0].title)
    }
    
    /**
     * 测试从URL解析 - 网络错误
     * 
     * 验证需求: 2.4
     * 
     * 验证parse方法能够：
     * 1. 检测网络错误
     * 2. 返回NetworkError
     * 3. 包含有用的错误信息
     */
    @Test
    fun `parse should return NetworkError when request fails`() = runTest {
        // Given: MockWebServer返回错误响应
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(HttpURLConnection.HTTP_NOT_FOUND)
                .setBody("Not Found")
        )
        
        val url = mockWebServer.url("/nonexistent.xml").toString()
        
        // When: 从URL解析
        val result = parser.parse(url)
        
        // Then: 返回NetworkError
        assertTrue(result.isFailure)
        
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception is NetworkError)
        
        val networkError = exception as NetworkError
        assertTrue(networkError.message.contains(url))
    }
    
    /**
     * 测试从URL解析 - 服务器返回无效XML
     * 
     * 验证需求: 2.5
     * 
     * 验证当服务器返回无效XML时，parse方法返回ParseError
     */
    @Test
    fun `parse should return ParseError when server returns invalid XML`() = runTest {
        // Given: MockWebServer返回无效XML
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(HttpURLConnection.HTTP_OK)
                .setBody("This is not XML")
        )
        
        val url = mockWebServer.url("/invalid.xml").toString()
        
        // When: 从URL解析
        val result = parser.parse(url)
        
        // Then: 返回ParseError
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is ParseError)
    }
    
    /**
     * 测试RSS 2.0解析 - 处理缺失可选字段
     * 
     * 验证需求: 2.2
     * 
     * 验证解析器能够处理缺少可选字段（author, content）的文章
     */
    @Test
    fun `parseXml should handle missing optional fields in RSS 2_0`() = runTest {
        // Given: 缺少可选字段的RSS XML
        val rssXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0">
                <channel>
                    <title>Test Feed</title>
                    <description>Test Description</description>
                    <link>https://example.com</link>
                    <item>
                        <title>Minimal Article</title>
                        <link>https://example.com/minimal</link>
                        <description>Only required fields</description>
                    </item>
                </channel>
            </rss>
        """.trimIndent()
        
        // When: 解析XML
        val result = parser.parseXml(rssXml)
        
        // Then: 解析成功，可选字段为null
        assertTrue(result.isSuccess)
        
        val parsedFeed = result.getOrNull()!!
        assertEquals(1, parsedFeed.articles.size)
        
        val article = parsedFeed.articles[0]
        assertEquals("Minimal Article", article.title)
        assertEquals("https://example.com/minimal", article.link)
        assertEquals("Only required fields", article.description)
        // author和content可能为null
        assertTrue(article.publishedAt > 0)
    }
    
    /**
     * 测试Atom 1.0解析 - 处理缺失可选字段
     * 
     * 验证需求: 2.2
     * 
     * 验证解析器能够处理缺少可选字段的Atom条目
     */
    @Test
    fun `parseXml should handle missing optional fields in Atom 1_0`() = runTest {
        // Given: 缺少可选字段的Atom XML
        val atomXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom">
                <title>Test Atom Feed</title>
                <link href="https://example.com"/>
                <updated>2024-01-01T12:00:00Z</updated>
                <id>urn:uuid:12345</id>
                <entry>
                    <title>Minimal Entry</title>
                    <link href="https://example.com/minimal"/>
                    <id>urn:uuid:entry1</id>
                    <updated>2024-01-01T12:00:00Z</updated>
                </entry>
            </feed>
        """.trimIndent()
        
        // When: 解析XML
        val result = parser.parseXml(atomXml)
        
        // Then: 解析成功，可选字段为空或null
        assertTrue(result.isSuccess)
        
        val parsedFeed = result.getOrNull()!!
        assertEquals(1, parsedFeed.articles.size)
        
        val article = parsedFeed.articles[0]
        assertEquals("Minimal Entry", article.title)
        assertEquals("https://example.com/minimal", article.link)
        // description, author, content可能为空或null
        assertTrue(article.publishedAt > 0)
    }
}
