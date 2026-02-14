package com.example.rssreader.domain.usecase

import com.example.rssreader.domain.model.Article
import com.example.rssreader.domain.repository.ArticleRepository

/**
 * Use case for searching articles by keyword.
 * 
 * Searches article titles, descriptions, and content for matching keywords.
 * Returns all articles when the query is empty or blank.
 * 
 * Requirements: 7.1, 7.4
 */
class SearchArticlesUseCase(
    private val articleRepository: ArticleRepository
) {
    /**
     * Searches for articles matching the query.
     * 
     * @param query The search keyword (empty/blank returns all articles)
     * @return Result containing the list of matching articles or an error
     */
    suspend operator fun invoke(query: String): Result<List<Article>> {
        // Handle empty query - return all articles
        if (query.isBlank()) {
            return articleRepository.getAllArticles(limit = 100, offset = 0)
        }
        
        // Search for articles matching the query
        return articleRepository.searchArticles(query)
    }
}
