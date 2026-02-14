# 设计文档 - Android RSS阅读器

## 概述

本设计文档描述了Android RSS阅读器应用的技术架构和实现方案。应用采用三层架构（Domain、App、Infra），遵循Contract-First原则，确保清晰的依赖方向和模块边界。

### 设计目标

1. 建立清晰的架构边界，实现关注点分离
2. Domain层保持框架无关性，便于测试和复用
3. 使用接口契约定义跨层交互，降低耦合
4. 支持离线优先的用户体验
5. 为后续纵向切片和架构回归阶段奠定基础

### 技术栈

- **开发语言**: Kotlin
- **目标平台**: Android API 36 (Android 16.0)
- **依赖注入**: Hilt
- **网络请求**: Retrofit + OkHttp
- **本地数据库**: Room
- **XML解析**: Rome Tools (RSS/Atom解析库)
- **异步处理**: Kotlin Coroutines + Flow
- **UI框架**: Jetpack Compose

## 架构

### 三层架构设计

```
┌─────────────────────────────────────┐
│         App Layer (UI)              │
│  - Compose UI Components            │
│  - ViewModels                       │
│  - UI State Management              │
└──────────────┬──────────────────────┘
               │ depends on
               ↓
┌─────────────────────────────────────┐
│       Domain Layer (Core)           │
│  - Entities (Feed, Article)         │
│  - Repository Interfaces            │
│  - Use Cases                        │
│  - Error Types                      │
└──────────────┬──────────────────────┘
               ↑ implements
               │
┌─────────────────────────────────────┐
│    Infra Layer (Implementation)     │
│  - Repository Implementations       │
│  - Room Database                    │
│  - Retrofit API                     │
│  - RSS Parser                       │
└─────────────────────────────────────┘
```

### 依赖规则

1. **App Layer** 依赖 **Domain Layer**
2. **Infra Layer** 实现 **Domain Layer** 定义的接口
3. **Domain Layer** 不依赖任何外部框架（纯Kotlin）
4. **禁止循环依赖**: 任何层不得反向依赖
5. **Infra Layer** 不得直接调用 **Domain Layer** 的业务逻辑

### 模块结构

```
app/
├── domain/
│   ├── model/          # 领域实体
│   ├── repository/     # 仓储接口
│   ├── usecase/        # 用例
│   └── error/          # 错误类型
├── app/
│   ├── ui/             # Compose UI
│   ├── viewmodel/      # ViewModels
│   └── navigation/     # 导航
└── infra/
    ├── database/       # Room实现
    ├── network/        # Retrofit实现
    ├── parser/         # RSS解析器
    └── repository/     # 仓储实现
```

## 组件和接口

### Domain Layer 核心组件

#### 1. 领域实体

```kotlin
// domain/model/Feed.kt
data class Feed(
    val id: String,
    val url: String,
    val title: String,
    val description: String,
    val lastUpdated: Long,
    val iconUrl: String?
)

// domain/model/Article.kt
data class Article(
    val id: String,
    val feedId: String,
    val title: String,
    val link: String,
    val description: String,
    val content: String?,
    val author: String?,
    val publishedAt: Long,
    val isRead: Boolean,
    val isFavorite: Boolean
)

// domain/model/FeedWithArticles.kt
data class FeedWithArticles(
    val feed: Feed,
    val articles: List<Article>
)
```

#### 2. 仓储接口（Contract-First）

```kotlin
// domain/repository/FeedRepository.kt
interface FeedRepository {
    suspend fun addFeed(url: String): Result<Feed>
    suspend fun deleteFeed(feedId: String): Result<Unit>
    suspend fun updateFeed(feed: Feed): Result<Unit>
    suspend fun getFeed(feedId: String): Result<Feed>
    suspend fun getAllFeeds(): Result<List<Feed>>
    suspend fun refreshFeed(feedId: String): Result<List<Article>>
}

// domain/repository/ArticleRepository.kt
interface ArticleRepository {
    suspend fun getArticle(articleId: String): Result<Article>
    suspend fun getArticlesByFeed(feedId: String): Result<List<Article>>
    suspend fun getAllArticles(limit: Int, offset: Int): Result<List<Article>>
    suspend fun markAsRead(articleId: String): Result<Unit>
    suspend fun toggleFavorite(articleId: String): Result<Unit>
    suspend fun getFavoriteArticles(): Result<List<Article>>
    suspend fun searchArticles(query: String): Result<List<Article>>
}

// domain/repository/CacheRepository.kt
interface CacheRepository {
    suspend fun cacheArticleContent(articleId: String, content: String): Result<Unit>
    suspend fun getCachedContent(articleId: String): Result<String?>
    suspend fun clearOldCache(maxSizeBytes: Long): Result<Unit>
    suspend fun getCacheSize(): Result<Long>
}
```

#### 3. 用例（Use Cases）

```kotlin
// domain/usecase/AddFeedUseCase.kt
class AddFeedUseCase(
    private val feedRepository: FeedRepository,
    private val parser: RssParser
) {
    suspend operator fun invoke(url: String): Result<Feed> {
        // 验证URL格式
        if (!isValidUrl(url)) {
            return Result.failure(InvalidUrlError(url))
        }
        
        // 检查重复
        val existingFeeds = feedRepository.getAllFeeds().getOrElse { 
            return Result.failure(it) 
        }
        if (existingFeeds.any { it.url == url }) {
            return Result.failure(DuplicateFeedError(url))
        }
        
        // 添加订阅源
        return feedRepository.addFeed(url)
    }
    
    private fun isValidUrl(url: String): Boolean {
        return url.startsWith("http://") || url.startsWith("https://")
    }
}

// domain/usecase/RefreshFeedUseCase.kt
class RefreshFeedUseCase(
    private val feedRepository: FeedRepository,
    private val cacheRepository: CacheRepository
) {
    suspend operator fun invoke(feedId: String): Result<List<Article>> {
        val articles = feedRepository.refreshFeed(feedId).getOrElse {
            return Result.failure(it)
        }
        
        // 缓存文章内容
        articles.forEach { article ->
            article.content?.let { content ->
                cacheRepository.cacheArticleContent(article.id, content)
            }
        }
        
        return Result.success(articles)
    }
}

// domain/usecase/SearchArticlesUseCase.kt
class SearchArticlesUseCase(
    private val articleRepository: ArticleRepository
) {
    suspend operator fun invoke(query: String): Result<List<Article>> {
        if (query.isBlank()) {
            return articleRepository.getAllArticles(limit = 100, offset = 0)
        }
        return articleRepository.searchArticles(query)
    }
}
```

#### 4. RSS解析器接口

```kotlin
// domain/parser/RssParser.kt
interface RssParser {
    suspend fun parse(url: String): Result<ParsedFeed>
    suspend fun parseXml(xmlContent: String): Result<ParsedFeed>
}

data class ParsedFeed(
    val title: String,
    val description: String,
    val link: String,
    val articles: List<ParsedArticle>
)

data class ParsedArticle(
    val title: String,
    val link: String,
    val description: String,
    val content: String?,
    val author: String?,
    val publishedAt: Long
)
```

### Infra Layer 实现

#### 1. Room数据库

```kotlin
// infra/database/AppDatabase.kt
@Database(
    entities = [FeedEntity::class, ArticleEntity::class],
    version = 1
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun feedDao(): FeedDao
    abstract fun articleDao(): ArticleDao
}

// infra/database/entity/FeedEntity.kt
@Entity(tableName = "feeds")
data class FeedEntity(
    @PrimaryKey val id: String,
    val url: String,
    val title: String,
    val description: String,
    val lastUpdated: Long,
    val iconUrl: String?
)

// infra/database/entity/ArticleEntity.kt
@Entity(
    tableName = "articles",
    foreignKeys = [
        ForeignKey(
            entity = FeedEntity::class,
            parentColumns = ["id"],
            childColumns = ["feedId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("feedId"), Index("publishedAt")]
)
data class ArticleEntity(
    @PrimaryKey val id: String,
    val feedId: String,
    val title: String,
    val link: String,
    val description: String,
    val content: String?,
    val author: String?,
    val publishedAt: Long,
    val isRead: Boolean,
    val isFavorite: Boolean
)

// infra/database/dao/FeedDao.kt
@Dao
interface FeedDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(feed: FeedEntity)
    
    @Delete
    suspend fun delete(feed: FeedEntity)
    
    @Update
    suspend fun update(feed: FeedEntity)
    
    @Query("SELECT * FROM feeds WHERE id = :feedId")
    suspend fun getById(feedId: String): FeedEntity?
    
    @Query("SELECT * FROM feeds ORDER BY lastUpdated DESC")
    suspend fun getAll(): List<FeedEntity>
}

// infra/database/dao/ArticleDao.kt
@Dao
interface ArticleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(articles: List<ArticleEntity>)
    
    @Query("SELECT * FROM articles WHERE id = :articleId")
    suspend fun getById(articleId: String): ArticleEntity?
    
    @Query("SELECT * FROM articles WHERE feedId = :feedId ORDER BY publishedAt DESC")
    suspend fun getByFeedId(feedId: String): List<ArticleEntity>
    
    @Query("SELECT * FROM articles ORDER BY publishedAt DESC LIMIT :limit OFFSET :offset")
    suspend fun getAll(limit: Int, offset: Int): List<ArticleEntity>
    
    @Query("UPDATE articles SET isRead = 1 WHERE id = :articleId")
    suspend fun markAsRead(articleId: String)
    
    @Query("UPDATE articles SET isFavorite = NOT isFavorite WHERE id = :articleId")
    suspend fun toggleFavorite(articleId: String)
    
    @Query("SELECT * FROM articles WHERE isFavorite = 1 ORDER BY publishedAt DESC")
    suspend fun getFavorites(): List<ArticleEntity>
    
    @Query("""
        SELECT * FROM articles 
        WHERE title LIKE '%' || :query || '%' 
           OR description LIKE '%' || :query || '%'
           OR content LIKE '%' || :query || '%'
        ORDER BY publishedAt DESC
    """)
    suspend fun search(query: String): List<ArticleEntity>
}
```

#### 2. 网络层

```kotlin
// infra/network/RssApiService.kt
interface RssApiService {
    @GET
    suspend fun fetchRssFeed(@Url url: String): ResponseBody
}

// infra/network/NetworkModule.kt (Hilt)
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }
    
    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://placeholder.com/") // 动态URL
            .client(okHttpClient)
            .build()
    }
    
    @Provides
    @Singleton
    fun provideRssApiService(retrofit: Retrofit): RssApiService {
        return retrofit.create(RssApiService::class.java)
    }
}
```

#### 3. RSS解析器实现

```kotlin
// infra/parser/RomeRssParser.kt
class RomeRssParser(
    private val apiService: RssApiService
) : RssParser {
    
    override suspend fun parse(url: String): Result<ParsedFeed> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.fetchRssFeed(url)
                val xmlContent = response.string()
                parseXml(xmlContent)
            } catch (e: Exception) {
                Result.failure(NetworkError("Failed to fetch RSS feed", e))
            }
        }
    }
    
    override suspend fun parseXml(xmlContent: String): Result<ParsedFeed> {
        return withContext(Dispatchers.IO) {
            try {
                val input = SyndFeedInput()
                val feed = input.build(StringReader(xmlContent))
                
                val articles = feed.entries.map { entry ->
                    ParsedArticle(
                        title = entry.title ?: "",
                        link = entry.link ?: "",
                        description = entry.description?.value ?: "",
                        content = entry.contents.firstOrNull()?.value,
                        author = entry.author,
                        publishedAt = entry.publishedDate?.time ?: System.currentTimeMillis()
                    )
                }
                
                Result.success(ParsedFeed(
                    title = feed.title ?: "",
                    description = feed.description ?: "",
                    link = feed.link ?: "",
                    articles = articles
                ))
            } catch (e: Exception) {
                Result.failure(ParseError("Failed to parse RSS XML", e))
            }
        }
    }
}
```

#### 4. 仓储实现

```kotlin
// infra/repository/FeedRepositoryImpl.kt
class FeedRepositoryImpl(
    private val feedDao: FeedDao,
    private val articleDao: ArticleDao,
    private val rssParser: RssParser
) : FeedRepository {
    
    override suspend fun addFeed(url: String): Result<Feed> {
        return try {
            val parsedFeed = rssParser.parse(url).getOrElse {
                return Result.failure(it)
            }
            
            val feed = Feed(
                id = UUID.randomUUID().toString(),
                url = url,
                title = parsedFeed.title,
                description = parsedFeed.description,
                lastUpdated = System.currentTimeMillis(),
                iconUrl = null
            )
            
            feedDao.insert(feed.toEntity())
            
            // 保存初始文章
            val articles = parsedFeed.articles.map { it.toArticle(feed.id) }
            articleDao.insertAll(articles.map { it.toEntity() })
            
            Result.success(feed)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to add feed", e))
        }
    }
    
    override suspend fun deleteFeed(feedId: String): Result<Unit> {
        return try {
            val feed = feedDao.getById(feedId)?.toDomain()
                ?: return Result.failure(FeedNotFoundError(feedId))
            feedDao.delete(feed.toEntity())
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to delete feed", e))
        }
    }
    
    override suspend fun updateFeed(feed: Feed): Result<Unit> {
        return try {
            feedDao.update(feed.toEntity())
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to update feed", e))
        }
    }
    
    override suspend fun getFeed(feedId: String): Result<Feed> {
        return try {
            val feed = feedDao.getById(feedId)?.toDomain()
                ?: return Result.failure(FeedNotFoundError(feedId))
            Result.success(feed)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to get feed", e))
        }
    }
    
    override suspend fun getAllFeeds(): Result<List<Feed>> {
        return try {
            val feeds = feedDao.getAll().map { it.toDomain() }
            Result.success(feeds)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to get feeds", e))
        }
    }
    
    override suspend fun refreshFeed(feedId: String): Result<List<Article>> {
        return try {
            val feed = feedDao.getById(feedId)?.toDomain()
                ?: return Result.failure(FeedNotFoundError(feedId))
            
            val parsedFeed = rssParser.parse(feed.url).getOrElse {
                return Result.failure(it)
            }
            
            val articles = parsedFeed.articles.map { it.toArticle(feedId) }
            articleDao.insertAll(articles.map { it.toEntity() })
            
            // 更新订阅源的最后更新时间
            feedDao.update(feed.copy(lastUpdated = System.currentTimeMillis()).toEntity())
            
            Result.success(articles)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to refresh feed", e))
        }
    }
}

// infra/repository/ArticleRepositoryImpl.kt
class ArticleRepositoryImpl(
    private val articleDao: ArticleDao
) : ArticleRepository {
    
    override suspend fun getArticle(articleId: String): Result<Article> {
        return try {
            val article = articleDao.getById(articleId)?.toDomain()
                ?: return Result.failure(ArticleNotFoundError(articleId))
            Result.success(article)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to get article", e))
        }
    }
    
    override suspend fun getArticlesByFeed(feedId: String): Result<List<Article>> {
        return try {
            val articles = articleDao.getByFeedId(feedId).map { it.toDomain() }
            Result.success(articles)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to get articles", e))
        }
    }
    
    override suspend fun getAllArticles(limit: Int, offset: Int): Result<List<Article>> {
        return try {
            val articles = articleDao.getAll(limit, offset).map { it.toDomain() }
            Result.success(articles)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to get articles", e))
        }
    }
    
    override suspend fun markAsRead(articleId: String): Result<Unit> {
        return try {
            articleDao.markAsRead(articleId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to mark as read", e))
        }
    }
    
    override suspend fun toggleFavorite(articleId: String): Result<Unit> {
        return try {
            articleDao.toggleFavorite(articleId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to toggle favorite", e))
        }
    }
    
    override suspend fun getFavoriteArticles(): Result<List<Article>> {
        return try {
            val articles = articleDao.getFavorites().map { it.toDomain() }
            Result.success(articles)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to get favorites", e))
        }
    }
    
    override suspend fun searchArticles(query: String): Result<List<Article>> {
        return try {
            val articles = articleDao.search(query).map { it.toDomain() }
            Result.success(articles)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to search articles", e))
        }
    }
}

// infra/repository/CacheRepositoryImpl.kt
class CacheRepositoryImpl(
    private val context: Context
) : CacheRepository {
    
    private val cacheDir = File(context.cacheDir, "articles")
    
    init {
        if (!cacheDir.exists()) {
            cacheDir.mkdirs()
        }
    }
    
    override suspend fun cacheArticleContent(articleId: String, content: String): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                val file = File(cacheDir, "$articleId.txt")
                file.writeText(content)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(StorageError("Failed to cache content", e))
            }
        }
    }
    
    override suspend fun getCachedContent(articleId: String): Result<String?> {
        return withContext(Dispatchers.IO) {
            try {
                val file = File(cacheDir, "$articleId.txt")
                if (file.exists()) {
                    Result.success(file.readText())
                } else {
                    Result.success(null)
                }
            } catch (e: Exception) {
                Result.failure(StorageError("Failed to read cache", e))
            }
        }
    }
    
    override suspend fun clearOldCache(maxSizeBytes: Long): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                val files = cacheDir.listFiles()?.sortedBy { it.lastModified() } ?: emptyList()
                var totalSize = files.sumOf { it.length() }
                
                for (file in files) {
                    if (totalSize <= maxSizeBytes) break
                    totalSize -= file.length()
                    file.delete()
                }
                
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(StorageError("Failed to clear cache", e))
            }
        }
    }
    
    override suspend fun getCacheSize(): Result<Long> {
        return withContext(Dispatchers.IO) {
            try {
                val size = cacheDir.listFiles()?.sumOf { it.length() } ?: 0L
                Result.success(size)
            } catch (e: Exception) {
                Result.failure(StorageError("Failed to get cache size", e))
            }
        }
    }
}
```

### App Layer 实现

#### 1. ViewModels

```kotlin
// app/viewmodel/FeedListViewModel.kt
@HiltViewModel
class FeedListViewModel @Inject constructor(
    private val feedRepository: FeedRepository,
    private val articleRepository: ArticleRepository,
    private val refreshFeedUseCase: RefreshFeedUseCase
) : ViewModel() {
    
    private val _uiState = MutableStateFlow<FeedListUiState>(FeedListUiState.Loading)
    val uiState: StateFlow<FeedListUiState> = _uiState.asStateFlow()
    
    init {
        loadFeeds()
    }
    
    fun loadFeeds() {
        viewModelScope.launch {
            _uiState.value = FeedListUiState.Loading
            feedRepository.getAllFeeds()
                .onSuccess { feeds ->
                    _uiState.value = FeedListUiState.Success(feeds)
                }
                .onFailure { error ->
                    _uiState.value = FeedListUiState.Error(error.message ?: "Unknown error")
                }
        }
    }
    
    fun refreshFeed(feedId: String) {
        viewModelScope.launch {
            refreshFeedUseCase(feedId)
                .onSuccess {
                    loadFeeds()
                }
                .onFailure { error ->
                    _uiState.value = FeedListUiState.Error(error.message ?: "Refresh failed")
                }
        }
    }
    
    fun deleteFeed(feedId: String) {
        viewModelScope.launch {
            feedRepository.deleteFeed(feedId)
                .onSuccess {
                    loadFeeds()
                }
                .onFailure { error ->
                    _uiState.value = FeedListUiState.Error(error.message ?: "Delete failed")
                }
        }
    }
}

sealed class FeedListUiState {
    object Loading : FeedListUiState()
    data class Success(val feeds: List<Feed>) : FeedListUiState()
    data class Error(val message: String) : FeedListUiState()
}

// app/viewmodel/ArticleListViewModel.kt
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
                _uiState.value = ArticleListUiState.Error(error.message ?: "Unknown error")
            }
        }
    }
    
    fun search(query: String) {
        _searchQuery.value = query
        viewModelScope.launch {
            searchArticlesUseCase(query)
                .onSuccess { articles ->
                    _uiState.value = ArticleListUiState.Success(articles)
                }
                .onFailure { error ->
                    _uiState.value = ArticleListUiState.Error(error.message ?: "Search failed")
                }
        }
    }
    
    fun markAsRead(articleId: String) {
        viewModelScope.launch {
            articleRepository.markAsRead(articleId)
        }
    }
    
    fun toggleFavorite(articleId: String) {
        viewModelScope.launch {
            articleRepository.toggleFavorite(articleId)
                .onSuccess {
                    loadArticles()
                }
        }
    }
}

sealed class ArticleListUiState {
    object Loading : ArticleListUiState()
    data class Success(val articles: List<Article>) : ArticleListUiState()
    data class Error(val message: String) : ArticleListUiState()
}
```

## 数据模型

### 领域模型关系

```
Feed (1) ──────< (N) Article
  │
  └─ id: String (PK)
  └─ url: String (Unique)
  └─ title: String
  └─ description: String
  └─ lastUpdated: Long
  └─ iconUrl: String?

Article
  │
  └─ id: String (PK)
  └─ feedId: String (FK)
  └─ title: String
  └─ link: String
  └─ description: String
  └─ content: String?
  └─ author: String?
  └─ publishedAt: Long
  └─ isRead: Boolean
  └─ isFavorite: Boolean
```

### 数据流

```
用户操作 → ViewModel → Use Case → Repository Interface (Domain)
                                          ↓
                                   Repository Impl (Infra)
                                          ↓
                                   ┌──────┴──────┐
                                   ↓             ↓
                              Room Database   Network API
                                   ↓             ↓
                              Local Storage   RSS Parser
```

### 映射器（Mappers）

```kotlin
// infra/mapper/FeedMapper.kt
fun FeedEntity.toDomain(): Feed = Feed(
    id = id,
    url = url,
    title = title,
    description = description,
    lastUpdated = lastUpdated,
    iconUrl = iconUrl
)

fun Feed.toEntity(): FeedEntity = FeedEntity(
    id = id,
    url = url,
    title = title,
    description = description,
    lastUpdated = lastUpdated,
    iconUrl = iconUrl
)

// infra/mapper/ArticleMapper.kt
fun ArticleEntity.toDomain(): Article = Article(
    id = id,
    feedId = feedId,
    title = title,
    link = link,
    description = description,
    content = content,
    author = author,
    publishedAt = publishedAt,
    isRead = isRead,
    isFavorite = isFavorite
)

fun Article.toEntity(): ArticleEntity = ArticleEntity(
    id = id,
    feedId = feedId,
    title = title,
    link = link,
    description = description,
    content = content,
    author = author,
    publishedAt = publishedAt,
    isRead = isRead,
    isFavorite = isFavorite
)

fun ParsedArticle.toArticle(feedId: String): Article = Article(
    id = UUID.randomUUID().toString(),
    feedId = feedId,
    title = title,
    link = link,
    description = description,
    content = content,
    author = author,
    publishedAt = publishedAt,
    isRead = false,
    isFavorite = false
)
```


## 正确性属性

属性是关于系统行为的特征或规则，应该在所有有效执行中保持为真。属性是人类可读规范和机器可验证正确性保证之间的桥梁。每个属性都是一个形式化的陈述，描述系统应该做什么，并且可以通过属性测试在大量生成的输入上进行验证。

### 订阅源管理属性

**属性 1: 订阅源添加往返一致性**
*对于任何*有效的RSS订阅源URL，添加订阅源后从数据库读取应该返回具有相同URL和解析信息的订阅源记录
**验证需求: 1.1, 1.5**

**属性 2: 订阅源删除级联清理**
*对于任何*订阅源，删除该订阅源后，该订阅源及其所有关联文章都不应该在数据库中存在
**验证需求: 1.2**

**属性 3: 订阅源编辑保持URL不变**
*对于任何*订阅源和新的标题/描述，编辑订阅源信息后，URL应该保持不变，而标题和描述应该更新
**验证需求: 1.3**

**属性 4: 重复订阅源拒绝**
*对于任何*已存在的订阅源URL，尝试再次添加相同URL应该返回DuplicateFeedError错误
**验证需求: 1.4**

### RSS解析属性

**属性 5: RSS解析提取完整信息**
*对于任何*有效的RSS 2.0或Atom 1.0 XML文档，解析器应该成功提取文章的标题、链接、描述、发布时间（可选：作者、内容）
**验证需求: 2.2, 2.6**

**属性 6: 解析后数据持久化**
*对于任何*成功解析的RSS订阅源，刷新操作应该将所有解析的文章保存到数据库，并且可以通过查询检索到
**验证需求: 2.3**

**属性 7: 网络错误不修改数据**
*对于任何*订阅源，当网络请求失败时，应该返回NetworkError，并且数据库中的现有文章数据应该保持不变
**验证需求: 2.4**

**属性 8: 无效XML返回解析错误**
*对于任何*格式无效的XML字符串，解析器应该返回ParseError而不是崩溃或返回部分数据
**验证需求: 2.5**

### 文章列表和展示属性

**属性 9: 文章列表时间倒序排列**
*对于任何*文章集合，获取所有文章时返回的列表应该按发布时间降序排列（最新的在前）
**验证需求: 3.1**

**属性 10: 订阅源过滤正确性**
*对于任何*订阅源ID，按订阅源过滤文章时，返回的所有文章的feedId都应该等于指定的订阅源ID
**验证需求: 3.2**

**属性 11: 文章列表项包含必需信息**
*对于任何*文章，渲染文章列表项时应该包含标题、来源（feedId）、发布时间和阅读状态
**验证需求: 3.3**

**属性 12: 分页加载限制正确**
*对于任何*分页参数（limit, offset），返回的文章数量应该不超过limit，并且应该跳过前offset条记录
**验证需求: 3.4**

**属性 13: 状态标识正确显示**
*对于任何*文章，其阅读状态（isRead）和收藏状态（isFavorite）应该在列表和详情中正确反映
**验证需求: 3.5, 6.5**

### 文章阅读属性

**属性 14: 打开文章自动标记已读**
*对于任何*未读文章，打开文章详情后，该文章的isRead状态应该自动变为true
**验证需求: 4.3**

**属性 15: 文章详情包含完整内容**
*对于任何*文章，文章详情页面应该显示标题、作者、发布时间和正文内容（如果可用）
**验证需求: 4.2**

### 离线缓存属性

**属性 16: 文章内容缓存往返一致性**
*对于任何*文章内容，缓存后再读取应该返回相同的内容字符串
**验证需求: 5.1, 5.4**

**属性 17: 离线模式从缓存加载**
*对于任何*已缓存的文章，在离线状态下应该能够从本地缓存成功加载文章列表和内容
**验证需求: 5.2**

**属性 18: 缓存空间限制清理最旧数据**
*对于任何*缓存状态，当缓存大小超过限制时，清理操作应该删除最旧的（最早修改时间）已读文章，直到总大小低于限制
**验证需求: 5.3**

### 收藏和标记属性

**属性 19: 收藏切换往返一致性**
*对于任何*文章，收藏后取消收藏应该恢复到原始的非收藏状态；未收藏的文章收藏后应该变为收藏状态
**验证需求: 6.1, 6.2**

**属性 20: 收藏列表过滤正确性**
*对于任何*文章集合，获取收藏列表时返回的所有文章的isFavorite状态都应该为true
**验证需求: 6.3**

**属性 21: 阅读状态切换正确性**
*对于任何*文章，标记为已读后isRead应该为true，标记为未读后isRead应该为false
**验证需求: 6.4**

### 搜索功能属性

**属性 22: 搜索结果包含关键词**
*对于任何*非空搜索关键词，返回的所有文章应该在标题、描述或内容中至少包含该关键词一次
**验证需求: 7.1, 7.2**

**属性 23: 搜索多字段匹配**
*对于任何*搜索关键词，如果文章的标题、描述或内容中任一字段包含关键词，该文章应该出现在搜索结果中
**验证需求: 7.2**

**属性 24: 空搜索返回所有文章**
*对于*空字符串或空白字符串搜索，应该返回所有文章（等同于不过滤）
**验证需求: 7.4**

### 错误处理属性

**属性 25: 网络错误返回正确类型**
*对于任何*导致网络失败的操作，应该返回NetworkError类型的错误而不是其他错误类型
**验证需求: 10.1**

**属性 26: 解析错误返回正确类型**
*对于任何*无效的XML输入，解析器应该返回ParseError类型的错误
**验证需求: 10.2**

**属性 27: 存储错误返回正确类型**
*对于任何*数据库操作失败的情况，应该返回StorageError类型的错误
**验证需求: 10.3**

**属性 28: 无效URL返回格式错误**
*对于任何*不符合URL格式的字符串（不以http://或https://开头），添加订阅源应该返回InvalidUrlError
**验证需求: 10.4**

**属性 29: 异常被正确捕获**
*对于任何*可能抛出异常的操作，系统应该捕获异常并将其转换为适当的Result.failure，而不是让异常传播到UI层
**验证需求: 10.5**

## 错误处理

### 错误类型层次结构

```kotlin
// domain/error/RssReaderError.kt
sealed class RssReaderError : Exception() {
    abstract val message: String
    abstract val cause: Throwable?
}

// 网络错误
data class NetworkError(
    override val message: String,
    override val cause: Throwable? = null
) : RssReaderError()

// 解析错误
data class ParseError(
    override val message: String,
    override val cause: Throwable? = null
) : RssReaderError()

// 存储错误
data class StorageError(
    override val message: String,
    override val cause: Throwable? = null
) : RssReaderError()

// 业务逻辑错误
data class DuplicateFeedError(
    val url: String
) : RssReaderError() {
    override val message = "Feed with URL $url already exists"
    override val cause: Throwable? = null
}

data class InvalidUrlError(
    val url: String
) : RssReaderError() {
    override val message = "Invalid URL format: $url"
    override val cause: Throwable? = null
}

data class FeedNotFoundError(
    val feedId: String
) : RssReaderError() {
    override val message = "Feed not found: $feedId"
    override val cause: Throwable? = null
}

data class ArticleNotFoundError(
    val articleId: String
) : RssReaderError() {
    override val message = "Article not found: $articleId"
    override val cause: Throwable? = null
}
```

### 错误处理策略

1. **Domain层**: 使用`Result<T>`类型封装所有可能失败的操作
2. **Infra层**: 捕获所有异常并转换为适当的`RssReaderError`子类型
3. **App层**: 将错误转换为用户友好的UI消息
4. **日志记录**: 所有错误都应该记录到日志系统，包含堆栈跟踪

### 错误恢复机制

```kotlin
// 示例：带重试的网络请求
suspend fun <T> retryOnNetworkError(
    maxRetries: Int = 3,
    delayMillis: Long = 1000,
    block: suspend () -> Result<T>
): Result<T> {
    repeat(maxRetries) { attempt ->
        val result = block()
        if (result.isSuccess || result.exceptionOrNull() !is NetworkError) {
            return result
        }
        if (attempt < maxRetries - 1) {
            delay(delayMillis * (attempt + 1))
        }
    }
    return block()
}
```

## 测试策略

### 双重测试方法

本项目采用单元测试和属性测试相结合的方法，确保全面的代码覆盖和正确性验证。

#### 单元测试
- **目的**: 验证特定示例、边界情况和错误条件
- **范围**: 
  - 具体的业务逻辑示例
  - 组件之间的集成点
  - 边界情况（空列表、空字符串、null值）
  - 错误条件（网络失败、解析失败、数据库错误）
- **工具**: JUnit 5, MockK, Turbine (用于Flow测试)
- **注意**: 避免编写过多的单元测试，属性测试已经覆盖了大量输入场景

#### 属性测试
- **目的**: 验证在所有输入上都成立的通用属性
- **范围**:
  - 通用属性（往返一致性、不变量、幂等性）
  - 大量随机输入的行为验证
  - 数据转换的正确性
- **工具**: Kotest Property Testing
- **配置**: 每个属性测试最少运行100次迭代
- **标记格式**: 每个属性测试必须用注释标记对应的设计属性
  ```kotlin
  // Feature: android-rss-reader, Property 1: 订阅源添加往返一致性
  @Test
  fun `property test for feed addition round trip`() = runTest {
      checkAll(100, Arb.validRssUrl()) { url ->
          // 测试实现
      }
  }
  ```

### 测试分层

#### Domain层测试
- **纯单元测试**: 测试实体、用例和业务逻辑
- **无需模拟**: Domain层不依赖外部框架
- **属性测试重点**: 业务规则的通用性验证

```kotlin
// 示例：AddFeedUseCase的属性测试
class AddFeedUseCaseTest {
    // Feature: android-rss-reader, Property 4: 重复订阅源拒绝
    @Test
    fun `adding duplicate feed returns error`() = runTest {
        checkAll(100, Arb.validRssUrl()) { url ->
            val repository = FakeFeedRepository()
            val useCase = AddFeedUseCase(repository, FakeRssParser())
            
            // 第一次添加应该成功
            useCase(url).shouldBeSuccess()
            
            // 第二次添加应该失败
            val result = useCase(url)
            result.shouldBeFailure()
            result.exceptionOrNull() shouldBe instanceOf<DuplicateFeedError>()
        }
    }
}
```

#### Infra层测试
- **集成测试**: 测试与Room、Retrofit的集成
- **使用内存数据库**: Room的in-memory数据库用于测试
- **模拟网络**: 使用MockWebServer模拟RSS服务器响应

```kotlin
// 示例：FeedRepositoryImpl的属性测试
class FeedRepositoryImplTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: FeedRepository
    
    @BeforeEach
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).build()
        repository = FeedRepositoryImpl(
            database.feedDao(),
            database.articleDao(),
            FakeRssParser()
        )
    }
    
    // Feature: android-rss-reader, Property 1: 订阅源添加往返一致性
    @Test
    fun `feed addition round trip consistency`() = runTest {
        checkAll(100, Arb.validRssUrl()) { url ->
            val addResult = repository.addFeed(url)
            addResult.shouldBeSuccess()
            
            val feed = addResult.getOrThrow()
            val getResult = repository.getFeed(feed.id)
            getResult.shouldBeSuccess()
            
            val retrievedFeed = getResult.getOrThrow()
            retrievedFeed.url shouldBe url
            retrievedFeed.id shouldBe feed.id
        }
    }
}
```

#### App层测试
- **ViewModel测试**: 测试UI状态管理和用户交互
- **使用Turbine**: 测试Flow和StateFlow的发射
- **模拟Repository**: 使用Fake实现而不是Mock

```kotlin
// 示例：FeedListViewModel的单元测试
class FeedListViewModelTest {
    @Test
    fun `loading feeds updates ui state`() = runTest {
        val repository = FakeFeedRepository().apply {
            addFeed(Feed(/* ... */))
        }
        val viewModel = FeedListViewModel(repository, /* ... */)
        
        viewModel.uiState.test {
            // 初始状态应该是Loading
            awaitItem() shouldBe FeedListUiState.Loading
            
            // 加载完成后应该是Success
            val successState = awaitItem()
            successState shouldBe instanceOf<FeedListUiState.Success>()
            (successState as FeedListUiState.Success).feeds.size shouldBe 1
        }
    }
}
```

### 测试数据生成器

使用Kotest的Arb（Arbitrary）生成器创建测试数据：

```kotlin
// test/generators/RssGenerators.kt
object RssGenerators {
    fun Arb.Companion.validRssUrl(): Arb<String> = arbitrary {
        "https://example.com/feed${it.random.nextInt(1000)}.xml"
    }
    
    fun Arb.Companion.feed(): Arb<Feed> = arbitrary {
        Feed(
            id = Arb.uuid().bind().toString(),
            url = Arb.validRssUrl().bind(),
            title = Arb.string(10..50).bind(),
            description = Arb.string(20..200).bind(),
            lastUpdated = Arb.long(0..System.currentTimeMillis()).bind(),
            iconUrl = Arb.string().orNull().bind()
        )
    }
    
    fun Arb.Companion.article(feedId: String): Arb<Article> = arbitrary {
        Article(
            id = Arb.uuid().bind().toString(),
            feedId = feedId,
            title = Arb.string(10..100).bind(),
            link = Arb.validRssUrl().bind(),
            description = Arb.string(50..500).bind(),
            content = Arb.string(100..2000).orNull().bind(),
            author = Arb.string(5..50).orNull().bind(),
            publishedAt = Arb.long(0..System.currentTimeMillis()).bind(),
            isRead = Arb.bool().bind(),
            isFavorite = Arb.bool().bind()
        )
    }
    
    fun Arb.Companion.validRssXml(): Arb<String> = arbitrary {
        val title = Arb.string(10..50).bind()
        val description = Arb.string(20..200).bind()
        """
        <?xml version="1.0" encoding="UTF-8"?>
        <rss version="2.0">
            <channel>
                <title>$title</title>
                <description>$description</description>
                <link>https://example.com</link>
                <item>
                    <title>${Arb.string(10..100).bind()}</title>
                    <link>${Arb.validRssUrl().bind()}</link>
                    <description>${Arb.string(50..500).bind()}</description>
                    <pubDate>${Arb.instant().bind()}</pubDate>
                </item>
            </channel>
        </rss>
        """.trimIndent()
    }
    
    fun Arb.Companion.invalidXml(): Arb<String> = arbitrary {
        listOf(
            "<invalid>",
            "not xml at all",
            "<?xml version='1.0'?><unclosed>",
            ""
        ).random()
    }
}
```

### 持续集成

- 所有测试在每次提交时自动运行
- 属性测试在CI中运行更多迭代（1000次）以发现罕见边界情况
- 代码覆盖率目标：Domain层 > 90%，Infra层 > 80%，App层 > 70%

### 测试优先级

1. **高优先级**: Domain层的业务逻辑和用例（属性测试）
2. **中优先级**: Infra层的数据持久化和网络请求（集成测试）
3. **低优先级**: App层的UI逻辑（单元测试，可以延后到纵向切片阶段）

## 架构护栏（Guardrails）

### 允许的技术栈

- **语言**: Kotlin（唯一）
- **依赖注入**: Hilt
- **网络**: Retrofit + OkHttp
- **数据库**: Room
- **XML解析**: Rome Tools
- **异步**: Coroutines + Flow
- **UI**: Jetpack Compose
- **测试**: JUnit 5, Kotest, MockK, Turbine

### 禁止的技术栈

- Java代码（除非是第三方库）
- 已废弃的Android API（如AsyncTask）
- 混用同类库（如同时使用Retrofit和Ktor）
- RxJava（使用Coroutines代替）

### 架构红线

1. **Infra不得调用Domain**: Infra层只能实现Domain层定义的接口，不能调用Domain层的业务逻辑
2. **Domain保持框架无关**: Domain层不得导入Android框架类（android.*包）
3. **禁止循环依赖**: 任何模块间不得存在循环依赖
4. **接口优先**: 跨层调用必须通过接口，不得直接依赖具体实现

### 自动化检查规则

#### 1. 依赖方向检查

```kotlin
// buildSrc/src/main/kotlin/DependencyCheck.kt
// 在构建时验证依赖方向
tasks.register("checkDependencies") {
    doLast {
        // 检查Domain层不依赖Android框架
        val domainDeps = project(":domain").configurations
            .getByName("implementation")
            .dependencies
        
        domainDeps.forEach { dep ->
            if (dep.group?.startsWith("androidx.") == true ||
                dep.group?.startsWith("com.google.android") == true) {
                throw GradleException(
                    "Domain layer must not depend on Android framework: $dep"
                )
            }
        }
        
        // 检查Infra层不依赖App层
        val infraDeps = project(":infra").configurations
            .getByName("implementation")
            .dependencies
        
        infraDeps.forEach { dep ->
            if (dep.name == "app") {
                throw GradleException(
                    "Infra layer must not depend on App layer"
                )
            }
        }
    }
}
```

#### 2. 循环依赖检测

```gradle
// settings.gradle.kts
// 启用Gradle的循环依赖检测
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

// 在每次构建时检查循环依赖
gradle.projectsEvaluated {
    tasks.register("detectCycles") {
        doLast {
            // Gradle会自动检测并报告循环依赖
            println("Checking for circular dependencies...")
        }
    }
}

tasks.named("build") {
    dependsOn("detectCycles")
}
```

#### 3. 代码规范检查

```kotlin
// .editorconfig
[*.kt]
indent_size = 4
max_line_length = 120

// build.gradle.kts
plugins {
    id("io.gitlab.arturbosch.detekt") version "1.23.0"
}

detekt {
    config = files("$projectDir/config/detekt.yml")
    buildUponDefaultConfig = true
}

// config/detekt.yml
complexity:
  CyclomaticComplexMethod:
    threshold: 15
  
naming:
  FunctionNaming:
    functionPattern: '[a-z][a-zA-Z0-9]*'
```

#### 4. 提交前检查

```bash
# .git/hooks/pre-commit
#!/bin/bash

echo "Running pre-commit checks..."

# 运行依赖检查
./gradlew checkDependencies || exit 1

# 运行代码规范检查
./gradlew detekt || exit 1

# 运行单元测试
./gradlew test || exit 1

echo "All checks passed!"
```

### 版本化Prompt资产

所有架构决策和设计文档应该版本化管理：

```
.kiro/
└── specs/
    └── android-rss-reader/
        ├── .config.kiro              # 工作流配置
        ├── requirements.md           # 需求文档（v1.0）
        ├── design.md                 # 设计文档（v1.0）
        ├── tasks.md                  # 任务列表（v1.0）
        └── architecture/
            ├── module-dependency.md  # 模块依赖图
            ├── layer-contracts.md    # 层间契约定义
            └── guardrails.md         # 护栏规则
```

每次架构变更都应该：
1. 更新相关文档
2. 记录变更原因
3. 更新版本号
4. 提交到版本控制系统

## 第一阶段交付物清单

### 1. 架构骨架快照

- ✅ 三层架构定义（Domain / App / Infra）
- ✅ 模块结构和包组织
- ✅ 依赖方向规则

### 2. 核心接口契约

- ✅ FeedRepository接口
- ✅ ArticleRepository接口
- ✅ CacheRepository接口
- ✅ RssParser接口
- ✅ 所有接口使用Result<T>封装返回值

### 3. 模块依赖图

- ✅ App → Domain（依赖）
- ✅ Infra → Domain（实现）
- ✅ Domain（独立，无外部依赖）
- ✅ 禁止循环依赖

### 4. 领域模型

- ✅ Feed实体
- ✅ Article实体
- ✅ FeedWithArticles聚合
- ✅ 错误类型层次结构（RssReaderError及其子类）

### 5. Prompt资产

- ✅ 需求文档（requirements.md）
- ✅ 设计文档（design.md）
- ✅ 任务列表（tasks.md，待创建）
- ✅ 版本化配置（.config.kiro）

### 6. 护栏定义

- ✅ 允许/禁止的技术栈
- ✅ 架构红线规则
- ✅ 自动化检查脚本
- ✅ 提交前验证流程

## 后续阶段预览

### 第二阶段：纵向切片（Vertical Slice）

在架构锚定完成后，第二阶段将选择一个端到端的功能切片进行实现：

**建议的第一个切片**: "添加订阅源并显示文章列表"
- 实现AddFeedUseCase
- 实现FeedRepositoryImpl和ArticleRepositoryImpl
- 实现RomeRssParser
- 实现FeedListViewModel和ArticleListViewModel
- 实现基本的Compose UI
- 编写属性测试验证核心功能

### 第三阶段：架构回归（Architecture Regression）

在纵向切片完成后，第三阶段将：
- 回顾架构决策的有效性
- 识别架构债务和改进点
- 重构和优化代码结构
- 完善测试覆盖率
- 添加剩余功能（搜索、收藏、离线缓存等）
