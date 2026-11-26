package com.coderonov.serhelp.desktop.i18n;

import java.util.HashMap;
import java.util.Map;

public class I18n {
    private static String currentLang = "ru";
    private static final Map<String, Map<String, String>> DICT = new HashMap<>();

    static {
        Map<String, String> ru = new HashMap<>();
        ru.put("app_name", "SerHelp");
        ru.put("subtitle", "SSH Менеджер серверов");
        ru.put("no_servers_title", "Нет серверов");
        ru.put("no_servers_subtitle", "Нажмите + чтобы добавить");
        ru.put("servers_count", "%d серверов");
        ru.put("select_server_title", "Выберите сервер");
        ru.put("select_server_subtitle", "Выберите сервер из списка слева или нажмите +");
        ru.put("add_server", "Добавить сервер");
        ru.put("edit_server", "Редактирование");
        ru.put("field_name", "Название сервера");
        ru.put("field_host", "Хост (IP или домен)");
        ru.put("field_port", "Порт");
        ru.put("field_username", "Имя пользователя");
        ru.put("field_password", "Пароль");
        ru.put("field_description", "Описание (необязательно)");
        ru.put("save", "Сохранить");
        ru.put("cancel", "Отмена");
        ru.put("delete", "Удалить");
        ru.put("confirm_delete", "Удалить сервер?");
        ru.put("confirm_delete_msg", "Это действие нельзя отменить.");
        ru.put("required_field", "Обязательное поле");
        ru.put("connect", "Подключиться");
        ru.put("disconnect", "Отключиться");
        ru.put("btn_processes", "Процессы");
        ru.put("processes_title", "Процессы и сервисы");
        ru.put("refresh", "Обновить");
        ru.put("connecting", "Подключение…");
        ru.put("connected_to", "Подключено к %s");
        ru.put("disconnected", "Отключено");
        ru.put("error_prefix", "Ошибка: %s");
        ru.put("cpu", "CPU");
        ru.put("ram", "RAM");
        ru.put("disk", "ДИСК");
        ru.put("network", "СЕТЬ");
        ru.put("load", "НАГРУЗКА");
        ru.put("system_info", "СИСТЕМА");
        ru.put("top_processes", "ТОП ПРОЦЕССЫ");
        ru.put("view_all", "Все →");
        ru.put("search_processes", "Поиск по имени или PID…");
        ru.put("sort_cpu", "По CPU");
        ru.put("sort_ram", "По ОЗУ");
        ru.put("processes_count", "Показано: %d");
        ru.put("connections", "Соед.");
        ru.put("label_os", "ОС");
        ru.put("label_kernel", "Ядро");
        ru.put("label_uptime", "Аптайм");
        ru.put("label_hostname", "Имя хоста");
        ru.put("label_cpu", "Процессор");
        ru.put("label_cores", "Ядра");
        ru.put("label_procs", "Процессы");
        ru.put("label_ip", "IP");
        ru.put("checking", "Проверка…");
        ru.put("online", "Подключено");
        ru.put("unavailable", "Недоступен");
        ru.put("settings", "Настройки");
        ru.put("language", "Язык");
        ru.put("auto_connect", "Автоподключение при запуске");
        ru.put("auto_connect_desc", "Проверять все серверы при открытии");
        ru.put("keep_connections", "Хранить соединения");
        ru.put("keep_connections_desc", "Поддерживать SSH сессии в фоне");
        ru.put("about", "О приложении");
        ru.put("info_version_name", "Версия");
        ru.put("source_code", "Исходный код");
        ru.put("github_repo", "github.com/coderonov/SerHelp");
        ru.put("creator_handle", "@nektorik");
        DICT.put("ru", ru);

        Map<String, String> en = new HashMap<>();
        en.put("app_name", "SerHelp");
        en.put("subtitle", "SSH Server Manager");
        en.put("no_servers_title", "No servers");
        en.put("no_servers_subtitle", "Tap + to add one");
        en.put("servers_count", "%d servers");
        en.put("select_server_title", "Select a server");
        en.put("select_server_subtitle", "Choose a server from the list or click +");
        en.put("add_server", "Add Server");
        en.put("edit_server", "Edit Server");
        en.put("field_name", "Server name");
        en.put("field_host", "Host (IP or domain)");
        en.put("field_port", "Port");
        en.put("field_username", "Username");
        en.put("field_password", "Password");
        en.put("field_description", "Description (optional)");
        en.put("save", "Save");
        en.put("cancel", "Cancel");
        en.put("delete", "Delete");
        en.put("confirm_delete", "Delete server?");
        en.put("confirm_delete_msg", "This action cannot be undone.");
        en.put("required_field", "Required field");
        en.put("connect", "Connect");
        en.put("disconnect", "Disconnect");
        en.put("btn_processes", "Processes");
        en.put("processes_title", "Processes & Services");
        en.put("refresh", "Refresh");
        en.put("connecting", "Connecting…");
        en.put("connected_to", "Connected to %s");
        en.put("disconnected", "Disconnected");
        en.put("error_prefix", "Error: %s");
        en.put("cpu", "CPU");
        en.put("ram", "RAM");
        en.put("disk", "DISK");
        en.put("network", "NET");
        en.put("load", "LOAD");
        en.put("system_info", "SYSTEM");
        en.put("top_processes", "TOP PROCESSES");
        en.put("view_all", "View all →");
        en.put("search_processes", "Search by name or PID…");
        en.put("sort_cpu", "By CPU");
        en.put("sort_ram", "By RAM");
        en.put("processes_count", "%d active");
        en.put("connections", "Conn");
        en.put("label_os", "OS");
        en.put("label_kernel", "Kernel");
        en.put("label_uptime", "Uptime");
        en.put("label_hostname", "Hostname");
        en.put("label_cpu", "CPU");
        en.put("label_cores", "Cores");
        en.put("label_procs", "Processes");
        en.put("label_ip", "IP");
        en.put("checking", "Checking…");
        en.put("online", "Online");
        en.put("unavailable", "Unavailable");
        en.put("settings", "Settings");
        en.put("language", "Language");
        en.put("auto_connect", "Auto-connect on start");
        en.put("auto_connect_desc", "Check all servers when app opens");
        en.put("keep_connections", "Keep connections");
        en.put("keep_connections_desc", "Maintain SSH sessions in background");
        en.put("about", "About");
        en.put("info_version_name", "Version");
        en.put("source_code", "Source code");
        en.put("github_repo", "github.com/coderonov/SerHelp");
        en.put("creator_handle", "@nektorik");
        DICT.put("en", en);

        Map<String, String> sr = new HashMap<>(en);
        sr.put("subtitle", "SSH Менаџер сервера");
        sr.put("no_servers_title", "Нема сервера");
        sr.put("no_servers_subtitle", "Притисните + да додате");
        sr.put("servers_count", "%d сервера");
        sr.put("add_server", "Додај сервер");
        sr.put("edit_server", "Уреди сервер");
        sr.put("save", "Сачувај");
        sr.put("cancel", "Откажи");
        sr.put("delete", "Обриши");
        sr.put("connect", "Повежи се");
        sr.put("disconnect", "Прекини везу");
        sr.put("btn_processes", "Процеси");
        sr.put("processes_title", "Процеси и сервиси");
        sr.put("refresh", "Освежи");
        sr.put("connecting", "Повезивање…");
        sr.put("connected_to", "Повезано на %s");
        sr.put("disconnected", "Прекинута веза");
        sr.put("cpu", "CPU");
        sr.put("ram", "RAM");
        sr.put("disk", "ДИСК");
        sr.put("network", "МРЕЖА");
        sr.put("load", "ОПТЕРЕЋЕЊЕ");
        sr.put("system_info", "СИСТЕМ");
        sr.put("top_processes", "ТОП ПРОЦЕСИ");
        sr.put("view_all", "Сви →");
        sr.put("search_processes", "Претрага по имену или PID…");
        sr.put("sort_cpu", "По CPU");
        sr.put("sort_ram", "По RAM");
        sr.put("processes_count", "Приказано: %d");
        sr.put("connections", "Везе");
        sr.put("settings", "Подешавања");
        sr.put("language", "Језик");
        sr.put("online", "Повезано");
        sr.put("unavailable", "Недоступан");
        sr.put("info_version_name", "Верзија");
        sr.put("source_code", "Изворни код");
        sr.put("github_repo", "github.com/coderonov/SerHelp");
        sr.put("creator_handle", "@nektorik");
        DICT.put("sr", sr);
    }

    public static void setLanguage(String lang) {
        if (DICT.containsKey(lang)) currentLang = lang;
    }

    public static String getLanguage() {
        return currentLang;
    }

    public static String t(String key) {
        Map<String, String> map = DICT.getOrDefault(currentLang, DICT.get("ru"));
        return map.getOrDefault(key, DICT.get("en").getOrDefault(key, key));
    }

    public static String t(String key, Object... args) {
        return String.format(t(key), args);
    }
}
