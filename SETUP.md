# Android RSS Reader - 项目设置指南

## 前置要求

在运行此项目之前，请确保已安装以下软件：

### 1. Java Development Kit (JDK)
- **版本要求**: JDK 17 或更高版本
- **下载地址**: 
  - Oracle JDK: https://www.oracle.com/java/technologies/downloads/
  - OpenJDK: https://adoptium.net/
- **验证安装**: 
  ```bash
  java -version
  ```
  应该显示 Java 版本信息

### 2. Android SDK
- **推荐方式**: 通过 Android Studio 安装
- **Android Studio 下载**: https://developer.android.com/studio
- **最低 API 级别**: API 36 (Android 16.0)

### 3. Gradle (已包含 Wrapper)
- 项目已包含 Gradle Wrapper，无需单独安装
- Gradle 版本: 8.9

## 项目结构

```
android-rss-reader/
├── .kiro/                          # Kiro 配置和规范
│   └── specs/android-rss-reader/  # 项目规范文档
├── app/                            # Android 应用模块
│   └── src/main/java/com/example/rssreader/
│       ├── app/                    # App 层 (UI, ViewModels)
│       ├── domain/                 # Domain 层 (实体, 用例, 接口)
│       └── infra/                  # Infra 层 (数据库, 网络, 实现)
├── gradle/                         # Gradle wrapper 文件
│   └── wrapper/
│       ├── gradle-wrapper.jar      # Gradle wrapper JAR
│       └── gradle-wrapper.properties
├── gradlew                         # Gradle wrapper 脚本 (Linux/Mac)
├── gradlew.bat                     # Gradle wrapper 脚本 (Windows)
├── build.gradle.kts                # 项目级构建配置
├── settings.gradle.kts             # 项目设置
└── gradle.properties               # Gradle 属性配置
```

## 构建和运行

### 1. 首次构建

在项目根目录执行：

**Windows:**
```bash
.\gradlew.bat build
```

**Linux/Mac:**
```bash
./gradlew build
```

### 2. 运行测试

**运行所有测试:**
```bash
.\gradlew.bat test
```

**运行特定模块的测试:**
```bash
.\gradlew.bat :app:test
```

### 3. 安装到设备/模拟器

**调试版本:**
```bash
.\gradlew.bat installDebug
```

**运行应用:**
```bash
.\gradlew.bat :app:installDebug
adb shell am start -n com.example.rssreader/.MainActivity
```

### 4. 清理构建

```bash
.\gradlew.bat clean
```

## 常用 Gradle 命令

| 命令 | 说明 |
|------|------|
| `.\gradlew.bat tasks` | 列出所有可用任务 |
| `.\gradlew.bat build` | 构建项目 |
| `.\gradlew.bat test` | 运行单元测试 |
| `.\gradlew.bat connectedAndroidTest` | 运行设备测试 |
| `.\gradlew.bat assembleDebug` | 构建调试 APK |
| `.\gradlew.bat assembleRelease` | 构建发布 APK |
| `.\gradlew.bat lint` | 运行代码检查 |
| `.\gradlew.bat dependencies` | 查看依赖树 |

## 故障排除

### 问题 1: "java: command not found"
**解决方案**: 安装 JDK 并配置 JAVA_HOME 环境变量

**Windows:**
```
setx JAVA_HOME "C:\Program Files\Java\jdk-17"
setx PATH "%PATH%;%JAVA_HOME%\bin"
```

**Linux/Mac:**
```bash
export JAVA_HOME=/path/to/jdk-17
export PATH=$JAVA_HOME/bin:$PATH
```

### 问题 2: "SDK location not found"
**解决方案**: 创建 `local.properties` 文件并指定 Android SDK 路径

```properties
sdk.dir=C\:\\Users\\YourName\\AppData\\Local\\Android\\Sdk
```

或在 Linux/Mac:
```properties
sdk.dir=/Users/YourName/Library/Android/sdk
```

### 问题 3: Gradle 下载缓慢
**解决方案**: 配置国内镜像源

编辑 `build.gradle.kts`，在 repositories 中添加：
```kotlin
repositories {
    maven { url = uri("https://maven.aliyun.com/repository/public") }
    maven { url = uri("https://maven.aliyun.com/repository/google") }
    google()
    mavenCentral()
}
```

### 问题 4: 权限错误 (Linux/Mac)
**解决方案**: 给 gradlew 添加执行权限
```bash
chmod +x gradlew
```

## 开发环境推荐

### Android Studio
- **版本**: Android Studio Hedgehog (2023.1.1) 或更高
- **插件推荐**:
  - Kotlin
  - Android Jetpack Compose
  - Gradle

### VS Code (可选)
- **插件推荐**:
  - Kotlin Language
  - Android iOS Emulator
  - Gradle for Java

## 架构说明

本项目采用三层架构：

1. **Domain 层**: 核心业务逻辑，框架无关
   - 实体 (Feed, Article)
   - 仓储接口
   - 用例 (Use Cases)
   - 错误类型

2. **App 层**: UI 和用户交互
   - Jetpack Compose UI
   - ViewModels
   - 导航

3. **Infra 层**: 基础设施实现
   - Room 数据库
   - Retrofit 网络请求
   - RSS 解析器
   - 仓储实现

详细架构说明请参考 `ARCHITECTURE.md`

## 下一步

1. 安装 JDK 和 Android SDK
2. 运行 `.\gradlew.bat build` 验证环境
3. 在 Android Studio 中打开项目
4. 查看 `.kiro/specs/android-rss-reader/tasks.md` 了解开发进度
5. 阅读 `.kiro/specs/android-rss-reader/requirements.md` 了解需求
6. 阅读 `.kiro/specs/android-rss-reader/design.md` 了解设计

## 相关文档

- [需求文档](.kiro/specs/android-rss-reader/requirements.md)
- [设计文档](.kiro/specs/android-rss-reader/design.md)
- [任务列表](.kiro/specs/android-rss-reader/tasks.md)
- [架构说明](ARCHITECTURE.md)

## 联系和支持

如有问题，请查看项目文档或提交 Issue。
