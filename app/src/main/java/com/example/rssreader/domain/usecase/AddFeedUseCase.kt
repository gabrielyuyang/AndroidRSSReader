package com.example.rssreader.domain.usecase

import com.example.rssreader.domain.error.DuplicateFeedError
import com.example.rssreader.domain.error.InvalidUrlError
import com.example.rssreader.domain.model.Feed
import com.example.rssreader.domain.repository.FeedRepository

/**
 * Use case for adding a new RSS feed subscription.
 * 
 * Validates the URL format and checks for duplicate feeds before adding.
 * 
 * Requirements: 1.1, 1.4
 */
class AddFeedUseCase(
    private val feedRepository: FeedRepository
) {
    /**
     * Adds a new feed subscription.
     * 
     * @param url The RSS feed URL to add
     * @return Result containing the added Feed or an error
     */
    suspend operator fun invoke(url: String): Result<Feed> {
        // Validate URL format
        if (!isValidUrl(url)) {
            return Result.failure(InvalidUrlError(url))
        }
        
        // Check for duplicate feeds
        val existingFeeds = feedRepository.getAllFeeds().getOrElse { 
            return Result.failure(it) 
        }
        if (existingFeeds.any { it.url == url }) {
            return Result.failure(DuplicateFeedError(url))
        }
        
        // Add the feed
        return feedRepository.addFeed(url)
    }
    
    /**
     * Validates that the URL starts with http:// or https://
     */
    private fun isValidUrl(url: String): Boolean {
        return url.startsWith("http://") || url.startsWith("https://")
    }
}
