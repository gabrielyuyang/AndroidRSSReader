package com.example.rssreader.infra.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.rssreader.infra.database.entity.FeedEntity

@Dao
interface FeedDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(feed: FeedEntity)
    
    @Delete
    suspend fun delete(feed: FeedEntity)
    
    @Update
    suspend fun update(feed: FeedEntity)
    
    @Query("SELECT * FROM feeds WHERE id = :feedId")
    suspend fun getById(feedId: String): FeedEntity?
    
    @Query("SELECT * FROM feeds ORDER BY lastUpdated DESC")
    suspend fun getAll(): List<FeedEntity>
}
