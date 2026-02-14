package com.example.rssreader.infra.repository

import android.content.Context
import com.example.rssreader.domain.error.StorageError
import com.example.rssreader.domain.repository.CacheRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

/**
 * 缓存仓储实现
 * 
 * 实现CacheRepository接口，提供离线缓存管理的具体实现
 * 使用文件系统进行内容缓存
 */
class CacheRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : CacheRepository {
    
    private val cacheDir = File(context.cacheDir, "articles")
    
    init {
        if (!cacheDir.exists()) {
            cacheDir.mkdirs()
        }
    }
    
    override suspend fun cacheArticleContent(articleId: String, content: String): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                val file = File(cacheDir, "$articleId.txt")
                file.writeText(content)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(StorageError("Failed to cache article content", e))
            }
        }
    }
    
    override suspend fun getCachedContent(articleId: String): Result<String?> {
        return withContext(Dispatchers.IO) {
            try {
                val file = File(cacheDir, "$articleId.txt")
                if (file.exists()) {
                    Result.success(file.readText())
                } else {
                    Result.success(null)
                }
            } catch (e: Exception) {
                Result.failure(StorageError("Failed to read cached content", e))
            }
        }
    }
    
    override suspend fun clearOldCache(maxSizeBytes: Long): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                val files = cacheDir.listFiles()?.sortedBy { it.lastModified() } ?: emptyList()
                var totalSize = files.sumOf { it.length() }
                
                for (file in files) {
                    if (totalSize <= maxSizeBytes) break
                    totalSize -= file.length()
                    file.delete()
                }
                
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(StorageError("Failed to clear old cache", e))
            }
        }
    }
    
    override suspend fun getCacheSize(): Result<Long> {
        return withContext(Dispatchers.IO) {
            try {
                val size = cacheDir.listFiles()?.sumOf { it.length() } ?: 0L
                Result.success(size)
            } catch (e: Exception) {
                Result.failure(StorageError("Failed to get cache size", e))
            }
        }
    }
}
