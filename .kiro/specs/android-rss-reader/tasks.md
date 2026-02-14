# 实施计划: Android RSS阅读器

## 概述

本实施计划将Android RSS阅读器的设计转换为可执行的编码任务。采用增量开发方式，每个任务都建立在前一个任务的基础上，确保代码始终处于可集成状态。

本阶段重点是**架构锚定**，建立系统的核心架构骨架、接口契约和领域模型，为后续的纵向切片和架构回归阶段奠定基础。

## 任务列表

- [x] 1. 建立项目结构和核心模块
  - 创建三层架构的模块结构（domain、app、infra）
  - 配置Gradle构建脚本和依赖管理
  - 设置Hilt依赖注入框架
  - 配置Kotlin和Android编译选项
  - _需求: 8.1, 9.1, 9.2, 9.3_

- [x] 2. 实现Domain层核心组件
  - [x] 2.1 定义领域实体和数据模型
    - 创建Feed实体类
    - 创建Article实体类
    - 创建FeedWithArticles聚合类
    - 创建ParsedFeed和ParsedArticle数据类
    - _需求: 8.2_
  
  - [x] 2.2 定义错误类型层次结构
    - 创建RssReaderError基类
    - 创建NetworkError、ParseError、StorageError错误类
    - 创建业务逻辑错误类（DuplicateFeedError、InvalidUrlError等）
    - _需求: 10.6_
  
  - [x] 2.3 定义仓储接口契约
    - 创建FeedRepository接口
    - 创建ArticleRepository接口
    - 创建CacheRepository接口
    - 所有接口方法使用Result<T>封装返回值
    - _需求: 8.8, 1.1, 1.2, 1.3, 3.1, 3.2, 5.1, 6.1, 7.1_
  
  - [x] 2.4 定义RSS解析器接口
    - 创建RssParser接口
    - 定义parse和parseXml方法签名
    - _需求: 2.1, 2.2, 2.6_
  
  - [x] 2.5 编写Domain层实体的属性测试
    - **属性 1: 订阅源添加往返一致性**
    - **验证需求: 1.1, 1.5**

- [x] 3. 实现核心用例（Use Cases）
  - [x] 3.1 实现AddFeedUseCase
    - 实现URL验证逻辑
    - 实现重复订阅源检查
    - 调用FeedRepository添加订阅源
    - _需求: 1.1, 1.4_
  
  - [x] 3.2 实现RefreshFeedUseCase
    - 调用FeedRepository刷新订阅源
    - 调用CacheRepository缓存文章内容
    - _需求: 2.1, 5.1_
  
  - [x] 3.3 实现SearchArticlesUseCase
    - 处理空查询情况
    - 调用ArticleRepository搜索文章
    - _需求: 7.1, 7.4_
  
  - [x] 3.4 编写用例的属性测试
    - **属性 4: 重复订阅源拒绝**
    - **验证需求: 1.4**
    - **属性 28: 无效URL返回格式错误**
    - **验证需求: 10.4**

- [x] 4. 检查点 - 确保Domain层完整且可测试
  - 确保所有接口和实体定义完整
  - 确保所有测试通过
  - 如有问题请询问用户

- [x] 5. 实现Infra层 - 数据库
  - [x] 5.1 创建Room数据库实体
    - 创建FeedEntity和ArticleEntity
    - 定义表结构、主键和外键关系
    - 添加必要的索引
    - _需求: 1.5, 2.3_
  
  - [x] 5.2 创建Room DAO接口
    - 创建FeedDao（insert、delete、update、getById、getAll）
    - 创建ArticleDao（insertAll、getById、getByFeedId、getAll、markAsRead、toggleFavorite、getFavorites、search）
    - _需求: 1.1, 1.2, 1.3, 3.1, 3.2, 6.1, 6.3, 7.1_
  
  - [x] 5.3 创建AppDatabase类
    - 定义数据库版本和实体列表
    - 提供DAO访问方法
    - _需求: 9.5_
  
  - [x] 5.4 创建实体映射器（Mappers）
    - 实现FeedEntity与Feed之间的转换
    - 实现ArticleEntity与Article之间的转换
    - 实现ParsedArticle到Article的转换
    - _需求: 1.1, 2.3_
  
  - [x] 5.5 编写数据库层的集成测试
    - 使用Room in-memory数据库
    - 测试CRUD操作
    - 测试外键级联删除
    - _需求: 1.2_

- [x] 6. 实现Infra层 - 网络和解析
  - [x] 6.1 配置Retrofit网络层
    - 创建RssApiService接口
    - 配置OkHttpClient（超时设置）
    - 创建Retrofit实例
    - 使用Hilt提供依赖注入
    - _需求: 9.4, 2.1_
  
  - [x] 6.2 实现RSS解析器
    - 创建RomeRssParser类实现RssParser接口
    - 实现parse方法（从URL获取并解析）
    - 实现parseXml方法（解析XML字符串）
    - 支持RSS 2.0和Atom 1.0格式
    - 处理解析异常并转换为ParseError
    - _需求: 2.2, 2.5, 2.6, 9.6_
  
  - [x] 6.3 编写RSS解析器的属性测试
    - **属性 5: RSS解析提取完整信息**
    - **验证需求: 2.2, 2.6**
    - **属性 8: 无效XML返回解析错误**
    - **验证需求: 2.5**
  
  - [x] 6.4 编写RSS解析器的单元测试
    - 测试有效RSS 2.0 XML解析
    - 测试有效Atom 1.0 XML解析
    - 测试无效XML错误处理
    - 使用MockWebServer模拟网络响应
    - _需求: 2.2, 2.5, 2.6_

- [x] 7. 实现Infra层 - 仓储实现
  - [x] 7.1 实现FeedRepositoryImpl
    - 实现addFeed方法（解析RSS并保存订阅源和文章）
    - 实现deleteFeed方法
    - 实现updateFeed方法
    - 实现getFeed和getAllFeeds方法
    - 实现refreshFeed方法
    - 所有异常转换为适当的RssReaderError
    - _需求: 1.1, 1.2, 1.3, 2.1, 2.3, 2.4_
  
  - [x] 7.2 实现ArticleRepositoryImpl
    - 实现getArticle和getArticlesByFeed方法
    - 实现getAllArticles方法（支持分页）
    - 实现markAsRead和toggleFavorite方法
    - 实现getFavoriteArticles方法
    - 实现searchArticles方法
    - 所有异常转换为StorageError
    - _需求: 3.1, 3.2, 3.4, 6.1, 6.2, 6.3, 6.4, 7.1, 7.2_
  
  - [x] 7.3 实现CacheRepositoryImpl
    - 实现cacheArticleContent方法（写入文件）
    - 实现getCachedContent方法（读取文件）
    - 实现clearOldCache方法（按修改时间删除旧文件）
    - 实现getCacheSize方法
    - _需求: 5.1, 5.2, 5.3, 5.4_
  
  - [x] 7.4 编写仓储实现的属性测试
    - **属性 1: 订阅源添加往返一致性**
    - **验证需求: 1.1, 1.5**
    - **属性 2: 订阅源删除级联清理**
    - **验证需求: 1.2**
    - **属性 6: 解析后数据持久化**
    - **验证需求: 2.3**
    - **属性 16: 文章内容缓存往返一致性**
    - **验证需求: 5.1, 5.4**
  
  - [x] 7.5 编写仓储实现的单元测试
    - 测试网络错误处理
    - 测试数据库错误处理
    - 测试边界情况（空列表、不存在的ID）
    - _需求: 2.4, 10.1, 10.3_

- [x] 8. 配置Hilt依赖注入模块
  - [x] 8.1 创建DatabaseModule
    - 提供AppDatabase单例
    - 提供FeedDao和ArticleDao
    - _需求: 9.3_
  
  - [x] 8.2 创建NetworkModule
    - 提供OkHttpClient单例
    - 提供Retrofit单例
    - 提供RssApiService
    - _需求: 9.3_
  
  - [x] 8.3 创建RepositoryModule
    - 绑定FeedRepository到FeedRepositoryImpl
    - 绑定ArticleRepository到ArticleRepositoryImpl
    - 绑定CacheRepository到CacheRepositoryImpl
    - 绑定RssParser到RomeRssParser
    - _需求: 9.3_

- [x] 9. 检查点 - 确保Infra层完整且可测试
  - 确保所有仓储实现完整
  - 确保所有测试通过
  - 确保依赖注入配置正确
  - 如有问题请询问用户

- [x] 10. 实现App层 - ViewModels
  - [x] 10.1 实现FeedListViewModel
    - 定义FeedListUiState密封类
    - 实现loadFeeds方法
    - 实现refreshFeed方法
    - 实现deleteFeed方法
    - 使用StateFlow管理UI状态
    - _需求: 1.1, 1.2, 2.1_
  
  - [x] 10.2 实现ArticleListViewModel
    - 定义ArticleListUiState密封类
    - 实现loadArticles方法（支持按订阅源过滤）
    - 实现search方法
    - 实现markAsRead和toggleFavorite方法
    - 使用StateFlow管理UI状态和搜索查询
    - _需求: 3.1, 3.2, 4.3, 6.1, 6.4, 7.1, 7.5_
  
  - [x] 10.3 实现ArticleDetailViewModel
    - 定义ArticleDetailUiState密封类
    - 实现loadArticle方法
    - 自动标记文章为已读
    - 实现toggleFavorite方法
    - _需求: 4.1, 4.2, 4.3, 6.1_
  
  - [x] 10.4 编写ViewModel的单元测试
    - 使用Fake仓储实现
    - 使用Turbine测试StateFlow
    - 测试UI状态转换
    - 测试错误处理
    - _需求: 10.1, 10.2, 10.3_

- [x] 11. 实现App层 - 基础UI组件（Compose）
  - [x] 11.1 创建FeedListScreen
    - 显示订阅源列表
    - 支持下拉刷新
    - 支持删除订阅源
    - 显示加载和错误状态
    - _需求: 1.2, 2.1_
  
  - [x] 11.2 创建ArticleListScreen
    - 显示文章列表（支持按订阅源过滤）
    - 显示文章标题、来源、发布时间和阅读状态
    - 支持搜索功能（实时搜索）
    - 支持分页加载
    - 显示收藏和阅读状态图标
    - _需求: 3.1, 3.2, 3.3, 3.4, 3.5, 6.5, 7.1, 7.3, 7.5_
  
  - [x] 11.3 创建ArticleDetailScreen
    - 显示文章标题、作者、发布时间和正文
    - 支持富文本显示（HTML渲染）
    - 支持点击链接打开浏览器
    - 显示收藏按钮
    - _需求: 4.1, 4.2, 4.4, 4.5, 6.1_
  
  - [x] 11.4 创建AddFeedDialog
    - 输入订阅源URL
    - 验证URL格式
    - 显示添加进度和错误提示
    - _需求: 1.1, 1.4, 10.1, 10.4_
  
  - [x] 11.5 实现导航和路由
    - 配置Compose Navigation
    - 定义导航路由
    - 实现屏幕间导航
    - _需求: 4.1_

- [x] 12. 实现错误处理和用户提示
  - [x] 12.1 创建错误消息映射器
    - 将RssReaderError转换为用户友好的消息
    - 支持多语言（中文和英文）
    - _需求: 10.1, 10.2, 10.3, 10.4_
  
  - [x] 12.2 实现Toast和Snackbar提示
    - 显示网络错误提示和重试选项
    - 显示解析错误提示
    - 显示存储错误提示
    - 显示URL格式错误提示
    - _需求: 10.1, 10.2, 10.3, 10.4_

- [x] 13. 配置测试数据生成器
  - [x] 13.1 创建Kotest Arb生成器
    - 创建validRssUrl生成器
    - 创建feed生成器
    - 创建article生成器
    - 创建validRssXml生成器
    - 创建invalidXml生成器
    - _需求: 所有属性测试_
  
  - [x] 13.2 编写生成器的验证测试
    - 验证生成的数据符合约束
    - 验证生成的XML格式正确
    - _需求: 所有属性测试_

- [x] 14. 实现架构护栏自动化检查
  - [x] 14.1 配置依赖方向检查
    - 创建Gradle任务检查Domain层不依赖Android框架
    - 创建Gradle任务检查Infra层不依赖App层
    - _需求: 8.5, 8.6_
  
  - [x] 14.2 配置循环依赖检测
    - 启用Gradle循环依赖检测
    - 在构建时自动检查
    - _需求: 8.7_
  
  - [x] 14.3 配置代码规范检查
    - 配置Detekt静态分析
    - 定义代码复杂度阈值
    - 定义命名规范
    - _需求: 9.1_
  
  - [x] 14.4 创建提交前检查脚本
    - 运行依赖检查
    - 运行代码规范检查
    - 运行单元测试
    - _需求: 8.5, 8.6, 8.7_

- [x] 15. 最终检查点 - 确保所有测试通过
  - 运行所有单元测试
  - 运行所有属性测试（100次迭代）
  - 运行所有集成测试
  - 验证代码覆盖率达标（Domain > 90%, Infra > 80%, App > 70%）
  - 验证架构护栏检查通过
  - 如有问题请询问用户

- [x] 16. 创建架构文档和交付物
  - [x] 16.1 生成模块依赖图
    - 使用Gradle任务生成依赖关系图
    - 验证依赖方向正确
    - _需求: 8.1_
  
  - [x] 16.2 文档化核心接口契约
    - 整理所有仓储接口文档
    - 整理所有用例文档
    - 记录接口版本
    - _需求: 8.8_
  
  - [x] 16.3 创建架构快照文档
    - 记录当前架构状态
    - 记录技术栈选型
    - 记录架构决策理由
    - _需求: 8.1, 9.1-9.8_

## 注意事项

- 标记为 `*` 的子任务是可选的测试任务，可以跳过以加快MVP开发
- 每个任务都引用了具体的需求编号，确保可追溯性
- 检查点任务确保增量验证，及时发现问题
- 属性测试使用Kotest框架，每个测试最少运行100次迭代
- 单元测试使用JUnit 5和MockK框架
- 所有测试都应该标记对应的设计属性编号

## 测试标记示例

```kotlin
// Feature: android-rss-reader, Property 1: 订阅源添加往返一致性
@Test
fun `feed addition round trip consistency`() = runTest {
    checkAll(100, Arb.validRssUrl()) { url ->
        // 测试实现
    }
}
```

## 第一阶段完成标准

完成以上所有任务后，第一阶段（架构锚定）即告完成，交付物包括：

1. ✅ 三层架构骨架（Domain / App / Infra）
2. ✅ 核心接口契约（所有Repository和Parser接口）
3. ✅ 模块依赖图（无循环依赖）
4. ✅ 领域模型（Feed、Article实体和错误类型）
5. ✅ Prompt资产（requirements.md、design.md、tasks.md）
6. ✅ 架构护栏（自动化检查脚本）

完成后可以进入第二阶段（纵向切片），选择一个端到端功能进行完整实现和验证。
