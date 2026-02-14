package com.example.rssreader.infra.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.rssreader.infra.database.entity.FeedEntity

@Entity(
    tableName = "articles",
    foreignKeys = [
        ForeignKey(
            entity = FeedEntity::class,
            parentColumns = ["id"],
            childColumns = ["feedId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("feedId"), Index("publishedAt")]
)
data class ArticleEntity(
    @PrimaryKey val id: String,
    val feedId: String,
    val title: String,
    val link: String,
    val description: String,
    val content: String?,
    val author: String?,
    val publishedAt: Long,
    val isRead: Boolean,
    val isFavorite: Boolean
)
