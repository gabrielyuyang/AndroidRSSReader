package com.example.rssreader.domain.model

/**
 * 解析后的文章数据类
 * 
 * 表示从RSS XML解析出的原始文章信息
 * 
 * @property title 文章标题
 * @property link 文章链接
 * @property description 文章描述/摘要
 * @property content 文章完整内容（可选）
 * @property author 文章作者（可选）
 * @property publishedAt 发布时间戳（毫秒）
 */
data class ParsedArticle(
    val title: String,
    val link: String,
    val description: String,
    val content: String? = null,
    val author: String? = null,
    val publishedAt: Long
)
