package com.example.rssreader.infra.mapper

import com.example.rssreader.domain.model.Feed
import com.example.rssreader.infra.database.entity.FeedEntity

fun FeedEntity.toDomain(): Feed = Feed(
    id = id,
    url = url,
    title = title,
    description = description,
    lastUpdated = lastUpdated,
    iconUrl = iconUrl
)

fun Feed.toEntity(): FeedEntity = FeedEntity(
    id = id,
    url = url,
    title = title,
    description = description,
    lastUpdated = lastUpdated,
    iconUrl = iconUrl
)
