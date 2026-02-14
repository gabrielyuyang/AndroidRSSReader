package com.example.rssreader.infra.mapper

import com.example.rssreader.domain.model.Article
import com.example.rssreader.domain.model.ParsedArticle
import com.example.rssreader.infra.database.entity.ArticleEntity
import java.util.UUID

fun ArticleEntity.toDomain(): Article = Article(
    id = id,
    feedId = feedId,
    title = title,
    link = link,
    description = description,
    content = content,
    author = author,
    publishedAt = publishedAt,
    isRead = isRead,
    isFavorite = isFavorite
)

fun Article.toEntity(): ArticleEntity = ArticleEntity(
    id = id,
    feedId = feedId,
    title = title,
    link = link,
    description = description,
    content = content,
    author = author,
    publishedAt = publishedAt,
    isRead = isRead,
    isFavorite = isFavorite
)

fun ParsedArticle.toArticle(feedId: String): Article = Article(
    id = UUID.randomUUID().toString(),
    feedId = feedId,
    title = title,
    link = link,
    description = description,
    content = content,
    author = author,
    publishedAt = publishedAt,
    isRead = false,
    isFavorite = false
)
