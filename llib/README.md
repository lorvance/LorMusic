# LLIB (LorMusic Library) v1.0.0

Официальная клиентская библиотека для безопасного подключения форков к серверам **LorMusic**.

## Безопасность и ограничения
- **Только официальные функции LorMusic**: аккаунты, профили, публичные плейлисты, новости и комментарии, Lorraine AI, магазин эмодзи.
- **Никаких произвольных запросов**: сетевой транспорт `LlibTransport` закрыт (`internal`), базовый URL зашит внутри, публичные методы строго типизированы.
- **Серверная защита (`llib_guard.py`)**:
  - Авторизация каждого форка по индивидуальному ключу `llib_fk_...` (выдаётся автором LorMusic через Telegram-бота `/newfork` и может быть мгновенно отозван через `/banfork`).
  - Строгий allowlist эндпоинтов — любые посторонние или админские маршруты возвращают `403`.
  - Санитизация JSON-полей — форк не может сохранять кастомные данные в профиле/настройках или подменять системный промпт Lorraine (`extra_system` и `system`-сообщения отбрасываются на сервере).
  - Rate limit: `60 запросов/мин` на ключ форка.

## Подключение в форк (Android / Gradle)

1. Положите `llib-1.0.0.aar` в папку `app/libs/`.
2. В `app/build.gradle.kts` добавьте:
```kotlin
dependencies {
    implementation(files("libs/llib-1.0.0.aar"))
}
```
3. Инициализируйте при старте приложения (ключ `llib_fk_...` выдаёт автор LorMusic):
```kotlin
import com.lormusic.llib.LlibClient
import com.lormusic.llib.LlibChatMessage
import com.lormusic.llib.LlibReasoningLevel

LlibClient.init(
    forkKey = "llib_fk_ВАШ_КЛЮЧ_ФОРКА",
    forkName = "MyLorMusicFork"
)

// Пример использования (внутри coroutine):
val (token, user) = LlibClient.auth.loginEmail("user@example.com", "password").getOrThrow()
val playlists = LlibClient.playlists.list().getOrThrow()
val reply = LlibClient.lorraine.chat(
    messages = listOf(LlibChatMessage("user", "Посоветуй треки")),
    reasoningLevel = LlibReasoningLevel.MEDIUM
).getOrThrow()
```

## Управление ключами форков (для автора LorMusic)
В Telegram-боте LorMusic доступны команды:
- `/newfork НазваниеФорка` — создать и выдать новый ключ `llib_fk_...`
- `/forks` — список всех форков, статус и счётчик запросов
- `/banfork <id или имя>` — мгновенно заблокировать форк
- `/unbanfork <id или имя>` — разблокировать форк
