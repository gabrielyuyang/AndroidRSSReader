# Tech Stack

## Build System
- **Gradle** 8.7.3 (Android Gradle Plugin 8.7.3)
- **Kotlin** 2.1.0
- **Java** 17 (Target), 21 (Build)

## UI
- **Jetpack Compose** with Material 3
- **Navigation Compose** for screen navigation
- **Hilt** for dependency injection

## Data Layer
- **Room** for local database
- **Retrofit** + **OkHttp** for network requests
- **ROME** for RSS parsing

## Architecture
- **Clean Architecture** with domain, app, and infra layers
- **MVVM** pattern with ViewModels
- **Result<T>** for error handling (sealed error classes)

## Testing
- **JUnit 5** + **Kotest** for property-based testing
- **MockK** for mocking
- **Turbine** for Flow testing
- **Robolectric** for Android unit tests
- **Detekt** for code style analysis
- **JaCoCo** for code coverage

## Common Commands

```bash
# Build
./gradlew assembleDebug

# Run tests
./gradlew testDebugUnitTest

# Run tests with coverage
./gradlew jacocoTestReport

# Run Detekt code style checks
./gradlew detekt

# Run architecture dependency checks
./gradlew checkArchitecture

# Run all checks
./gradlew checkArchitectureDependencies checkCodeStyle

# Clean build
./gradlew clean assembleDebug
```

## Architecture Guardrails

The project includes Gradle tasks to enforce architecture layering:
- `checkDomainLayerDependencies` - Ensures Domain layer doesn't depend on Android framework
- `checkInfraLayerDependencies` - Ensures Infra layer doesn't depend on App layer
- `checkArchitecture` - Runs all architecture checks
- `preCommitCheck` - Runs all checks before commit