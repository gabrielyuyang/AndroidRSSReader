package com.example.rssreader.app.viewmodel

import app.cash.turbine.test
import com.example.rssreader.domain.error.ArticleNotFoundError
import com.example.rssreader.domain.error.FeedNotFoundError
import com.example.rssreader.domain.error.NetworkError
import com.example.rssreader.domain.error.StorageError
import com.example.rssreader.domain.model.Article
import com.example.rssreader.domain.model.Feed
import com.example.rssreader.domain.repository.ArticleRepository
import com.example.rssreader.domain.repository.CacheRepository
import com.example.rssreader.domain.repository.FeedRepository
import com.example.rssreader.domain.usecase.RefreshFeedUseCase
import com.example.rssreader.domain.usecase.SearchArticlesUseCase
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.util.UUID

/**
 * Feature: android-rss-reader
 * ViewModel单元测试
 * 
 * 本测试类验证以下场景：
 * - 使用Fake仓储实现
 * - 使用Turbine测试StateFlow
 * - 测试UI状态转换
 * - 测试错误处理
 * 
 * 需求: 10.1, 10.2, 10.3
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelUnitTest {
    
    private val testDispatcher = StandardTestDispatcher()
    
    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }
    
    @After
    fun teardown() {
        Dispatchers.resetMain()
    }
    
    // ========== FeedListViewModel Tests ==========
    
    /**
     * 测试：FeedListViewModel初始化时加载订阅源
     * 
     * 验证需求 10.1：ViewModel应该在初始化时自动加载数据
     */
    @Test
    fun `FeedListViewModel loads feeds on initialization`() = runTest {
        val feeds = listOf(
            createTestFeed("1", "Feed 1"),
            createTestFeed("2", "Feed 2")
        )
        val fakeFeedRepository = FakeFeedRepository(feeds = feeds.toMutableList())
        val fakeCacheRepository = FakeCacheRepository()
        val refreshUseCase = RefreshFeedUseCase(fakeFeedRepository, fakeCacheRepository)
        
        val viewModel = FeedListViewModel(fakeFeedRepository, refreshUseCase)
        
        viewModel.uiState.test {
            // 初始状态应该是Loading
            awaitItem().shouldBeInstanceOf<FeedListUiState.Loading>()
            
            // 然后应该转换为Success状态
            testDispatcher.scheduler.advanceUntilIdle()
            val successState = awaitItem()
            successState.shouldBeInstanceOf<FeedListUiState.Success>()
            (successState as FeedListUiState.Success).feeds shouldBe feeds
        }
    }
    
    /**
     * 测试：FeedListViewModel加载失败时显示错误状态
     * 
     * 验证需求 10.1：错误处理应该正确显示错误消息
     */
    @Test
    fun `FeedListViewModel shows error state when loading fails`() = runTest {
        val error = NetworkError("Network connection failed")
        val fakeFeedRepository = FakeFeedRepository(shouldFailGetAll = true, error = error)
        val fakeCacheRepository = FakeCacheRepository()
        val refreshUseCase = RefreshFeedUseCase(fakeFeedRepository, fakeCacheRepository)
        
        val viewModel = FeedListViewModel(fakeFeedRepository, refreshUseCase)
        
        viewModel.uiState.test {
            // 初始状态应该是Loading
            awaitItem().shouldBeInstanceOf<FeedListUiState.Loading>()
            
            // 然后应该转换为Error状态
            testDispatcher.scheduler.advanceUntilIdle()
            val errorState = awaitItem()
            errorState.shouldBeInstanceOf<FeedListUiState.Error>()
            (errorState as FeedListUiState.Error).error shouldBe error
        }
    }
    
    /**
     * 测试：FeedListViewModel刷新订阅源成功
     * 
     * 验证需求 10.1：刷新操作应该更新订阅源列表
     */
    @Test
    fun `FeedListViewModel refreshFeed updates feed list on success`() = runTest {
        val initialFeeds = listOf(createTestFeed("1", "Feed 1"))
        val updatedFeeds = listOf(
            createTestFeed("1", "Feed 1"),
            createTestFeed("2", "Feed 2")
        )
        val fakeFeedRepository = FakeFeedRepository(feeds = initialFeeds.toMutableList())
        val fakeCacheRepository = FakeCacheRepository()
        val refreshUseCase = RefreshFeedUseCase(fakeFeedRepository, fakeCacheRepository)
        
        val viewModel = FeedListViewModel(fakeFeedRepository, refreshUseCase)
        
        viewModel.uiState.test {
            // 跳过初始加载
            awaitItem() // Loading
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem() // Success with initial feeds
            
            // 更新仓储数据并刷新
            fakeFeedRepository.feeds = updatedFeeds.toMutableList()
            viewModel.refreshFeed("1")
            testDispatcher.scheduler.advanceUntilIdle()
            
            // 应该重新加载并显示更新后的订阅源
            awaitItem() // Loading
            val successState = awaitItem()
            successState.shouldBeInstanceOf<FeedListUiState.Success>()
            (successState as FeedListUiState.Success).feeds shouldBe updatedFeeds
        }
    }
    
    /**
     * 测试：FeedListViewModel刷新订阅源失败时显示错误
     * 
     * 验证需求 10.1：刷新失败应该显示错误消息
     */
    @Test
    fun `FeedListViewModel shows error when refreshFeed fails`() = runTest {
        val feeds = listOf(createTestFeed("1", "Feed 1"))
        val fakeFeedRepository = FakeFeedRepository(feeds = feeds.toMutableList())
        val fakeCacheRepository = FakeCacheRepository()
        
        // 创建一个会失败的仓储用于刷新
        val error = NetworkError("Failed to refresh feed")
        val failingFeedRepository = object : FeedRepository by fakeFeedRepository {
            override suspend fun refreshFeed(feedId: String): Result<List<Article>> {
                return Result.failure(error)
            }
        }
        val refreshUseCase = RefreshFeedUseCase(failingFeedRepository, fakeCacheRepository)
        
        val viewModel = FeedListViewModel(fakeFeedRepository, refreshUseCase)
        
        viewModel.uiState.test {
            // 跳过初始加载
            awaitItem() // Loading
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem() // Success
            
            // 刷新失败
            viewModel.refreshFeed("1")
            testDispatcher.scheduler.advanceUntilIdle()
            
            val errorState = awaitItem()
            errorState.shouldBeInstanceOf<FeedListUiState.Error>()
            (errorState as FeedListUiState.Error).error shouldBe error
        }
    }
    
    /**
     * 测试：FeedListViewModel删除订阅源成功
     * 
     * 验证需求 10.1：删除操作应该更新订阅源列表
     */
    @Test
    fun `FeedListViewModel deleteFeed removes feed from list`() = runTest {
        val initialFeeds = listOf(
            createTestFeed("1", "Feed 1"),
            createTestFeed("2", "Feed 2")
        )
        val fakeFeedRepository = FakeFeedRepository(feeds = initialFeeds.toMutableList())
        val fakeCacheRepository = FakeCacheRepository()
        val refreshUseCase = RefreshFeedUseCase(fakeFeedRepository, fakeCacheRepository)
        
        val viewModel = FeedListViewModel(fakeFeedRepository, refreshUseCase)
        
        viewModel.uiState.test {
            // 跳过初始加载
            awaitItem() // Loading
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem() // Success with 2 feeds
            
            // 删除一个订阅源
            viewModel.deleteFeed("1")
            testDispatcher.scheduler.advanceUntilIdle()
            
            // 应该重新加载并显示剩余的订阅源
            awaitItem() // Loading
            val successState = awaitItem()
            successState.shouldBeInstanceOf<FeedListUiState.Success>()
            val feeds = (successState as FeedListUiState.Success).feeds
            feeds.size shouldBe 1
            feeds[0].id shouldBe "2"
        }
    }
    
    /**
     * 测试：FeedListViewModel删除订阅源失败时显示错误
     * 
     * 验证需求 10.1：删除失败应该显示错误消息
     */
    @Test
    fun `FeedListViewModel shows error when deleteFeed fails`() = runTest {
        val feeds = listOf(createTestFeed("1", "Feed 1"))
        val error = FeedNotFoundError("1")
        val fakeFeedRepository = FakeFeedRepository(
            feeds = feeds.toMutableList(),
            shouldFailDelete = true,
            error = error
        )
        val fakeCacheRepository = FakeCacheRepository()
        val refreshUseCase = RefreshFeedUseCase(fakeFeedRepository, fakeCacheRepository)
        
        val viewModel = FeedListViewModel(fakeFeedRepository, refreshUseCase)
        
        viewModel.uiState.test {
            // 跳过初始加载
            awaitItem() // Loading
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem() // Success
            
            // 删除失败
            viewModel.deleteFeed("1")
            testDispatcher.scheduler.advanceUntilIdle()
            
            val errorState = awaitItem()
            errorState.shouldBeInstanceOf<FeedListUiState.Error>()
            (errorState as FeedListUiState.Error).error shouldBe error
        }
    }
    
    // ========== ArticleListViewModel Tests ==========
    
    /**
     * 测试：ArticleListViewModel初始化时加载文章
     * 
     * 验证需求 10.2：ViewModel应该在初始化时自动加载数据
     */
    @Test
    fun `ArticleListViewModel loads articles on initialization`() = runTest {
        val articles = listOf(
            createTestArticle("1", "Article 1"),
            createTestArticle("2", "Article 2")
        )
        val fakeArticleRepository = FakeArticleRepository(articles = articles.toMutableList())
        val searchUseCase = SearchArticlesUseCase(fakeArticleRepository)
        
        val viewModel = ArticleListViewModel(fakeArticleRepository, searchUseCase)
        
        viewModel.uiState.test {
            // 初始状态应该是Loading
            awaitItem().shouldBeInstanceOf<ArticleListUiState.Loading>()
            
            // 然后应该转换为Success状态
            testDispatcher.scheduler.advanceUntilIdle()
            val successState = awaitItem()
            successState.shouldBeInstanceOf<ArticleListUiState.Success>()
            (successState as ArticleListUiState.Success).articles shouldBe articles
        }
    }
    
    /**
     * 测试：ArticleListViewModel按订阅源过滤文章
     * 
     * 验证需求 10.2：应该支持按订阅源过滤文章
     */
    @Test
    fun `ArticleListViewModel loads articles filtered by feed`() = runTest {
        val articles = listOf(
            createTestArticle("1", "Article 1", feedId = "feed1"),
            createTestArticle("2", "Article 2", feedId = "feed2")
        )
        val fakeArticleRepository = FakeArticleRepository(articles = articles.toMutableList())
        val searchUseCase = SearchArticlesUseCase(fakeArticleRepository)
        
        val viewModel = ArticleListViewModel(fakeArticleRepository, searchUseCase)
        
        viewModel.uiState.test {
            // 跳过初始加载
            awaitItem() // Loading
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem() // Success with all articles
            
            // 按订阅源过滤
            viewModel.loadArticles(feedId = "feed1")
            testDispatcher.scheduler.advanceUntilIdle()
            
            awaitItem() // Loading
            val successState = awaitItem()
            successState.shouldBeInstanceOf<ArticleListUiState.Success>()
            val filteredArticles = (successState as ArticleListUiState.Success).articles
            filteredArticles.size shouldBe 1
            filteredArticles[0].feedId shouldBe "feed1"
        }
    }
    
    /**
     * 测试：ArticleListViewModel搜索文章
     * 
     * 验证需求 10.2：应该支持搜索功能
     */
    @Test
    fun `ArticleListViewModel search updates articles and query`() = runTest {
        val articles = listOf(
            createTestArticle("1", "Kotlin Tutorial"),
            createTestArticle("2", "Java Guide")
        )
        val fakeArticleRepository = FakeArticleRepository(articles = articles.toMutableList())
        val searchUseCase = SearchArticlesUseCase(fakeArticleRepository)
        
        val viewModel = ArticleListViewModel(fakeArticleRepository, searchUseCase)
        
        viewModel.uiState.test {
            // 跳过初始加载
            awaitItem() // Loading
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem() // Success with all articles
            
            // 执行搜索
            viewModel.search("Kotlin")
            testDispatcher.scheduler.advanceUntilIdle()
            
            val successState = awaitItem()
            successState.shouldBeInstanceOf<ArticleListUiState.Success>()
            val searchResults = (successState as ArticleListUiState.Success).articles
            searchResults.size shouldBe 1
            searchResults[0].title shouldBe "Kotlin Tutorial"
        }
        
        // 验证搜索查询已更新
        viewModel.searchQuery.value shouldBe "Kotlin"
    }
    
    /**
     * 测试：ArticleListViewModel空搜索返回所有文章
     * 
     * 验证需求 10.2：空搜索应该返回所有文章
     */
    @Test
    fun `ArticleListViewModel empty search returns all articles`() = runTest {
        val articles = listOf(
            createTestArticle("1", "Article 1"),
            createTestArticle("2", "Article 2")
        )
        val fakeArticleRepository = FakeArticleRepository(articles = articles.toMutableList())
        val searchUseCase = SearchArticlesUseCase(fakeArticleRepository)
        
        val viewModel = ArticleListViewModel(fakeArticleRepository, searchUseCase)
        
        // 跳过初始加载
        testDispatcher.scheduler.advanceUntilIdle()
        
        // 执行空搜索 - 应该返回所有文章
        viewModel.search("")
        testDispatcher.scheduler.advanceUntilIdle()
        
        // 验证搜索查询已更新
        viewModel.searchQuery.value shouldBe ""
        
        // 验证UI状态包含所有文章
        val currentState = viewModel.uiState.value
        currentState.shouldBeInstanceOf<ArticleListUiState.Success>()
        (currentState as ArticleListUiState.Success).articles shouldBe articles
    }
    
    /**
     * 测试：ArticleListViewModel标记文章为已读
     * 
     * 验证需求 10.2：应该支持标记文章为已读
     */
    @Test
    fun `ArticleListViewModel markAsRead updates article status`() = runTest {
        val articles = listOf(
            createTestArticle("1", "Article 1", isRead = false)
        )
        val fakeArticleRepository = FakeArticleRepository(articles = articles.toMutableList())
        val searchUseCase = SearchArticlesUseCase(fakeArticleRepository)
        
        val viewModel = ArticleListViewModel(fakeArticleRepository, searchUseCase)
        
        // 标记为已读
        viewModel.markAsRead("1")
        testDispatcher.scheduler.advanceUntilIdle()
        
        // 验证仓储中的文章已更新
        fakeArticleRepository.articles[0].isRead shouldBe true
    }
    
    /**
     * 测试：ArticleListViewModel切换收藏状态
     * 
     * 验证需求 10.2：应该支持切换收藏状态并重新加载
     */
    @Test
    fun `ArticleListViewModel toggleFavorite updates article and reloads`() = runTest {
        val articles = listOf(
            createTestArticle("1", "Article 1", isFavorite = false)
        )
        val fakeArticleRepository = FakeArticleRepository(articles = articles.toMutableList())
        val searchUseCase = SearchArticlesUseCase(fakeArticleRepository)
        
        val viewModel = ArticleListViewModel(fakeArticleRepository, searchUseCase)
        
        viewModel.uiState.test {
            // 跳过初始加载
            awaitItem() // Loading
            testDispatcher.scheduler.advanceUntilIdle()
            val initialState = awaitItem()
            (initialState as ArticleListUiState.Success).articles[0].isFavorite shouldBe false
            
            // 切换收藏状态
            viewModel.toggleFavorite("1")
            testDispatcher.scheduler.advanceUntilIdle()
            
            // 应该重新加载
            awaitItem() // Loading
            val updatedState = awaitItem()
            updatedState.shouldBeInstanceOf<ArticleListUiState.Success>()
            (updatedState as ArticleListUiState.Success).articles[0].isFavorite shouldBe true
        }
    }
    
    /**
     * 测试：ArticleListViewModel加载失败时显示错误
     * 
     * 验证需求 10.2：错误处理应该正确显示错误消息
     */
    @Test
    fun `ArticleListViewModel shows error when loading fails`() = runTest {
        val error = StorageError("Database error")
        val fakeArticleRepository = FakeArticleRepository(
            shouldFailGetAll = true,
            error = error
        )
        val searchUseCase = SearchArticlesUseCase(fakeArticleRepository)
        
        val viewModel = ArticleListViewModel(fakeArticleRepository, searchUseCase)
        
        viewModel.uiState.test {
            awaitItem() // Loading
            testDispatcher.scheduler.advanceUntilIdle()
            
            val errorState = awaitItem()
            errorState.shouldBeInstanceOf<ArticleListUiState.Error>()
            (errorState as ArticleListUiState.Error).error shouldBe error
        }
    }
    
    // ========== ArticleDetailViewModel Tests ==========
    
    /**
     * 测试：ArticleDetailViewModel加载文章并自动标记为已读
     * 
     * 验证需求 10.3：打开文章应该自动标记为已读
     */
    @Test
    fun `ArticleDetailViewModel loads article and marks as read`() = runTest {
        val article = createTestArticle("1", "Article 1", isRead = false)
        val fakeArticleRepository = FakeArticleRepository(articles = mutableListOf(article))
        
        val viewModel = ArticleDetailViewModel(fakeArticleRepository)
        
        viewModel.uiState.test {
            awaitItem() // Loading
            
            viewModel.loadArticle("1")
            testDispatcher.scheduler.advanceUntilIdle()
            
            awaitItem() // Loading again
            val successState = awaitItem()
            successState.shouldBeInstanceOf<ArticleDetailUiState.Success>()
            
            // 文章应该被标记为已读
            val loadedArticle = (successState as ArticleDetailUiState.Success).article
            loadedArticle.isRead shouldBe true
            
            // 仓储中的文章也应该被标记为已读
            fakeArticleRepository.articles[0].isRead shouldBe true
        }
    }
    
    /**
     * 测试：ArticleDetailViewModel加载已读文章不重复标记
     * 
     * 验证需求 10.3：已读文章不应该重复标记
     */
    @Test
    fun `ArticleDetailViewModel does not remark already read article`() = runTest {
        val article = createTestArticle("1", "Article 1", isRead = true)
        val fakeArticleRepository = FakeArticleRepository(articles = mutableListOf(article))
        
        val viewModel = ArticleDetailViewModel(fakeArticleRepository)
        
        viewModel.uiState.test {
            awaitItem() // Initial Loading
            
            viewModel.loadArticle("1")
            testDispatcher.scheduler.advanceUntilIdle()
            
            // Should transition to Success (no second Loading since we're already in Loading state)
            val successState = awaitItem()
            successState.shouldBeInstanceOf<ArticleDetailUiState.Success>()
            
            // 文章应该保持已读状态（不会有额外的状态更新）
            val loadedArticle = (successState as ArticleDetailUiState.Success).article
            loadedArticle.isRead shouldBe true
            
            // 验证仓储中的文章保持已读状态
            fakeArticleRepository.articles[0].isRead shouldBe true
        }
    }
    
    /**
     * 测试：ArticleDetailViewModel切换收藏状态
     * 
     * 验证需求 10.3：应该支持切换收藏状态
     */
    @Test
    fun `ArticleDetailViewModel toggleFavorite updates article status`() = runTest {
        val article = createTestArticle("1", "Article 1", isFavorite = false)
        val fakeArticleRepository = FakeArticleRepository(articles = mutableListOf(article))
        
        val viewModel = ArticleDetailViewModel(fakeArticleRepository)
        
        viewModel.uiState.test {
            awaitItem() // Loading
            
            // 加载文章
            viewModel.loadArticle("1")
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem() // Loading again
            val initialState = awaitItem()
            (initialState as ArticleDetailUiState.Success).article.isFavorite shouldBe false
            
            // 切换收藏状态
            viewModel.toggleFavorite()
            testDispatcher.scheduler.advanceUntilIdle()
            
            val updatedState = awaitItem()
            updatedState.shouldBeInstanceOf<ArticleDetailUiState.Success>()
            (updatedState as ArticleDetailUiState.Success).article.isFavorite shouldBe true
            
            // 仓储中的文章也应该被更新
            fakeArticleRepository.articles[0].isFavorite shouldBe true
        }
    }
    
    /**
     * 测试：ArticleDetailViewModel加载不存在的文章显示错误
     * 
     * 验证需求 10.3：加载失败应该显示错误消息
     */
    /**
     * 测试：ArticleDetailViewModel加载不存在的文章显示错误
     * 
     * 验证需求 10.3：加载失败应该显示错误消息
     */
    @Test
    fun `ArticleDetailViewModel shows error when article not found`() = runTest {
        val error = ArticleNotFoundError("999")
        val fakeArticleRepository = FakeArticleRepository(
            articles = mutableListOf(),
            shouldFailGet = true,
            error = error
        )
        
        val viewModel = ArticleDetailViewModel(fakeArticleRepository)
        
        viewModel.uiState.test {
            awaitItem() // Initial Loading
            
            viewModel.loadArticle("999")
            testDispatcher.scheduler.advanceUntilIdle()
            
            // Should transition to Error (no second Loading since we're already in Loading state)
            val errorState = awaitItem()
            errorState.shouldBeInstanceOf<ArticleDetailUiState.Error>()
            (errorState as ArticleDetailUiState.Error).error shouldBe error
        }
    }
    
    /**
     * 测试：ArticleDetailViewModel切换收藏失败时显示错误
     * 
     * 验证需求 10.3：切换收藏失败应该显示错误消息
     */
    @Test
    fun `ArticleDetailViewModel shows error when toggleFavorite fails`() = runTest {
        val article = createTestArticle("1", "Article 1")
        val error = StorageError("Failed to update favorite status")
        val fakeArticleRepository = FakeArticleRepository(
            articles = mutableListOf(article),
            shouldFailToggleFavorite = true,
            error = error
        )
        
        val viewModel = ArticleDetailViewModel(fakeArticleRepository)
        
        viewModel.uiState.test {
            awaitItem() // Loading
            
            // 加载文章
            viewModel.loadArticle("1")
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem() // Loading again
            awaitItem() // Success
            
            // 切换收藏失败
            viewModel.toggleFavorite()
            testDispatcher.scheduler.advanceUntilIdle()
            
            val errorState = awaitItem()
            errorState.shouldBeInstanceOf<ArticleDetailUiState.Error>()
            (errorState as ArticleDetailUiState.Error).error shouldBe error
        }
    }
    
    // ========== 辅助方法和Fake实现 ==========
    
    private fun createTestFeed(
        id: String,
        title: String,
        url: String = "https://example.com/feed/$id"
    ): Feed {
        return Feed(
            id = id,
            url = url,
            title = title,
            description = "Test description for $title",
            lastUpdated = System.currentTimeMillis(),
            iconUrl = null
        )
    }
    
    private fun createTestArticle(
        id: String,
        title: String,
        feedId: String = "feed1",
        isRead: Boolean = false,
        isFavorite: Boolean = false
    ): Article {
        return Article(
            id = id,
            feedId = feedId,
            title = title,
            link = "https://example.com/article/$id",
            description = "Test description for $title",
            content = "Test content for $title",
            author = "Test Author",
            publishedAt = System.currentTimeMillis(),
            isRead = isRead,
            isFavorite = isFavorite
        )
    }
}


// ========== Fake Repository Implementations ==========

/**
 * Fake FeedRepository for testing
 */
class FakeFeedRepository(
    var feeds: MutableList<Feed> = mutableListOf(),
    private var shouldFailGetAll: Boolean = false,
    private var shouldFailDelete: Boolean = false,
    private var error: Throwable = NetworkError("Test error")
) : FeedRepository {
    
    override suspend fun addFeed(url: String): Result<Feed> {
        val feed = Feed(
            id = UUID.randomUUID().toString(),
            url = url,
            title = "Test Feed",
            description = "Test Description",
            lastUpdated = System.currentTimeMillis(),
            iconUrl = null
        )
        feeds.add(feed)
        return Result.success(feed)
    }
    
    override suspend fun deleteFeed(feedId: String): Result<Unit> {
        if (shouldFailDelete) {
            return Result.failure(error)
        }
        feeds.removeIf { it.id == feedId }
        return Result.success(Unit)
    }
    
    override suspend fun updateFeed(feed: Feed): Result<Unit> {
        val index = feeds.indexOfFirst { it.id == feed.id }
        if (index != -1) {
            feeds[index] = feed
        }
        return Result.success(Unit)
    }
    
    override suspend fun getFeed(feedId: String): Result<Feed> {
        val feed = feeds.find { it.id == feedId }
        return if (feed != null) {
            Result.success(feed)
        } else {
            Result.failure(FeedNotFoundError(feedId))
        }
    }
    
    override suspend fun getAllFeeds(): Result<List<Feed>> {
        if (shouldFailGetAll) {
            return Result.failure(error)
        }
        return Result.success(feeds.toList())
    }
    
    override suspend fun refreshFeed(feedId: String): Result<List<Article>> {
        return Result.success(emptyList())
    }
}

/**
 * Fake ArticleRepository for testing
 */
class FakeArticleRepository(
    var articles: MutableList<Article> = mutableListOf(),
    private var shouldFailGet: Boolean = false,
    private var shouldFailGetAll: Boolean = false,
    private var shouldFailToggleFavorite: Boolean = false,
    private var error: Throwable = StorageError("Test error")
) : ArticleRepository {
    
    override suspend fun getArticle(articleId: String): Result<Article> {
        if (shouldFailGet) {
            return Result.failure(error)
        }
        val article = articles.find { it.id == articleId }
        return if (article != null) {
            Result.success(article)
        } else {
            Result.failure(ArticleNotFoundError(articleId))
        }
    }
    
    override suspend fun getArticlesByFeed(feedId: String): Result<List<Article>> {
        if (shouldFailGetAll) {
            return Result.failure(error)
        }
        return Result.success(articles.filter { it.feedId == feedId })
    }
    
    override suspend fun getAllArticles(limit: Int, offset: Int): Result<List<Article>> {
        if (shouldFailGetAll) {
            return Result.failure(error)
        }
        return Result.success(articles.toList())
    }
    
    override suspend fun markAsRead(articleId: String): Result<Unit> {
        val index = articles.indexOfFirst { it.id == articleId }
        if (index != -1) {
            articles[index] = articles[index].copy(isRead = true)
        }
        return Result.success(Unit)
    }
    
    override suspend fun toggleFavorite(articleId: String): Result<Unit> {
        if (shouldFailToggleFavorite) {
            return Result.failure(error)
        }
        val index = articles.indexOfFirst { it.id == articleId }
        if (index != -1) {
            articles[index] = articles[index].copy(isFavorite = !articles[index].isFavorite)
        }
        return Result.success(Unit)
    }
    
    override suspend fun getFavoriteArticles(): Result<List<Article>> {
        return Result.success(articles.filter { it.isFavorite })
    }
    
    override suspend fun searchArticles(query: String): Result<List<Article>> {
        if (shouldFailGetAll) {
            return Result.failure(error)
        }
        if (query.isBlank()) {
            return Result.success(articles.toList())
        }
        return Result.success(
            articles.filter { 
                it.title.contains(query, ignoreCase = true) ||
                it.description.contains(query, ignoreCase = true) ||
                (it.content?.contains(query, ignoreCase = true) ?: false)
            }
        )
    }
}

/**
 * Fake CacheRepository for testing
 */
class FakeCacheRepository : CacheRepository {
    override suspend fun cacheArticleContent(articleId: String, content: String): Result<Unit> {
        return Result.success(Unit)
    }
    
    override suspend fun getCachedContent(articleId: String): Result<String?> {
        return Result.success(null)
    }
    
    override suspend fun clearOldCache(maxSizeBytes: Long): Result<Unit> {
        return Result.success(Unit)
    }
    
    override suspend fun getCacheSize(): Result<Long> {
        return Result.success(0L)
    }
}
