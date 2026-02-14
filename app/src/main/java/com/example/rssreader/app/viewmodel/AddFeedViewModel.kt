package com.example.rssreader.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rssreader.app.util.ErrorMessageMapper
import com.example.rssreader.domain.model.Feed
import com.example.rssreader.domain.usecase.AddFeedUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for managing the add feed dialog.
 * 
 * Handles URL validation, feed addition, and UI state management.
 * 
 * Requirements: 1.1, 1.4, 10.1, 10.4
 */
@HiltViewModel
class AddFeedViewModel @Inject constructor(
    private val addFeedUseCase: AddFeedUseCase
) : ViewModel() {
    
    private val _uiState = MutableStateFlow<AddFeedUiState>(AddFeedUiState.Idle)
    val uiState: StateFlow<AddFeedUiState> = _uiState.asStateFlow()
    
    /**
     * Adds a new feed subscription.
     * Validates URL format and checks for duplicates.
     * 
     * @param url The RSS feed URL to add
     */
    fun addFeed(url: String) {
        viewModelScope.launch {
            _uiState.value = AddFeedUiState.Loading
            
            addFeedUseCase(url)
                .onSuccess { feed ->
                    _uiState.value = AddFeedUiState.Success(feed)
                }
                .onFailure { error ->
                    val message = ErrorMessageMapper.toUserMessage(error)
                    val isRetryable = ErrorMessageMapper.isRetryable(error)
                    _uiState.value = AddFeedUiState.Error(message, error, isRetryable)
                }
        }
    }
    
    /**
     * Resets the UI state to idle.
     */
    fun resetState() {
        _uiState.value = AddFeedUiState.Idle
    }
    
    /**
     * Clears the error state
     */
    fun clearError() {
        _uiState.value = AddFeedUiState.Idle
    }
}

/**
 * Sealed class representing the UI state of the add feed dialog.
 */
sealed class AddFeedUiState {
    /**
     * Idle state - no operation in progress
     */
    data object Idle : AddFeedUiState()
    
    /**
     * Loading state - feed is being added
     */
    data object Loading : AddFeedUiState()
    
    /**
     * Success state - feed added successfully
     * 
     * @param feed The added feed
     */
    data class Success(val feed: Feed) : AddFeedUiState()
    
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
    ) : AddFeedUiState()
}
