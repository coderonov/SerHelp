# SerHelp 🖥️

**SerHelp** — Android-приложение для управления SSH-серверами прямо с телефона.

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-brightgreen?logo=android" />
  <img src="https://img.shields.io/badge/Version-0.1.0-blue" />
  <img src="https://img.shields.io/badge/Language-Java-orange?logo=java" />
  <img src="https://img.shields.io/badge/License-MIT-lightgrey" />
</p>

---

## ✨ Возможности

- 📋 **Управление серверами** — добавляй, редактируй, удаляй SSH-профили
- 📊 **Мониторинг** — CPU, RAM, диск, сеть, load average в реальном времени
- 💻 **Интерактивный терминал** — полноценный shell с xterm-256color, ANSI-цветами (256 + truecolor), историей команд, Tab-автодополнением
- 🌍 **Локализация** — English, Русский, Српски
- ⚙️ **Настройки** — язык, показ/скрытие кнопки терминала
- 🎨 **Glassmorphism UI** — тёмная тема с эффектами стекла

---

## 📱 Системные требования

- Android **8.0+** (API 26+)
- SSH-сервер с парольной аутентификацией

---

## 🚀 Установка

### Готовый APK
Скачай [SerHelp-v0.1.0.apk](../../releases/latest) из раздела Releases и установи на устройство.

> ⚙️ Разреши установку из неизвестных источников: **Настройки → Безопасность → Неизвестные источники**

### Сборка из исходников
```bash
git clone https://github.com/kaongiva123/SerHelp.git
cd SerHelp
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

---

## 🛠️ Стек технологий

| Технология | Описание |
|---|---|
| Java 11 | Основной язык |
| JSch 0.1.55 | SSH-подключение |
| Material3 | UI-компоненты |
| SharedPreferences | Хранение настроек |
| Gson | Сериализация серверов |

---

## 📂 Структура проекта

```
app/src/main/java/com/example/serhelp/
├── MainActivity.java          # Список серверов
├── AddEditServerActivity.java # Добавление/редактирование
├── ServerDetailActivity.java  # Мониторинг сервера
├── TerminalActivity.java      # Интерактивный терминал
├── SettingsActivity.java      # Настройки + о приложении
├── BaseActivity.java          # Базовый класс (локаль)
├── SshManager.java            # SSH: connect, exec, shell
├── ServerModel.java           # Модель сервера
├── ServerStorage.java         # Хранение серверов
└── ServerAdapter.java         # RecyclerView адаптер
```

---

## 📸 Скриншоты

> *(будут добавлены)*

---

## 👤 Автор

**@gurenov** — [Telegram](https://t.me/gurenov)

---

## 📄 Лицензия

MIT License. Используй свободно.
