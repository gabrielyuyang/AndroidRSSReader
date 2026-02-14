package com.example.rssreader.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rssreader.app.util.ErrorMessageMapper
import com.example.rssreader.domain.model.Feed
import com.example.rssreader.domain.repository.FeedRepository
import com.example.rssreader.domain.usecase.RefreshFeedUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for managing the feed list screen.
 * 
 * Handles loading, refreshing, and deleting RSS feeds.
 * Uses StateFlow to manage UI state reactively.
 * 
 * Requirements: 1.1, 1.2, 2.1
 */
@HiltViewModel
class FeedListViewModel @Inject constructor(
    private val feedRepository: FeedRepository,
    private val refreshFeedUseCase: RefreshFeedUseCase
) : ViewModel() {
    
    private val _uiState = MutableStateFlow<FeedListUiState>(FeedListUiState.Loading)
    val uiState: StateFlow<FeedListUiState> = _uiState.asStateFlow()
    
    init {
        loadFeeds()
    }
    
    /**
     * Loads all feeds from the repository.
     * Updates UI state to Loading, then Success or Error based on result.
     */
    fun loadFeeds() {
        viewModelScope.launch {
            _uiState.value = FeedListUiState.Loading
            feedRepository.getAllFeeds()
                .onSuccess { feeds ->
                    _uiState.value = FeedListUiState.Success(feeds)
                }
                .onFailure { error ->
                    val message = ErrorMessageMapper.toUserMessage(error)
                    val isRetryable = ErrorMessageMapper.isRetryable(error)
                    _uiState.value = FeedListUiState.Error(message, error, isRetryable)
                }
        }
    }
    
    /**
     * Refreshes a specific feed to fetch latest articles.
     * Reloads the feed list after successful refresh.
     * 
     * @param feedId The ID of the feed to refresh
     */
    fun refreshFeed(feedId: String) {
        viewModelScope.launch {
            refreshFeedUseCase(feedId)
                .onSuccess {
                    loadFeeds()
                }
                .onFailure { error ->
                    val message = ErrorMessageMapper.toUserMessage(error)
                    val isRetryable = ErrorMessageMapper.isRetryable(error)
                    _uiState.value = FeedListUiState.Error(message, error, isRetryable)
                }
        }
    }
    
    /**
     * Deletes a feed and all its associated articles.
     * Reloads the feed list after successful deletion.
     * 
     * @param feedId The ID of the feed to delete
     */
    fun deleteFeed(feedId: String) {
        viewModelScope.launch {
            feedRepository.deleteFeed(feedId)
                .onSuccess {
                    loadFeeds()
                }
                .onFailure { error ->
                    val message = ErrorMessageMapper.toUserMessage(error)
                    val isRetryable = ErrorMessageMapper.isRetryable(error)
                    _uiState.value = FeedListUiState.Error(message, error, isRetryable)
                }
        }
    }
    
    /**
     * Clears the error state
     */
    fun clearError() {
        if (_uiState.value is FeedListUiState.Error) {
            val currentState = _uiState.value as FeedListUiState.Error
            if (currentState.previousFeeds != null) {
                _uiState.value = FeedListUiState.Success(currentState.previousFeeds)
            }
        }
    }
}

/**
 * Sealed class representing the UI state of the feed list screen.
 */
sealed class FeedListUiState {
    /**
     * Loading state - data is being fetched
     */
    data object Loading : FeedListUiState()
    
    /**
     * Success state - feeds loaded successfully
     * 
     * @param feeds The list of feeds to display
     */
    data class Success(val feeds: List<Feed>) : FeedListUiState()
    
    /**
     * Error state - an error occurred
     * 
     * @param message The user-friendly error message to display
     * @param error The original error object
     * @param isRetryable Whether the error can be retried
     * @param previousFeeds The previous feed list (if available)
     */
    data class Error(
        val message: String,
        val error: Throwable,
        val isRetryable: Boolean,
        val previousFeeds: List<Feed>? = null
    ) : FeedListUiState()
}
