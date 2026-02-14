package com.example.rssreader.app.util

import com.example.rssreader.domain.error.*

/**
 * 错误消息映射器
 * 
 * 将RssReaderError转换为用户友好的消息
 * 支持多语言（中文和英文）
 * 
 * Requirements: 10.1, 10.2, 10.3, 10.4
 */
object ErrorMessageMapper {
    
    /**
     * 将错误转换为用户友好的消息
     * 
     * @param error 领域层错误
     * @param language 语言代码（"zh"表示中文，"en"表示英文，默认为中文）
     * @return 用户友好的错误消息
     */
    fun toUserMessage(error: Throwable, language: String = "zh"): String {
        return when (error) {
            is NetworkError -> getNetworkErrorMessage(language)
            is ParseError -> getParseErrorMessage(language)
            is StorageError -> getStorageErrorMessage(language)
            is DuplicateFeedError -> getDuplicateFeedErrorMessage(error, language)
            is InvalidUrlError -> getInvalidUrlErrorMessage(error, language)
            is FeedNotFoundError -> getFeedNotFoundErrorMessage(language)
            is ArticleNotFoundError -> getArticleNotFoundErrorMessage(language)
            is RssReaderError -> getGenericErrorMessage(error, language)
            else -> getUnknownErrorMessage(language)
        }
    }
    
    /**
     * 获取网络错误消息
     */
    private fun getNetworkErrorMessage(language: String): String {
        return when (language) {
            "en" -> "Network error. Please check your internet connection and try again."
            else -> "网络错误，请检查网络连接后重试"
        }
    }
    
    /**
     * 获取解析错误消息
     */
    private fun getParseErrorMessage(language: String): String {
        return when (language) {
            "en" -> "Failed to parse RSS feed. The feed format may be invalid."
            else -> "RSS订阅源解析失败，订阅源格式可能无效"
        }
    }
    
    /**
     * 获取存储错误消息
     */
    private fun getStorageErrorMessage(language: String): String {
        return when (language) {
            "en" -> "Storage error. Please check available storage space."
            else -> "存储错误，请检查存储空间是否充足"
        }
    }
    
    /**
     * 获取重复订阅源错误消息
     */
    private fun getDuplicateFeedErrorMessage(error: DuplicateFeedError, language: String): String {
        return when (language) {
            "en" -> "This feed is already subscribed: ${error.url}"
            else -> "该订阅源已存在：${error.url}"
        }
    }
    
    /**
     * 获取无效URL错误消息
     */
    private fun getInvalidUrlErrorMessage(error: InvalidUrlError, language: String): String {
        return when (language) {
            "en" -> "Invalid URL format. Please enter a valid RSS feed URL."
            else -> "URL格式无效，请输入有效的RSS订阅源地址"
        }
    }
    
    /**
     * 获取订阅源未找到错误消息
     */
    private fun getFeedNotFoundErrorMessage(language: String): String {
        return when (language) {
            "en" -> "Feed not found."
            else -> "订阅源不存在"
        }
    }
    
    /**
     * 获取文章未找到错误消息
     */
    private fun getArticleNotFoundErrorMessage(language: String): String {
        return when (language) {
            "en" -> "Article not found."
            else -> "文章不存在"
        }
    }
    
    /**
     * 获取通用错误消息
     */
    private fun getGenericErrorMessage(error: RssReaderError, language: String): String {
        return when (language) {
            "en" -> "An error occurred: ${error.message}"
            else -> "发生错误：${error.message}"
        }
    }
    
    /**
     * 获取未知错误消息
     */
    private fun getUnknownErrorMessage(language: String): String {
        return when (language) {
            "en" -> "An unexpected error occurred. Please try again."
            else -> "发生未知错误，请重试"
        }
    }
    
    /**
     * 检查错误是否可以重试
     * 
     * @param error 错误对象
     * @return 如果错误可以重试返回true，否则返回false
     */
    fun isRetryable(error: Throwable): Boolean {
        return when (error) {
            is NetworkError -> true
            is ParseError -> false
            is StorageError -> false
            is DuplicateFeedError -> false
            is InvalidUrlError -> false
            is FeedNotFoundError -> false
            is ArticleNotFoundError -> false
            else -> false
        }
    }
}
