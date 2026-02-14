package com.example.rssreader.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rssreader.app.util.ErrorMessageMapper
import com.example.rssreader.domain.model.Article
import com.example.rssreader.domain.repository.ArticleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for managing the article detail screen.
 * 
 * Handles loading a specific article, automatically marking it as read,
 * and toggling its favorite status. Uses StateFlow to manage UI state.
 * 
 * Requirements: 4.1, 4.2, 4.3, 6.1
 */
@HiltViewModel
class ArticleDetailViewModel @Inject constructor(
    private val articleRepository: ArticleRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow<ArticleDetailUiState>(ArticleDetailUiState.Loading)
    val uiState: StateFlow<ArticleDetailUiState> = _uiState.asStateFlow()
    
    /**
     * Loads an article by ID and automatically marks it as read.
     * 
     * @param articleId The ID of the article to load
     */
    fun loadArticle(articleId: String) {
        viewModelScope.launch {
            _uiState.value = ArticleDetailUiState.Loading
            articleRepository.getArticle(articleId)
                .onSuccess { article ->
                    _uiState.value = ArticleDetailUiState.Success(article)
                    
                    // Automatically mark as read when article is opened
                    if (!article.isRead) {
                        articleRepository.markAsRead(articleId)
                        // Update the UI state with the read status
                        _uiState.value = ArticleDetailUiState.Success(article.copy(isRead = true))
                    }
                }
                .onFailure { error ->
                    val message = ErrorMessageMapper.toUserMessage(error)
                    val isRetryable = ErrorMessageMapper.isRetryable(error)
                    _uiState.value = ArticleDetailUiState.Error(message, error, isRetryable)
                }
        }
    }
    
    /**
     * Toggles the favorite status of the currently displayed article.
     * Updates the UI state to reflect the change.
     */
    fun toggleFavorite() {
        viewModelScope.launch {
            val currentState = _uiState.value
            if (currentState is ArticleDetailUiState.Success) {
                val article = currentState.article
                articleRepository.toggleFavorite(article.id)
                    .onSuccess {
                        // Update UI state with toggled favorite status
                        _uiState.value = ArticleDetailUiState.Success(
                            article.copy(isFavorite = !article.isFavorite)
                        )
                    }
                    .onFailure { error ->
                        val message = ErrorMessageMapper.toUserMessage(error)
                        val isRetryable = ErrorMessageMapper.isRetryable(error)
                        _uiState.value = ArticleDetailUiState.Error(message, error, isRetryable)
                    }
            }
        }
    }
    
    /**
     * Clears the error state
     */
    fun clearError() {
        // For detail screen, we can't restore previous state easily
        // User should navigate back or retry
    }
}

/**
 * Sealed class representing the UI state of the article detail screen.
 */
sealed class ArticleDetailUiState {
    /**
     * Loading state - article is being fetched
     */
    data object Loading : ArticleDetailUiState()
    
    /**
     * Success state - article loaded successfully
     * 
     * @param article The article to display
     */
    data class Success(val article: Article) : ArticleDetailUiState()
    
    /**
     * Error state - an error occurred
     * 
     * @param message The user-friendly error message to display
     * @param error The original error object
     * @param isRetryable Whether the error can be retried
     */
    data class Error(
        val message: String,
        val error: Throwable,
        val isRetryable: Boolean
    ) : ArticleDetailUiState()
}
