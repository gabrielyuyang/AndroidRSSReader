package com.example.rssreader.domain.model

/**
 * 订阅源领域实体
 * 
 * @property id 订阅源唯一标识符
 * @property url RSS订阅源URL
 * @property title 订阅源标题
 * @property description 订阅源描述
 * @property lastUpdated 最后更新时间戳（毫秒）
 * @property iconUrl 订阅源图标URL（可选）
 */
data class Feed(
    val id: String,
    val url: String,
    val title: String,
    val description: String,
    val lastUpdated: Long,
    val iconUrl: String? = null
)
