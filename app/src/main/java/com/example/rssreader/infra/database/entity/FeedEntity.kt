package com.example.rssreader.infra.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "feeds")
data class FeedEntity(
    @PrimaryKey val id: String,
    val url: String,
    val title: String,
    val description: String,
    val lastUpdated: Long,
    val iconUrl: String?
)
