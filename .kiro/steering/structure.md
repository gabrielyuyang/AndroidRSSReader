# Project Structure

```
app/src/main/java/com/example/rssreader/
├── app/                    # Presentation layer (UI, ViewModels, Navigation)
│   ├── navigation/         # NavGraph and Screen definitions
│   ├── ui/                 # Compose screens and dialogs
│   │   └── theme/          # Material 3 theme
│   ├── util/               # Error handling utilities
│   └── viewmodel/          # ViewModels with UI state
├── domain/                 # Business logic layer (pure Kotlin)
│   ├── error/              # Sealed error classes
│   ├── model/              # Domain entities (Article, Feed)
│   ├── parser/             # RSS parsing interfaces
│   ├── repository/         # Repository interfaces
│   └── usecase/            # Use case classes
└── infra/                  # Data layer implementations
    ├── database/           # Room DB, DAOs, entities
    ├── di/                 # Hilt modules
    ├── mapper/             # Entity <-> Domain mappers
    └── repository/         # Repository implementations
```

## Layer Dependencies

- **Domain** depends on nothing (pure Kotlin)
- **App** depends on Domain
- **Infra** depends on Domain (and Android framework)

## Key Patterns

- **Result<T>** for all repository/use case returns
- **Sealed classes** for UI state and errors
- **Data classes** for entities
- **Extension functions** for mapping
- **@HiltViewModel** for ViewModel injection
- **StateFlow** for reactive UI state