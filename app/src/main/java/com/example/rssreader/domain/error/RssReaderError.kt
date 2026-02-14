package com.example.rssreader.domain.error

/**
 * RSS阅读器错误基类
 * 
 * 所有领域层错误的基类，提供统一的错误处理接口
 * 
 * @property message 错误消息
 * @property cause 原始异常（可选）
 */
sealed class RssReaderError(
    override val message: String,
    override val cause: Throwable? = null
) : Exception(message, cause)

/**
 * 网络错误
 * 
 * 表示网络请求相关的错误
 */
class NetworkError(
    message: String,
    cause: Throwable? = null
) : RssReaderError(message, cause)

/**
 * 解析错误
 * 
 * 表示RSS XML解析相关的错误
 */
class ParseError(
    message: String,
    cause: Throwable? = null
) : RssReaderError(message, cause)

/**
 * 存储错误
 * 
 * 表示数据库或文件存储相关的错误
 */
class StorageError(
    message: String,
    cause: Throwable? = null
) : RssReaderError(message, cause)

/**
 * 重复订阅源错误
 * 
 * 当尝试添加已存在的订阅源URL时抛出
 * 
 * @property url 重复的订阅源URL
 */
class DuplicateFeedError(
    val url: String
) : RssReaderError("Feed with URL already exists: $url")

/**
 * 无效URL错误
 * 
 * 当订阅源URL格式无效时抛出
 * 
 * @property url 无效的URL
 */
class InvalidUrlError(
    val url: String
) : RssReaderError("Invalid feed URL: $url")

/**
 * 订阅源未找到错误
 * 
 * 当请求的订阅源不存在时抛出
 * 
 * @property feedId 未找到的订阅源ID
 */
class FeedNotFoundError(
    val feedId: String
) : RssReaderError("Feed not found: $feedId")

/**
 * 文章未找到错误
 * 
 * 当请求的文章不存在时抛出
 * 
 * @property articleId 未找到的文章ID
 */
class ArticleNotFoundError(
    val articleId: String
) : RssReaderError("Article not found: $articleId")
