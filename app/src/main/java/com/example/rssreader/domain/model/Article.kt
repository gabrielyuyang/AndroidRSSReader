package com.example.rssreader.domain.model

/**
 * 文章领域实体
 * 
 * @property id 文章唯一标识符
 * @property feedId 所属订阅源ID
 * @property title 文章标题
 * @property link 文章链接
 * @property description 文章描述/摘要
 * @property content 文章完整内容（可选）
 * @property author 文章作者（可选）
 * @property publishedAt 发布时间戳（毫秒）
 * @property isRead 是否已读
 * @property isFavorite 是否收藏
 */
data class Article(
    val id: String,
    val feedId: String,
    val title: String,
    val link: String,
    val description: String,
    val content: String? = null,
    val author: String? = null,
    val publishedAt: Long,
    val isRead: Boolean = false,
    val isFavorite: Boolean = false
)
