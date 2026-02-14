# Android RSS Reader

An Android RSS reader application built with modern Android development practices.

## Architecture

This project follows a three-layer architecture pattern:

### 1. Domain Layer (`domain/`)
- **Pure Kotlin** - No Android framework dependencies
- Contains core business logic and entities
- Defines interfaces (contracts) for repositories and parsers
- Includes:
  - `model/` - Domain entities (Feed, Article)
  - `repository/` - Repository interface contracts
  - `usecase/` - Business logic use cases
  - `error/` - Domain error types
  - `parser/` - RSS parser interface

### 2. App Layer (`app/`)
- **UI and Presentation** - Depends on Domain Layer
- Jetpack Compose UI components
- ViewModels for state management
- Includes:
  - `ui/` - Compose UI components
  - `viewmodel/` - ViewModels
  - `navigation/` - Navigation configuration

### 3. Infra Layer (`infra/`)
- **Implementation Details** - Implements Domain Layer interfaces
- Data persistence, network, and parsing implementations
- Includes:
  - `database/` - Room database implementation
  - `network/` - Retrofit network layer
  - `parser/` - RSS parser implementation
  - `repository/` - Repository implementations
  - `mapper/` - Entity-to-domain mappers
  - `di/` - Hilt dependency injection modules

## Dependency Rules

1. **App Layer** → depends on → **Domain Layer**
2. **Infra Layer** → implements → **Domain Layer** interfaces
3. **Domain Layer** → NO dependencies on Android framework
4. **NO circular dependencies** between layers

## Tech Stack

- **Language**: Kotlin
- **Target**: Android API 36 (Android 16.0)
- **Dependency Injection**: Hilt
- **Database**: Room
- **Network**: Retrofit + OkHttp
- **RSS Parsing**: Rome Tools
- **UI**: Jetpack Compose
- **Async**: Kotlin Coroutines + Flow
- **Testing**: JUnit 5, Kotest (Property-based testing), MockK, Turbine

## Build Configuration

- **Gradle**: Kotlin DSL
- **Kotlin Version**: 2.1.0
- **Compose Compiler**: 1.5.15
- **Min SDK**: 26
- **Target SDK**: 36
- **Compile SDK**: 36

## Getting Started

### Prerequisites
- Android Studio Ladybug or later
- JDK 17 or later
- Android SDK with API 36

### Build
```bash
./gradlew build
```

### Run Tests
```bash
./gradlew test
```

### Install
```bash
./gradlew installDebug
```

## Project Structure

```
app/
├── src/
│   ├── main/
│   │   ├── java/com/example/rssreader/
│   │   │   ├── domain/          # Domain Layer (Pure Kotlin)
│   │   │   │   ├── model/       # Entities
│   │   │   │   ├── repository/  # Repository interfaces
│   │   │   │   ├── usecase/     # Use cases
│   │   │   │   ├── error/       # Error types
│   │   │   │   └── parser/      # Parser interface
│   │   │   ├── app/             # App Layer (UI)
│   │   │   │   ├── ui/          # Compose components
│   │   │   │   ├── viewmodel/   # ViewModels
│   │   │   │   └── navigation/  # Navigation
│   │   │   └── infra/           # Infra Layer (Implementation)
│   │   │       ├── database/    # Room
│   │   │       ├── network/     # Retrofit
│   │   │       ├── parser/      # RSS parser impl
│   │   │       ├── repository/  # Repository impl
│   │   │       ├── mapper/      # Mappers
│   │   │       └── di/          # Hilt modules
│   │   ├── AndroidManifest.xml
│   │   └── res/
│   └── test/                    # Unit tests
└── build.gradle.kts
```

## Development Phases

### Phase 1: Architecture Anchoring (Current)
- Establish three-layer architecture
- Define core interfaces and contracts
- Set up dependency injection
- Create domain models and error types

### Phase 2: Vertical Slice
- Implement one end-to-end feature
- Validate architecture decisions

### Phase 3: Architecture Regression
- Expand features
- Refine and optimize

## License

Copyright © 2024
