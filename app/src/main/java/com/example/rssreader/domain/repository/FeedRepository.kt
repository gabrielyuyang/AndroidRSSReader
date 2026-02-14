package com.example.rssreader.domain.repository

import com.example.rssreader.domain.model.Article
import com.example.rssreader.domain.model.Feed

/**
 * 订阅源仓储接口
 * 
 * 定义订阅源管理的核心操作契约
 * 所有方法使用Result<T>封装返回值以支持统一的错误处理
 */
interface FeedRepository {
    /**
     * 添加新的订阅源
     * 
     * @param url RSS订阅源URL
     * @return Result<Feed> 成功时返回创建的订阅源，失败时返回错误
     */
    suspend fun addFeed(url: String): Result<Feed>
    
    /**
     * 删除订阅源
     * 
     * @param feedId 订阅源ID
     * @return Result<Unit> 成功时返回Unit，失败时返回错误
     */
    suspend fun deleteFeed(feedId: String): Result<Unit>
    
    /**
     * 更新订阅源信息
     * 
     * @param feed 更新后的订阅源实体
     * @return Result<Unit> 成功时返回Unit，失败时返回错误
     */
    suspend fun updateFeed(feed: Feed): Result<Unit>
    
    /**
     * 获取单个订阅源
     * 
     * @param feedId 订阅源ID
     * @return Result<Feed> 成功时返回订阅源，失败时返回错误
     */
    suspend fun getFeed(feedId: String): Result<Feed>
    
    /**
     * 获取所有订阅源
     * 
     * @return Result<List<Feed>> 成功时返回订阅源列表，失败时返回错误
     */
    suspend fun getAllFeeds(): Result<List<Feed>>
    
    /**
     * 刷新订阅源内容
     * 
     * 从网络获取最新的RSS内容并更新本地数据
     * 
     * @param feedId 订阅源ID
     * @return Result<List<Article>> 成功时返回新获取的文章列表，失败时返回错误
     */
    suspend fun refreshFeed(feedId: String): Result<List<Article>>
}
