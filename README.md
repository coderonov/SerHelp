# SerHelp

Android-приложение для управления и мониторинга SSH-серверов.

![Android](https://img.shields.io/badge/Android-8.0%2B-brightgreen)
![Version](https://img.shields.io/badge/Version-0.1.2-blue)
![Language](https://img.shields.io/badge/Language-Java-orange)
![License](https://img.shields.io/badge/License-MIT-lightgrey)

## Возможности

- Управление SSH-профилями (добавление, редактирование, удаление) с шифрованием паролей через Android Keystore (AES-GCM).
- Автоматическое подключение и удержание активных SSH-сессий при переключении между экранами.
- Мониторинг ресурсов в реальном времени без лишней нагрузки на сервер: CPU, RAM, диск, сеть (TX/RX и соединения), Load Average, Ping (min/max) и информация о системе.
- Поддержка серверов на Linux, Windows (OpenSSH) и macOS.
- Отдельный экран процессов и сервисов с поиском, сортировкой по CPU или ОЗУ и отображением PID.
- Встроенный терминал (`xterm-256color`, ANSI-цвета, история команд, быстрые клавиши).
- Локализация: English, Русский, Srpski.

## Системные требования

- Android 8.0+ (API 26+)
- SSH-сервер с поддержкой парольной или keyboard-interactive аутентификации

## Сборка из исходников

```bash
git clone https://github.com/coderonov/SerHelp.git
cd SerHelp
./gradlew assembleDebug
```

Готовый APK появится в `app/build/outputs/apk/debug/app-debug.apk`.

## Стек

| Компонент | Назначение |
|---|---|
| Java 11 | Основной язык |
| mwiede/jsch 0.2.21 | SSH-клиент |
| Android Keystore (AES-GCM) | Шифрование паролей |
| Material 3 | Интерфейс |
| SharedPreferences | Локальное хранилище |

## Структура проекта

```
app/src/main/java/com/coderonov/serhelp/
├── MainActivity.java
├── AddEditServerActivity.java
├── ServerDetailActivity.java
├── ProcessesActivity.java
├── TerminalActivity.java
├── SettingsActivity.java
├── BaseActivity.java
├── SshManager.java
├── ConnectionManager.java
├── CryptoManager.java
├── ServerModel.java
├── ServerStorage.java
├── ServerAdapter.java
├── ProcessAdapter.java
└── HiddenTerminalInput.java
```

## Поддержать проект

Если приложение оказалось полезным, вы можете поддержать разработку:

| Сеть / Валюта | Адрес кошелька |
|---|---|
| TON | `UQD7xHLVMrWB9Nmy5o09svMdKnJY90prWQRzNkwV9zsSWxc2` |
| USDT (TON) | `UQD7xHLVMrWB9Nmy5o09svMdKnJY90prWQRzNkwV9zsSWxc2` |
| USDT (TRC-20) | `TELBrE9wdjkVpQP1XTn7GNANW2joTBnYnK` |
| Bitcoin (BTC) | `bc1pk5fjzsycgrgkhyj0e9390q4mpu6er6lsdxye2lyalf67a6n800ssh6tu59` |
| Ethereum (ETH) | `0xD1cAbC9020569D6c84D466b602d350626EA69CCB` |
| Solana (SOL) | `7dH8cRWYxFRqh6qMmXufhFvvyp6CSN9dJHh2iK3ry7Nz` |

## Автор

`@nektorik` — [Telegram](https://t.me/nektorik)

## Лицензия

MIT License
