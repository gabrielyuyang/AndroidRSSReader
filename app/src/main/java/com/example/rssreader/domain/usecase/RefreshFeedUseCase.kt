package com.example.rssreader.domain.usecase

import com.example.rssreader.domain.model.Article
import com.example.rssreader.domain.repository.CacheRepository
import com.example.rssreader.domain.repository.FeedRepository

/**
 * Use case for refreshing an RSS feed and caching article content.
 * 
 * Fetches the latest articles from the feed and caches their content for offline access.
 * 
 * Requirements: 2.1, 5.1
 */
class RefreshFeedUseCase(
    private val feedRepository: FeedRepository,
    private val cacheRepository: CacheRepository
) {
    /**
     * Refreshes a feed and caches article content.
     * 
     * @param feedId The ID of the feed to refresh
     * @return Result containing the list of refreshed articles or an error
     */
    suspend operator fun invoke(feedId: String): Result<List<Article>> {
        // Refresh the feed to get latest articles
        val articles = feedRepository.refreshFeed(feedId).getOrElse {
            return Result.failure(it)
        }
        
        // Cache article content for offline access
        articles.forEach { article ->
            article.content?.let { content ->
                cacheRepository.cacheArticleContent(article.id, content)
                // Ignore cache failures - they shouldn't prevent the refresh operation
            }
        }
        
        return Result.success(articles)
    }
}
