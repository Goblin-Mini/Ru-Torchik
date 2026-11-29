# Ру-Торчик

**Ру-Торчик** — Android TV-приложение на Java для просмотра каталога публичного Rutor. Оно предоставляет TV-интерфейс для поиска раздач, просмотра деталей, управления избранным и историей, а также интеграции с Android TV Home и TorrServe.

Приложение не использует закрытый API `mnogotv.de`, не содержит лицензирования, покупки, переноса лицензии или автообновления. Данные загружаются напрямую из публичного HTML Rutor.

## Возможности

- Категории: фильмы, сериалы, наше кино, телевидение, спорт, мультфильмы.
- Поиск по названию и ключевым словам.
- Голосовой поиск через системный recognizer.
- Отображение постера, названия, размера, сидов/пиров, рейтингов и описания.
- Связанные раздачи на странице деталей.
- Избранное, недавно открытые и история просмотра.
- Сортировка: сначала новые, по раздающим, по скачивающим.
- Четыре режима масштаба TV-интерфейса.
- Android TV preview channels, Watch Next и рекомендации для Android 6–7.
- Запуск просмотра через TorrServe по magnet-ссылке.
- Полноэкранный immersive-режим без status/navigation bars.
- Управление D-pad и поддержка ESC как кнопки «Назад» при работе через scrcpy/клавиатуру.

## Источники данных

Используются только публичные HTML-источники:

1. `https://rutor.info`
2. `https://rutor.is`
3. `http://rutor.lib` — EmerCoin-домен, требует EmerCoin/OpenNIC DNS или явного hosts/VPN-соответствия.

Для `rutor.info` и `rutor.is` сначала используется HTTPS, затем HTTP fallback. `rutor.org` не используется, поскольку оператор сайта сообщает о нём как о вредоносном домене-двойнике.

## Исключено намеренно

- Закрытый API и каталог `mnogotv.de`.
- Лицензии, активация, покупка и перенос между устройствами.
- Рекламные SDK и in-app billing.
- Автообновление APK и разрешение `REQUEST_INSTALL_PACKAGES`.
- Платежи и донаты.

## Требования

- JDK 17.
- Android SDK Platform 34.
- Android SDK Build-Tools 34.0.0.
- Gradle wrapper входит в репозиторий.

## Сборка

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```

Готовый debug APK:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Debug-сборка использует стандартный Android debug keystore. Перед распространением release-сборки необходимо настроить собственный ключ подписи.

## Идентичность

| Параметр | Значение |
|---|---|
| ApplicationId | `com.github.dimzon.rutorushka.tv` |
| Namespace | `com.github.dimzon.rutorushka.tv` |
| Название | `Ру-Торчик` |
| VersionName | `1.1.3` |
| VersionCode | `33` |
| Min SDK | 23 (Android 6) |
| Target SDK | 34 |
| Compile SDK | 34 |
| Язык | Java |

## Структура проекта

```text
app/
├── build.gradle
├── proguard-rules.pro
└── src/
    ├── main/
    │   ├── AndroidManifest.xml
    │   ├── java/com/github/dimzon/rutorushka/tv/
    │   │   ├── data/       # модели, HTML parser, хранилища
    │   │   ├── tv/         # Android TV Home, Watch Next, receiver
    │   │   ├── ui/         # Activities, Fragment, adapters, fullscreen
    │   │   └── utils/      # константы
    │   └── res/            # layouts, drawables, icons, strings
    └── test/               # unit-тесты parser/models/stores
```

Данные истории, избранного, недавних раздач и настроек хранятся локально в приватных `SharedPreferences` приложения. Серверной синхронизации нет.

## Лицензия

Проект распространяется под **GNU General Public License v3.0**. См. [LICENSE](LICENSE).
