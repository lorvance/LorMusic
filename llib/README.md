# LLIB (LorMusic Library) v1.10.2 TEST-1

Официальная клиентская библиотека для безопасного подключения форков к серверам **LorMusic**.
Версия LLIB синхронизирована с версией **LorMusic**.

## Безопасность и ограничения
- **Только официальные функции LorMusic**: аккаунты, QR-вход, профили (включая видео-аватары и 3-цветные ники), закреплённые достижения, публичные плейлисты, новости и комментарии (фото, голосовые сообщения, файлы, ответы, редактирование), Lorraine AI, магазин эмодзи.
- **Никаких произвольных запросов**: сетевой транспорт `LlibTransport` закрыт (`internal`), базовый URL зашит внутри, публичные методы строго типизированы.
- **Серверная защита (`llib_guard.py`)**:
  - Авторизация каждого форка по индивидуальному ключу `llib_fk_...` (выдаётся в Telegram-боте @lorforksbot, до **3 форков** на один Telegram ID).
  - Строгий allowlist эндпоинтов — любые посторонние или админские маршруты возвращают `403`.
  - Санитизация JSON-полей — форк не может сохранять кастомные данные в профиле/настройках или подменять системный промпт Lorraine (`extra_system` и `system`-сообщения отбрасываются на сервере).
  - Rate limit: `60 запросов/мин` на ключ форка.

## Получение ключа форка
Откройте Telegram-бота **@lorforksbot**:
- `/newfork` — создать новый форк (пошагово или `/newfork НазваниеФорка`), максимум **3 форка** на один Telegram аккаунт
- `/myforks` — список ваших форков и ключей
- `/rotate <id>` — перевыпустить ключ при утечке
- `/delfork <id>` — удалить форк и освободить слот

## Подключение в форк (Android / Gradle)

1. Положите `llib-1.10.2-TEST-1.aar` в папку `app/libs/`.
2. В `app/build.gradle.kts` добавьте:
```kotlin
dependencies {
    implementation(files("libs/llib-1.10.2-TEST-1.aar"))
}
```
3. Инициализируйте при старте приложения:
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
val profile = LlibClient.auth.publicProfile("lorvance").getOrThrow()

// 3-цветный ник и видео-аватар (при наличии разблокировки)
LlibClient.auth.updateProfile(
    nickColorStart = "#7BB5F9",
    nickColorMid = "#E879F9",
    nickColorEnd = "#F26B8A"
).getOrThrow()

// Голосовое сообщение и файл в комментариях к новостям
LlibClient.news.postComment(
    postId = postId,
    voiceBase64 = voiceB64,
    voiceDurationMs = 8500L
).getOrThrow()

LlibClient.news.postComment(
    postId = postId,
    fileBase64 = fileB64,
    fileName = "notes.txt"
).getOrThrow()
```

## Что нового в LLIB 1.10.2 TEST-1
- Поддержка голосовых сообщений (`voiceBase64`, `voiceDurationMs`, `voiceUrl`) и файлов (`fileBase64`, `fileName`, `fileUrl`, `fileSize`) в комментариях к новостям (с автоматическим fallback `"This message is not available in your version"` для старых версий).
- Поддержка 3-цветных градиентных ников (`nickColorMid`) в `LlibUser`, `LlibComment` и `auth.updateProfile`.
- Поддержка загрузки видео/GIF аватаров (`avatarBase64`, `avatarExt`) и баннеров (`bannerBase64`, `bannerExt`) в `auth.updateProfile`.
