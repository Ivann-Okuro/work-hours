# Разработка «Рабочих часов»

Ошибки и предложения принимаются в [Issues](https://github.com/Ivann-Okuro/work-hours/issues). Для ошибки укажите версию, Android и шаги воспроизведения. Не публикуйте резервные копии и личные заметки.

## Сборка из самостоятельного клона

Нужны JDK **17**, Android SDK Platform **36**, Build Tools **36.1.0** и доступ к Maven-репозиториям при первой сборке. Используйте включённый Gradle Wrapper **9.1.0**. Android Studio подходит, но не обязательна. На Windows выбирайте путь без кириллицы, например `D:\Projects\work-hours`.

```sh
git clone https://github.com/Ivann-Okuro/work-hours.git
cd work-hours
```

Укажите SDK через `ANDROID_HOME` или локальный, игнорируемый Git файл `local.properties`:

```properties
sdk.dir=D:/Android/Sdk
```

Linux/macOS:

```sh
./gradlew assembleDebug lintDebug testDebugUnitTest
```

Windows PowerShell:

```powershell
.\gradlew.bat assembleDebug lintDebug testDebugUnitTest
```

Результат: `app/build/outputs/apk/debug/app-debug.apk`. `build.cmd` выполняет эти же проверки, проверяет подпись и сохраняет именованный APK и `SHA256SUMS.txt` в `build/distributions/`. Для него задайте `ANDROID_HOME`. В рабочей среде AndroidDev скрипт использует общие инструменты и папку `build/work-hours` автоматически.

Сборка из клона использует ваш локальный отладочный ключ. Для установки поверх официального APK нужен прежний ключ владельца: [порядок выпуска](docs/RELEASING.md).

## Изменения

- Создавайте ветки от `main`, например `feature/calendar` или `fix/backup-import`, и открывайте pull request.
- Сохраняйте Kotlin + Jetpack Compose + Material 3 и текущую сине-зелёную палитру. Строки интерфейса храните в ресурсах.
- Данные и состояние экрана отделены от UI. Не выполняйте файловые операции в главном потоке.
- При изменении Room добавляйте миграцию и схему в `app/schemas/`; проверяйте обновление и сохранность данных. Destructive migration недопустима.
- Для поведения запускайте существующие тесты. Для UI проверяйте обе темы, системные панели, узкий экран, крупный шрифт и клавиатуру на устройстве.
- Добавляйте пользовательское описание изменения в `CHANGELOG.md`, раздел «В разработке». Номер версии меняйте при подготовке выпуска.

CI проверяет сборку, lint и JVM/Compose-тесты при push в `main` и в pull request. Отчёты доступны в артефактах Actions. Превью и JVM-тесты не заменяют испытание на телефоне.

## Структура

| Каталог | Содержимое |
| --- | --- |
| `app/src/main/java/com/example/data/` | Room, модели, репозиторий и резервные копии |
| `app/src/main/java/com/example/ui/` | Экраны Compose, компоненты, темы и ViewModel |
| `app/src/main/java/com/example/notification/` | Напоминания |
| `app/src/main/java/com/example/widget/` | Виджет главного экрана |
| `app/src/test/` | Тесты расчётов, хранения и Compose |
| `app/schemas/` | Схемы Room для миграций |
| `docs/` | Выпуски, скриншоты и источники графики |

Иконки воспроизводятся из `docs/assets/app-icon-source.png` командой `powershell -NoProfile -ExecutionPolicy Bypass -File scripts/update-icons.ps1` на Windows. Оригинал предоставлен владельцем проекта. Лицензия исходного кода пока не выбрана; публичная доступность репозитория сама по себе не задаёт открытую лицензию.
