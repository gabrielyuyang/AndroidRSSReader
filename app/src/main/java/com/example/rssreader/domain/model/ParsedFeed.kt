package com.example.rssreader.domain.model

/**
 * 解析后的订阅源数据类
 * 
 * 表示从RSS XML解析出的原始订阅源信息
 * 
 * @property title 订阅源标题
 * @property description 订阅源描述
 * @property link 订阅源链接
 * @property articles 解析出的文章列表
 */
data class ParsedFeed(
    val title: String,
    val description: String,
    val link: String,
    val articles: List<ParsedArticle>
)
