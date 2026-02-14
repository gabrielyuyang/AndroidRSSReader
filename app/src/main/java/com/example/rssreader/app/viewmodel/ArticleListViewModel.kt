package com.example.rssreader.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rssreader.app.util.ErrorMessageMapper
import com.example.rssreader.domain.model.Article
import com.example.rssreader.domain.repository.ArticleRepository
import com.example.rssreader.domain.usecase.SearchArticlesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for managing the article list screen.
 * 
 * Handles loading articles (all or filtered by feed), searching, and managing
 * article read/favorite status. Uses StateFlow to manage UI state and search query.
 * 
 * Requirements: 3.1, 3.2, 4.3, 6.1, 6.4, 7.1, 7.5
 */
@HiltViewModel
class ArticleListViewModel @Inject constructor(
    private val articleRepository: ArticleRepository,
    private val searchArticlesUseCase: SearchArticlesUseCase
) : ViewModel() {
    
    private val _uiState = MutableStateFlow<ArticleListUiState>(ArticleListUiState.Loading)
    val uiState: StateFlow<ArticleListUiState> = _uiState.asStateFlow()
    
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    
    init {
        loadArticles()
    }
    
    /**
     * Loads articles from the repository.
     * Can optionally filter by feed ID.
     * 
     * @param feedId Optional feed ID to filter articles. If null, loads all articles.
     */
    fun loadArticles(feedId: String? = null) {
        viewModelScope.launch {
            _uiState.value = ArticleListUiState.Loading
            val result = if (feedId != null) {
                articleRepository.getArticlesByFeed(feedId)
            } else {
                articleRepository.getAllArticles(limit = 100, offset = 0)
            }
            
            result.onSuccess { articles ->
                _uiState.value = ArticleListUiState.Success(articles)
            }.onFailure { error ->
                val message = ErrorMessageMapper.toUserMessage(error)
                val isRetryable = ErrorMessageMapper.isRetryable(error)
                _uiState.value = ArticleListUiState.Error(message, error, isRetryable)
            }
        }
    }
    
    /**
     * Searches for articles matching the query.
     * Updates the search query state and performs the search.
     * 
     * @param query The search keyword (empty/blank returns all articles)
     */
    fun search(query: String) {
        _searchQuery.value = query
        viewModelScope.launch {
            searchArticlesUseCase(query)
                .onSuccess { articles ->
                    _uiState.value = ArticleListUiState.Success(articles)
                }
                .onFailure { error ->
                    val message = ErrorMessageMapper.toUserMessage(error)
                    val isRetryable = ErrorMessageMapper.isRetryable(error)
                    _uiState.value = ArticleListUiState.Error(message, error, isRetryable)
                }
        }
    }
    
    /**
     * Marks an article as read.
     * Does not reload the article list - the UI should update optimistically.
     * 
     * @param articleId The ID of the article to mark as read
     */
    fun markAsRead(articleId: String) {
        viewModelScope.launch {
            articleRepository.markAsRead(articleId)
            // Silently fail - marking as read is not critical
        }
    }
    
    /**
     * Toggles the favorite status of an article.
     * Reloads the article list after successful toggle to reflect the change.
     * 
     * @param articleId The ID of the article to toggle favorite status
     */
    fun toggleFavorite(articleId: String) {
        viewModelScope.launch {
            articleRepository.toggleFavorite(articleId)
                .onSuccess {
                    // Reload to reflect the change
                    loadArticles()
                }
                .onFailure { error ->
                    val message = ErrorMessageMapper.toUserMessage(error)
                    val isRetryable = ErrorMessageMapper.isRetryable(error)
                    _uiState.value = ArticleListUiState.Error(message, error, isRetryable)
                }
        }
    }
    
    /**
     * Clears the error state
     */
    fun clearError() {
        if (_uiState.value is ArticleListUiState.Error) {
            val currentState = _uiState.value as ArticleListUiState.Error
            if (currentState.previousArticles != null) {
                _uiState.value = ArticleListUiState.Success(currentState.previousArticles)
            }
        }
    }
}

/**
 * Sealed class representing the UI state of the article list screen.
 */
sealed class ArticleListUiState {
    /**
     * Loading state - data is being fetched
     */
    data object Loading : ArticleListUiState()
    
    /**
     * Success state - articles loaded successfully
     * 
     * @param articles The list of articles to display
     */
    data class Success(val articles: List<Article>) : ArticleListUiState()
    
    /**
     * Error state - an error occurred
     * 
     * @param message The user-friendly error message to display
     * @param error The original error object
     * @param isRetryable Whether the error can be retried
     * @param previousArticles The previous article list (if available)
     */
    data class Error(
        val message: String,
        val error: Throwable,
        val isRetryable: Boolean,
        val previousArticles: List<Article>? = null
    ) : ArticleListUiState()
}
