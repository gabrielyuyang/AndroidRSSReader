package com.example.rssreader.infra.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.rssreader.infra.database.dao.ArticleDao
import com.example.rssreader.infra.database.dao.FeedDao
import com.example.rssreader.infra.database.entity.ArticleEntity
import com.example.rssreader.infra.database.entity.FeedEntity

@Database(
    entities = [FeedEntity::class, ArticleEntity::class],
    version = 1
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun feedDao(): FeedDao
    abstract fun articleDao(): ArticleDao
}
