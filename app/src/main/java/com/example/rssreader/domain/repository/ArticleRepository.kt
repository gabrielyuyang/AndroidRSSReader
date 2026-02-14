package com.example.rssreader.domain.repository

import com.example.rssreader.domain.model.Article

/**
 * 文章仓储接口
 * 
 * 定义文章管理的核心操作契约
 * 所有方法使用Result<T>封装返回值以支持统一的错误处理
 */
interface ArticleRepository {
    /**
     * 获取单篇文章
     * 
     * @param articleId 文章ID
     * @return Result<Article> 成功时返回文章，失败时返回错误
     */
    suspend fun getArticle(articleId: String): Result<Article>
    
    /**
     * 获取指定订阅源的所有文章
     * 
     * @param feedId 订阅源ID
     * @return Result<List<Article>> 成功时返回文章列表，失败时返回错误
     */
    suspend fun getArticlesByFeed(feedId: String): Result<List<Article>>
    
    /**
     * 获取所有文章（支持分页）
     * 
     * @param limit 返回的最大文章数量
     * @param offset 跳过的文章数量
     * @return Result<List<Article>> 成功时返回文章列表，失败时返回错误
     */
    suspend fun getAllArticles(limit: Int, offset: Int): Result<List<Article>>
    
    /**
     * 标记文章为已读
     * 
     * @param articleId 文章ID
     * @return Result<Unit> 成功时返回Unit，失败时返回错误
     */
    suspend fun markAsRead(articleId: String): Result<Unit>
    
    /**
     * 切换文章收藏状态
     * 
     * @param articleId 文章ID
     * @return Result<Unit> 成功时返回Unit，失败时返回错误
     */
    suspend fun toggleFavorite(articleId: String): Result<Unit>
    
    /**
     * 获取所有收藏的文章
     * 
     * @return Result<List<Article>> 成功时返回收藏文章列表，失败时返回错误
     */
    suspend fun getFavoriteArticles(): Result<List<Article>>
    
    /**
     * 搜索文章
     * 
     * 在文章标题、描述和内容中搜索匹配的关键词
     * 
     * @param query 搜索关键词
     * @return Result<List<Article>> 成功时返回匹配的文章列表，失败时返回错误
     */
    suspend fun searchArticles(query: String): Result<List<Article>>
}
