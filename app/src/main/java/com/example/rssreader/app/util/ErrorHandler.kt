package com.example.rssreader.app.util

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext

/**
 * 错误处理工具
 * 
 * 提供统一的错误显示和处理机制
 * 支持Snackbar提示和重试功能
 * 
 * Requirements: 10.1, 10.2, 10.3, 10.4
 */
object ErrorHandler {
    
    /**
     * 显示错误消息的Snackbar
     * 
     * @param snackbarHostState Snackbar宿主状态
     * @param error 错误对象
     * @param language 语言代码（"zh"或"en"）
     * @param onRetry 重试回调（可选）
     */
    suspend fun showErrorSnackbar(
        snackbarHostState: SnackbarHostState,
        error: Throwable,
        language: String = "zh",
        onRetry: (() -> Unit)? = null
    ) {
        val message = ErrorMessageMapper.toUserMessage(error, language)
        val isRetryable = ErrorMessageMapper.isRetryable(error)
        
        val actionLabel = if (isRetryable && onRetry != null) {
            when (language) {
                "en" -> "Retry"
                else -> "重试"
            }
        } else {
            null
        }
        
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = actionLabel,
            duration = if (isRetryable) SnackbarDuration.Long else SnackbarDuration.Short
        )
        
        if (result == SnackbarResult.ActionPerformed && onRetry != null) {
            onRetry()
        }
    }
}

/**
 * Composable函数：显示错误Snackbar
 * 
 * 当错误状态改变时自动显示Snackbar
 * 
 * @param error 错误对象（null表示无错误）
 * @param snackbarHostState Snackbar宿主状态
 * @param language 语言代码
 * @param onRetry 重试回调
 * @param onErrorShown 错误显示后的回调（用于清除错误状态）
 */
@Composable
fun ShowErrorSnackbar(
    error: Throwable?,
    snackbarHostState: SnackbarHostState,
    language: String = "zh",
    onRetry: (() -> Unit)? = null,
    onErrorShown: () -> Unit = {}
) {
    LaunchedEffect(error) {
        error?.let {
            ErrorHandler.showErrorSnackbar(
                snackbarHostState = snackbarHostState,
                error = it,
                language = language,
                onRetry = onRetry
            )
            onErrorShown()
        }
    }
}
