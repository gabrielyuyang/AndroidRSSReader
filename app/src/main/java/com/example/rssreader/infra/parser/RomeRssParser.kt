package com.example.rssreader.infra.parser

import com.example.rssreader.domain.error.NetworkError
import com.example.rssreader.domain.error.ParseError
import com.example.rssreader.domain.model.ParsedArticle
import com.example.rssreader.domain.model.ParsedFeed
import com.example.rssreader.domain.parser.RssParser
import com.example.rssreader.infra.network.RssApiService
import com.rometools.rome.io.SyndFeedInput
import com.rometools.rome.io.XmlReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.StringReader
import javax.inject.Inject

/**
 * Rome Tools RSS解析器实现
 * 
 * 使用Rome Tools库实现RSS/Atom订阅源解析
 * 支持RSS 2.0和Atom 1.0格式
 * 
 * @property apiService Retrofit API服务，用于获取RSS内容
 */
class RomeRssParser @Inject constructor(
    private val apiService: RssApiService
) : RssParser {
    
    /**
     * 从URL解析RSS订阅源
     * 
     * 从指定URL获取RSS XML内容并解析
     * 所有网络和解析异常都会被捕获并转换为适当的错误类型
     * 
     * @param url RSS订阅源URL
     * @return Result<ParsedFeed> 成功时返回解析后的订阅源数据，失败时返回NetworkError或ParseError
     */
    override suspend fun parse(url: String): Result<ParsedFeed> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.fetchRssFeed(url)
                val xmlContent = response.string()
                parseXml(xmlContent)
            } catch (e: Exception) {
                Result.failure(NetworkError("Failed to fetch RSS feed from $url", e))
            }
        }
    }
    
    /**
     * 解析RSS XML字符串
     * 
     * 直接解析提供的XML内容
     * 支持RSS 2.0和Atom 1.0格式
     * 
     * @param xmlContent RSS XML字符串
     * @return Result<ParsedFeed> 成功时返回解析后的订阅源数据，失败时返回ParseError
     */
    override suspend fun parseXml(xmlContent: String): Result<ParsedFeed> {
        return withContext(Dispatchers.IO) {
            try {
                val input = SyndFeedInput()
                val reader = StringReader(xmlContent)
                val feed = input.build(reader)
                
                val articles = feed.entries?.map { entry ->
                    ParsedArticle(
                        title = entry.title ?: "",
                        link = entry.link ?: "",
                        description = entry.description?.value ?: "",
                        content = entry.contents?.firstOrNull()?.value,
                        author = entry.author,
                        publishedAt = entry.publishedDate?.time ?: System.currentTimeMillis()
                    )
                } ?: emptyList()
                
                Result.success(
                    ParsedFeed(
                        title = feed.title ?: "",
                        description = feed.description ?: "",
                        link = feed.link ?: "",
                        articles = articles
                    )
                )
            } catch (e: Exception) {
                Result.failure(ParseError("Failed to parse RSS XML", e))
            }
        }
    }
}
