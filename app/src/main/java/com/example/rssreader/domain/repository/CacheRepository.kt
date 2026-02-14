package com.example.rssreader.domain.repository

/**
 * 缓存仓储接口
 * 
 * 定义离线缓存管理的核心操作契约
 * 所有方法使用Result<T>封装返回值以支持统一的错误处理
 */
interface CacheRepository {
    /**
     * 缓存文章内容
     * 
     * @param articleId 文章ID
     * @param content 文章内容
     * @return Result<Unit> 成功时返回Unit，失败时返回错误
     */
    suspend fun cacheArticleContent(articleId: String, content: String): Result<Unit>
    
    /**
     * 获取缓存的文章内容
     * 
     * @param articleId 文章ID
     * @return Result<String?> 成功时返回缓存内容（如果存在），失败时返回错误
     */
    suspend fun getCachedContent(articleId: String): Result<String?>
    
    /**
     * 清理旧缓存
     * 
     * 删除最旧的缓存文件直到总大小低于指定限制
     * 
     * @param maxSizeBytes 最大缓存大小（字节）
     * @return Result<Unit> 成功时返回Unit，失败时返回错误
     */
    suspend fun clearOldCache(maxSizeBytes: Long): Result<Unit>
    
    /**
     * 获取当前缓存大小
     * 
     * @return Result<Long> 成功时返回缓存大小（字节），失败时返回错误
     */
    suspend fun getCacheSize(): Result<Long>
}
