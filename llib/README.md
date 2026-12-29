# LLIB (LorMusic Library) v1.10.1

Официальная клиентская библиотека для безопасного подключения форков к серверам **LorMusic**.
Начиная с **1.10.1**, версия LLIB совпадает с версией **LorMusic**.

## Безопасность и ограничения
- **Только официальные функции LorMusic**: аккаунты, QR-вход, профили, закреплённые достижения, публичные плейлисты, новости и комментарии (включая ответы и редактирование), Lorraine AI, магазин эмодзи.
- **Никаких произвольных запросов**: сетевой транспорт `LlibTransport` закрыт (`internal`), базовый URL зашит внутри, публичные методы строго типизированы.
- **Серверная защита (`llib_guard.py`)**:
  - Авторизация каждого форка по индивидуальному ключу `llib_fk_...` (выдаётся в официальном LLIB Telegram-боте, до **3 форков** на один Telegram ID).
  - Строгий allowlist эндпоинтов — любые посторонние или админские маршруты возвращают `403`.
  - Санитизация JSON-полей — форк не может сохранять кастомные данные в профиле/настройках или подменять системный промпт Lorraine (`extra_system` и `system`-сообщения отбрасываются на сервере).
  - Rate limit: `60 запросов/мин` на ключ форка.

## Получение ключа форка
Откройте официального Telegram-бота LLIB:
- `/newfork` — создать новый форк (пошагово или `/newfork НазваниеФорка`), максимум **3 форка** на один Telegram аккаунт
- `/myforks` — список ваших форков и ключей
- `/rotate <id>` — перевыпустить ключ при утечке
- `/delfork <id>` — удалить форк и освободить слот

## Подключение в форк (Android / Gradle)

1. Положите `llib-1.10.1.aar` в папку `app/libs/`.
2. В `app/build.gradle.kts` добавьте:
```kotlin
dependencies {
    implementation(files("libs/llib-1.10.1.aar"))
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
val profile = LlibClient.auth.publicProfile("lorvance").getOrThrow() // работает по id, @username или public_id
LlibClient.auth.setPinnedAchievement(45).getOrThrow()
val playlists = LlibClient.playlists.list().getOrThrow()
LlibClient.news.editComment(commentId, "Обновлённый текст").getOrThrow()
val reply = LlibClient.lorraine.chat(
    messages = listOf(LlibChatMessage("user", "Посоветуй треки")),
    reasoningLevel = LlibReasoningLevel.MEDIUM
).getOrThrow()
```

## Что нового в LLIB 1.10.1
- Нумерация версий синхронизирована с LorMusic (`1.10.1`).
- Исправлен баг «Профиль не найден» (`GET /users/<id|username|public_id>` и `GET /users/search`, плюс серверная совместимость для форков на `1.0.0`).
- Добавлены новые методы серверной части 1.10.1: `auth.setPinnedAchievement`, `auth.recordCheckersWin`, `auth.createQrLogin` / `pollQrLogin` / `approveQrLogin`, `news.editComment`, ответы на комментарии (`replyToId`), а также поля `pinnedAchievementId`, `checkersWins` и корректный парсинг `fav_track`.
