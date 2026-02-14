# Architecture Documentation

## Overview

This Android RSS Reader follows a **three-layer architecture** pattern that enforces clear separation of concerns and dependency rules. The architecture is designed to be testable, maintainable, and scalable.

## Three-Layer Architecture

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

## Layer Responsibilities

### 1. Domain Layer (`com.example.rssreader.domain`)

**Purpose**: Contains the core business logic and rules. This layer is **framework-agnostic** (pure Kotlin).

**Components**:
- **model/** - Domain entities (Feed, Article, FeedWithArticles)
- **repository/** - Repository interface contracts
- **usecase/** - Business logic use cases
- **error/** - Domain-specific error types
- **parser/** - RSS parser interface

**Rules**:
- ✅ Pure Kotlin - NO Android framework dependencies
- ✅ Defines interfaces (contracts) for external dependencies
- ✅ Contains business logic and validation rules
- ❌ Does NOT depend on App or Infra layers
- ❌ Does NOT contain implementation details

**Example**:
```kotlin
// Domain entity
data class Feed(
    val id: String,
    val url: String,
    val title: String,
    val description: String
)

// Repository interface (contract)
interface FeedRepository {
    suspend fun addFeed(url: String): Result<Feed>
    suspend fun getAllFeeds(): Result<List<Feed>>
}
```

### 2. App Layer (`com.example.rssreader.app`)

**Purpose**: Handles UI presentation and user interaction using Jetpack Compose.

**Components**:
- **ui/** - Compose UI components (screens, dialogs)
- **viewmodel/** - ViewModels for state management
- **navigation/** - Navigation configuration

**Rules**:
- ✅ Depends on Domain Layer interfaces
- ✅ Uses ViewModels to manage UI state
- ✅ Observes data through StateFlow/Flow
- ❌ Does NOT directly access Infra layer
- ❌ Does NOT contain business logic

**Example**:
```kotlin
@HiltViewModel
class FeedListViewModel @Inject constructor(
    private val feedRepository: FeedRepository // Domain interface
) : ViewModel() {
    private val _uiState = MutableStateFlow<FeedListUiState>(Loading)
    val uiState: StateFlow<FeedListUiState> = _uiState.asStateFlow()
    
    fun loadFeeds() {
        viewModelScope.launch {
            feedRepository.getAllFeeds()
                .onSuccess { feeds -> _uiState.value = Success(feeds) }
                .onFailure { error -> _uiState.value = Error(error) }
        }
    }
}
```

### 3. Infra Layer (`com.example.rssreader.infra`)

**Purpose**: Provides concrete implementations of Domain interfaces using Android frameworks and libraries.

**Components**:
- **database/** - Room database implementation
  - **entity/** - Room entity classes
  - **dao/** - Data Access Objects
- **network/** - Retrofit network layer
- **parser/** - RSS parser implementation (Rome Tools)
- **repository/** - Repository interface implementations
- **mapper/** - Entity-to-domain model converters
- **di/** - Hilt dependency injection modules

**Rules**:
- ✅ Implements Domain Layer interfaces
- ✅ Contains framework-specific code (Room, Retrofit, etc.)
- ✅ Handles data persistence and network operations
- ❌ Does NOT depend on App layer
- ❌ Does NOT expose implementation details to Domain

**Example**:
```kotlin
class FeedRepositoryImpl @Inject constructor(
    private val feedDao: FeedDao,
    private val rssParser: RssParser
) : FeedRepository { // Implements Domain interface
    
    override suspend fun addFeed(url: String): Result<Feed> {
        return try {
            val parsedFeed = rssParser.parse(url).getOrElse { 
                return Result.failure(it) 
            }
            val feed = parsedFeed.toDomain()
            feedDao.insert(feed.toEntity())
            Result.success(feed)
        } catch (e: Exception) {
            Result.failure(StorageError("Failed to add feed", e))
        }
    }
}
```

## Dependency Rules

### Allowed Dependencies

```
App Layer ──────> Domain Layer
                      ↑
                      │ implements
Infra Layer ─────────┘
```

1. **App → Domain**: App layer depends on Domain interfaces
2. **Infra → Domain**: Infra layer implements Domain interfaces
3. **Domain → Nothing**: Domain has no external dependencies

### Forbidden Dependencies

- ❌ Domain → App
- ❌ Domain → Infra
- ❌ Infra → App
- ❌ App → Infra (direct access)
- ❌ Circular dependencies between any layers

## Dependency Injection with Hilt

Hilt is used to wire dependencies and enforce the architecture:

```kotlin
// Infra Layer - Hilt Module
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    
    @Binds
    @Singleton
    abstract fun bindFeedRepository(
        impl: FeedRepositoryImpl
    ): FeedRepository // Binds implementation to interface
}
```

## Data Flow

### Read Operation (e.g., Load Feeds)

```
User Action
    ↓
UI Component (Compose)
    ↓
ViewModel
    ↓
Use Case (Domain)
    ↓
Repository Interface (Domain)
    ↓
Repository Implementation (Infra)
    ↓
Room DAO (Infra)
    ↓
SQLite Database
```

### Write Operation (e.g., Add Feed)

```
User Input
    ↓
UI Component (Compose)
    ↓
ViewModel
    ↓
Use Case (Domain)
    ↓
Repository Interface (Domain)
    ↓
Repository Implementation (Infra)
    ↓
RSS Parser (Infra) → Network API
    ↓
Room DAO (Infra) → Database
```

## Contract-First Design

All cross-layer interactions are defined through **interfaces** in the Domain layer:

1. **Define Interface** (Domain Layer)
   ```kotlin
   interface FeedRepository {
       suspend fun addFeed(url: String): Result<Feed>
   }
   ```

2. **Implement Interface** (Infra Layer)
   ```kotlin
   class FeedRepositoryImpl : FeedRepository {
       override suspend fun addFeed(url: String): Result<Feed> { ... }
   }
   ```

3. **Consume Interface** (App Layer)
   ```kotlin
   class FeedListViewModel(
       private val repository: FeedRepository // Interface, not implementation
   ) : ViewModel()
   ```

## Error Handling

Errors are defined in the Domain layer and propagated through `Result<T>`:

```kotlin
// Domain Layer - Error Types
sealed class RssReaderError : Exception()
data class NetworkError(override val message: String) : RssReaderError()
data class ParseError(override val message: String) : RssReaderError()
data class StorageError(override val message: String) : RssReaderError()

// Usage
suspend fun addFeed(url: String): Result<Feed> {
    return try {
        // Implementation
        Result.success(feed)
    } catch (e: Exception) {
        Result.failure(NetworkError("Failed to fetch feed"))
    }
}
```

## Testing Strategy

### Domain Layer Tests
- **Unit tests** for use cases and business logic
- **Property-based tests** (Kotest) for correctness properties
- No mocking required (pure Kotlin)

### Infra Layer Tests
- **Integration tests** for repository implementations
- **Unit tests** for parsers and mappers
- Use in-memory Room database for testing

### App Layer Tests
- **Unit tests** for ViewModels
- Use fake/mock repositories
- Test UI state transitions with Turbine

## Benefits of This Architecture

1. **Testability**: Each layer can be tested independently
2. **Maintainability**: Clear separation of concerns
3. **Flexibility**: Easy to swap implementations (e.g., change database)
4. **Scalability**: New features follow established patterns
5. **Framework Independence**: Domain logic is not tied to Android
6. **Compile-Time Safety**: Dependency rules enforced by module structure

## Architecture Validation

To ensure the architecture is maintained:

1. **Dependency Direction Checks**: Gradle tasks verify no reverse dependencies
2. **Circular Dependency Detection**: Build fails on circular dependencies
3. **Code Reviews**: Enforce layer boundaries
4. **Static Analysis**: Detekt rules for architecture violations

## Next Steps

After establishing this architecture foundation:

1. ✅ Define domain entities and interfaces (Task 2)
2. ✅ Implement use cases (Task 3)
3. ✅ Implement infrastructure layer (Tasks 5-7)
4. ✅ Implement app layer UI (Tasks 10-11)
5. ✅ Add comprehensive tests (Throughout)

---

**Remember**: The architecture is a living document. As the project evolves, this documentation should be updated to reflect any architectural decisions or changes.
