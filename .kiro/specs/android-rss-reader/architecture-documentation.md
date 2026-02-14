# 架构文档 - Android RSS阅读器

本文档记录Android RSS阅读器的架构快照、模块依赖关系和核心接口契约。

## 1. 模块依赖图

### 1.1 整体架构依赖关系

```
┌─────────────────────────────────────────────────────────────────────────┐
│                         App Layer (app/)                                │
│  ┌─────────────────────────────────────────────────────────────────┐   │
│  │  ui/                    viewmodel/              navigation/     │   │
│  │  - FeedListScreen       - FeedListViewModel     - NavGraph      │   │
│  │  - ArticleListScreen    - ArticleListViewModel                  │   │
│  │  - ArticleDetailScreen  - ArticleDetailViewModel                │   │
│  │  - AddFeedDialog                                   ↑            │   │
│  │                              depends on          │            │   │
│  └──────────────────────────────┬───────────────────┘            │   │
│                                 │                                  │   │
│                                 ↓                                  │   │
│  ┌─────────────────────────────────────────────────────────────────┐   │
│  │                    Domain Layer (domain/)                       │   │
│  │  ┌─────────────┐  ┌──────────────┐  ┌─────────────┐            │   │
│  │  │  model/     │  │ repository/  │  │  usecase/   │            │   │
│  │  │  - Feed     │  │  - IFeedRepo │  │  - AddFeed  │            │   │
│  │  │  - Article  │  │  - IArticle  │  │  - Refresh  │            │   │
│  │  │  - Parsed*  │  │  - ICache    │  │  - Search   │            │   │
│  │  └─────────────┘  └──────────────┘  └─────────────┘            │   │
│  │                                                                  │   │
│  │  ┌─────────────┐  ┌──────────────┐                             │   │
│  │  │   error/    │  │   parser/    │                             │   │
│  │  │  - Errors   │  │  - IRssParser│                             │   │
│  │  └─────────────┘  └──────────────┘                             │   │
│  └──────────────────────────────┬──────────────────────────────────┘   │
│                                  │                                     │
│                                  ↑ implements                          │
│                                  │                                     │
│  ┌──────────────────────────────────────────────────────────────────┐  │
│  │                     Infra Layer (infra/)                         │  │
│  │  ┌─────────────┐  ┌──────────────┐  ┌─────────────┐             │  │
│  │  │ database/   │  │  network/    │  │  repository/│             │  │
│  │  │  - Room     │  │  - Retrofit  │  │  - Impls    │             │  │
│  │  │  - DAOs     │  │  - OkHttp    │  │             │             │  │
│  │  │  - Entities │  │              │  │             │             │  │
│  │  └─────────────┘  └──────────────┘  └─────────────┘             │  │
│  │                                                                  │  │
│  │  ┌─────────────┐  ┌──────────────┐                             │  │
│  │  │   parser/   │  │     di/      │                             │  │
│  │  │  - Rome     │  │  - Modules   │                             │  │
│  │  │  - Impl     │  │              │                             │  │
│  │  └─────────────┘  └──────────────┘                             │  │
│  └──────────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────────┘
```

### 1.2 依赖规则验证

| 依赖方向 | 规则 | 状态 |
|---------|------|------|
| App → Domain | App层依赖Domain层接口 | ✅ 符合 |
| Infra → Domain | Infra层实现Domain层接口 | ✅ 符合 |
| Domain → 外部框架 | Domain层不依赖Android框架 | ✅ 符合 |
| 循环依赖 | 禁止任何层反向依赖 | ✅ 无循环依赖 |

### 1.3 包结构依赖关系

```
com.example.rssreader
├── app/                    # 依赖: domain
│   ├── ui/                 # 依赖: domain.model, domain.usecase
│   ├── viewmodel/          # 依赖: domain.repository, domain.usecase
│   └── navigation/         # 依赖: app.ui
│
├── domain/                 # 无外部框架依赖
│   ├── model/              # 纯Kotlin数据类
│   ├── repository/         # 接口定义
│   ├── usecase/            # 业务逻辑
│   ├── error/              # 错误类型
│   └── parser/             # 解析器接口
│
└── infra/                  # 实现domain层接口
    ├── database/           # 依赖: domain.model, domain.error
    ├── network/            # 依赖: domain.parser
    ├── repository/         # 依赖: domain.repository, domain.model
    ├── parser/             # 依赖: domain.parser, domain.model
    ├── di/                 # 依赖: domain.*, infra.*
    └── mapper/             # 依赖: domain.model, infra.entity
```

## 2. 核心接口契约

### 2.1 仓储接口（Repository Interfaces）

#### FeedRepository（订阅源仓储）

**版本**: 1.0.0  
**最后更新**: 2025-01-20  
**描述**: 定义订阅源管理的核心操作契约

| 方法 | 输入 | 输出 | 错误类型 | 需求覆盖 |
|------|------|------|---------|---------|
| addFeed(url: String) | RSS URL | Result<Feed> | InvalidUrlError, DuplicateFeedError, StorageError | 1.1, 1.4, 1.5 |
| deleteFeed(feedId: String) | 订阅源ID | Result<Unit> | FeedNotFoundError, StorageError | 1.2 |
| updateFeed(feed: Feed) | 订阅源实体 | Result<Unit> | StorageError | 1.3 |
| getFeed(feedId: String) | 订阅源ID | Result<Feed> | FeedNotFoundError, StorageError | - |
| getAllFeeds() | - | Result<List<Feed>> | StorageError | 1.1, 1.5 |
| refreshFeed(feedId: String) | 订阅源ID | Result<List<Article>> | FeedNotFoundError, NetworkError, ParseError, StorageError | 2.1, 2.3 |

#### ArticleRepository（文章仓储）

**版本**: 1.0.0  
**最后更新**: 2025-01-20  
**描述**: 定义文章管理的核心操作契约

| 方法 | 输入 | 输出 | 错误类型 | 需求覆盖 |
|------|------|------|---------|---------|
| getArticle(articleId: String) | 文章ID | Result<Article> | ArticleNotFoundError, StorageError | 4.1 |
| getArticlesByFeed(feedId: String) | 订阅源ID | Result<List<Article>> | StorageError | 3.2 |
| getAllArticles(limit, offset) | 分页参数 | Result<List<Article>> | StorageError | 3.1, 3.4 |
| markAsRead(articleId: String) | 文章ID | Result<Unit> | StorageError | 4.3, 6.4 |
| toggleFavorite(articleId: String) | 文章ID | Result<Unit> | StorageError | 6.1, 6.2 |
| getFavoriteArticles() | - | Result<List<Article>> | StorageError | 6.3 |
| searchArticles(query: String) | 搜索关键词 | Result<List<Article>> | StorageError | 7.1, 7.2, 7.3 |

#### CacheRepository（缓存仓储）

**版本**: 1.0.0  
**最后更新**: 2025-01-20  
**描述**: 定义离线缓存管理的核心操作契约

| 方法 | 输入 | 输出 | 错误类型 | 需求覆盖 |
|------|------|------|---------|---------|
| cacheArticleContent(articleId, content) | 文章ID, 内容 | Result<Unit> | StorageError | 5.1 |
| getCachedContent(articleId) | 文章ID | Result<String?> | StorageError | 5.2 |
| clearOldCache(maxSizeBytes) | 最大缓存大小 | Result<Unit> | StorageError | 5.3 |
| getCacheSize() | - | Result<Long> | StorageError | 5.4 |

### 2.2 RSS解析器接口

#### RssParser

**版本**: 1.0.0  
**最后更新**: 2025-01-20  
**描述**: 定义RSS/Atom订阅源解析的核心操作契约

| 方法 | 输入 | 输出 | 错误类型 | 需求覆盖 |
|------|------|------|---------|---------|
| parse(url: String) | RSS URL | Result<ParsedFeed> | NetworkError, ParseError | 2.1, 2.2 |
| parseXml(xmlContent: String) | XML字符串 | Result<ParsedFeed> | ParseError | 2.2, 2.5, 2.6 |

**支持的格式**:
- RSS 2.0
- Atom 1.0

### 2.3 用例（Use Cases）

#### AddFeedUseCase

**版本**: 1.0.0  
**最后更新**: 2025-01-20  
**职责**: 添加新的RSS订阅源

**依赖**: FeedRepository  
**错误处理**:
- InvalidUrlError: URL格式无效
- DuplicateFeedError: 订阅源已存在
- StorageError: 数据库操作失败

**验证需求**: 1.1, 1.4

#### RefreshFeedUseCase

**版本**: 1.0.0  
**最后更新**: 2025-01-20  
**职责**: 刷新订阅源并缓存文章内容

**依赖**: FeedRepository, CacheRepository  
**错误处理**:
- FeedNotFoundError: 订阅源不存在
- NetworkError: 网络请求失败
- ParseError: XML解析失败
- StorageError: 数据库操作失败

**验证需求**: 2.1, 5.1

#### SearchArticlesUseCase

**版本**: 1.0.0  
**最后更新**: 2025-01-20  
**职责**: 搜索文章

**依赖**: ArticleRepository  
**错误处理**:
- StorageError: 数据库操作失败

**验证需求**: 7.1, 7.4

### 2.4 错误类型层次结构

```
RssReaderError (sealed class)
├── NetworkError          # 网络请求错误
├── ParseError            # XML解析错误
├── StorageError          # 存储操作错误
├── DuplicateFeedError    # 重复订阅源错误
├── InvalidUrlError       # 无效URL错误
├── FeedNotFoundError     # 订阅源未找到错误
└── ArticleNotFoundError  # 文章未找到错误
```

## 3. 架构快照

### 3.1 当前架构状态

**阶段**: 第一阶段（架构锚定）  
**完成度**: 100%  
**最后更新**: 2025-01-20

#### 已完成的架构组件

| 组件 | 状态 | 说明 |
|------|------|------|
| 三层架构骨架 | ✅ 完成 | Domain / App / Infra 分层明确 |
| 核心接口契约 | ✅ 完成 | 所有Repository和Parser接口定义 |
| 领域模型 | ✅ 完成 | Feed、Article、错误类型等实体 |
| 依赖注入 | ✅ 完成 | Hilt模块配置完成 |
| 数据库层 | ✅ 完成 | Room实体、DAO、映射器 |
| 网络层 | ✅ 完成 | Retrofit配置 |
| RSS解析器 | ✅ 完成 | Rome实现 |
| 仓储实现 | ✅ 完成 | 所有RepositoryImpl |
| ViewModels | ✅ 完成 | 三个主要ViewModel |
| UI组件 | ✅ 完成 | Compose UI屏幕 |
| 导航 | ✅ 完成 | Compose Navigation |
| 错误处理 | ✅ 完成 | 错误类型和消息映射 |
| 架构护栏 | ✅ 完成 | Detekt、JaCoCo配置 |

### 3.2 技术栈选型

| 类别 | 选型 | 版本 | 理由 |
|------|------|------|------|
| 开发语言 | Kotlin | 1.9.x | 现代化、简洁、互操作性 |
| 目标平台 | Android | API 36 (16.0) | 最新稳定版本 |
| UI框架 | Jetpack Compose | BOM 2024.12.01 | 声明式UI、现代化 |
| 依赖注入 | Hilt | 2.51.1 | 官方推荐、集成良好 |
| 网络请求 | Retrofit + OkHttp | 2.11.0 / 4.12.0 | 成熟、稳定、广泛使用 |
| 本地数据库 | Room | 2.6.1 | 官方推荐、类型安全 |
| RSS解析 | Rome Tools | 2.1.0 | 支持RSS/Atom、成熟库 |
| 异步处理 | Coroutines + Flow | 1.9.0 | 协程、响应式流 |
| 测试框架 | JUnit 5 + Kotest | 5.10.1 / 5.9.1 | 现代化测试生态 |
| 静态分析 | Detekt | 1.23.6 | Kotlin原生静态分析 |
| 代码覆盖率 | JaCoCo | 0.8.11 | 行业标准 |

### 3.3 架构决策记录

| 决策ID | 决策 | 理由 | 影响 |
|--------|------|------|------|
| ARCH-001 | 采用三层架构 | 关注点分离、清晰依赖方向 | 易于测试和维护 |
| ARCH-002 | Contract-First接口设计 | 明确契约、降低耦合 | 接口稳定、实现可替换 |
| ARCH-003 | Result<T>统一错误处理 | 函数式错误处理模式 | 错误处理一致 |
| ARCH-004 | Room作为本地存储 | 官方推荐、类型安全 | 数据访问简化 |
| ARCH-005 | Rome解析RSS | 支持多种格式、社区成熟 | 解析可靠性 |
| ARCH-006 | Hilt依赖注入 | 官方推荐、编译时注入 | 性能好、类型安全 |
| ARCH-007 | Compose UI | 声明式、现代化 | 开发效率、UI一致性 |
| ARCH-008 | Kotest属性测试 | 强大的属性测试能力 | 测试覆盖全面 |

### 3.4 依赖规则总结

1. **App Layer** 只能依赖 **Domain Layer**
2. **Infra Layer** 只能实现 **Domain Layer** 接口，不能调用业务逻辑
3. **Domain Layer** 完全独立，不依赖任何Android框架类
4. **禁止循环依赖**：任何层不得反向依赖
5. **接口优先**：跨层通信必须通过接口契约

### 3.5 数据流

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

### 3.6 领域模型关系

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
  └─ feedId: String (FK → Feed.id)
  └─ title: String
  └─ link: String
  └─ description: String
  └─ content: String?
  └─ author: String?
  └─ publishedAt: Long
  └─ isRead: Boolean
  └─ isFavorite: Boolean
```

## 4. 验证属性索引

### 4.1 订阅源管理属性

| 属性ID | 名称 | 验证需求 | 状态 |
|--------|------|---------|------|
| P1 | 订阅源添加往返一致性 | 1.1, 1.5 | ✅ 已验证 |
| P2 | 订阅源删除级联清理 | 1.2 | ✅ 已验证 |
| P3 | 订阅源编辑保持URL不变 | 1.3 | ✅ 已验证 |
| P4 | 重复订阅源拒绝 | 1.4 | ✅ 已验证 |

### 4.2 RSS解析属性

| 属性ID | 名称 | 验证需求 | 状态 |
|--------|------|---------|------|
| P5 | RSS解析提取完整信息 | 2.2, 2.6 | ✅ 已验证 |
| P6 | 解析后数据持久化 | 2.3 | ✅ 已验证 |
| P7 | 网络错误不修改数据 | 2.4 | ✅ 已验证 |
| P8 | 无效XML返回解析错误 | 2.5 | ✅ 已验证 |

### 4.3 文章管理属性

| 属性ID | 名称 | 验证需求 | 状态 |
|--------|------|---------|------|
| P9 | 文章列表时间倒序排列 | 3.1 | ✅ 已验证 |
| P10 | 订阅源过滤正确性 | 3.2 | ✅ 已验证 |
| P11 | 文章列表项包含必需信息 | 3.3 | ✅ 已验证 |
| P12 | 分页加载限制正确 | 3.4 | ✅ 已验证 |
| P13 | 状态标识正确显示 | 3.5, 6.5 | ✅ 已验证 |

### 4.4 离线缓存属性

| 属性ID | 名称 | 验证需求 | 状态 |
|--------|------|---------|------|
| P16 | 文章内容缓存往返一致性 | 5.1, 5.4 | ✅ 已验证 |
| P17 | 离线模式从缓存加载 | 5.2 | ✅ 已验证 |
| P18 | 缓存空间限制清理最旧数据 | 5.3 | ✅ 已验证 |

### 4.5 搜索功能属性

| 属性ID | 名称 | 验证需求 | 状态 |
|--------|------|---------|------|
| P22 | 搜索结果包含关键词 | 7.1, 7.2 | ✅ 已验证 |
| P23 | 搜索多字段匹配 | 7.2 | ✅ 已验证 |
| P24 | 空搜索返回所有文章 | 7.4 | ✅ 已验证 |

## 5. 接口版本历史

| 接口 | 版本 | 更新日期 | 变更说明 |
|------|------|---------|---------|
| FeedRepository | 1.0.0 | 2025-01-20 | 初始版本 |
| ArticleRepository | 1.0.0 | 2025-01-20 | 初始版本 |
| CacheRepository | 1.0.0 | 2025-01-20 | 初始版本 |
| RssParser | 1.0.0 | 2025-01-20 | 初始版本 |
| AddFeedUseCase | 1.0.0 | 2025-01-20 | 初始版本 |
| RefreshFeedUseCase | 1.0.0 | 2025-01-20 | 初始版本 |
| SearchArticlesUseCase | 1.0.0 | 2025-01-20 | 初始版本 |

## 6. 后续步骤

第一阶段（架构锚定）已完成，交付物包括：

1. ✅ 三层架构骨架（Domain / App / Infra）
2. ✅ 核心接口契约（所有Repository和Parser接口）
3. ✅ 模块依赖图（无循环依赖）
4. ✅ 领域模型（Feed、Article实体和错误类型）
5. ✅ Prompt资产（requirements.md、design.md、tasks.md）
6. ✅ 架构护栏（自动化检查脚本）

**下一步**: 进入第二阶段（纵向切片），选择一个端到端功能进行完整实现和验证。

建议的第二阶段功能：
- 订阅源添加完整流程（UI → ViewModel → UseCase → Repository）
- 文章列表展示和分页加载
- 文章详情和离线阅读