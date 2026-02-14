package com.example.rssreader.domain.model

/**
 * 订阅源与文章聚合类
 * 
 * 表示一个订阅源及其关联的所有文章
 * 
 * @property feed 订阅源实体
 * @property articles 该订阅源的文章列表
 */
data class FeedWithArticles(
    val feed: Feed,
    val articles: List<Article>
)
