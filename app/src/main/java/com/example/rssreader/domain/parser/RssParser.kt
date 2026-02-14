package com.example.rssreader.domain.parser

import com.example.rssreader.domain.model.ParsedFeed

/**
 * RSS解析器接口
 * 
 * 定义RSS/Atom订阅源解析的核心操作契约
 * 支持RSS 2.0和Atom 1.0格式
 */
interface RssParser {
    /**
     * 从URL解析RSS订阅源
     * 
     * 从指定URL获取RSS XML内容并解析
     * 
     * @param url RSS订阅源URL
     * @return Result<ParsedFeed> 成功时返回解析后的订阅源数据，失败时返回错误
     */
    suspend fun parse(url: String): Result<ParsedFeed>
    
    /**
     * 解析RSS XML字符串
     * 
     * 直接解析提供的XML内容
     * 
     * @param xmlContent RSS XML字符串
     * @return Result<ParsedFeed> 成功时返回解析后的订阅源数据，失败时返回错误
     */
    suspend fun parseXml(xmlContent: String): Result<ParsedFeed>
}
