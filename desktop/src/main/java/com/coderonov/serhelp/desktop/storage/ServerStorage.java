package com.coderonov.serhelp.desktop.storage;

import com.coderonov.serhelp.desktop.model.ServerModel;
import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class ServerStorage {
    private static Path dataDir;

    public static synchronized Path getDataDir() {
        if (dataDir == null) {
            String appData = System.getenv("APPDATA");
            if (appData != null && !appData.isEmpty()) {
                dataDir = Paths.get(appData, "SerHelp");
            } else {
                dataDir = Paths.get(System.getProperty("user.home"), ".serhelp");
            }
            try {
                Files.createDirectories(dataDir);
            } catch (Exception ignored) {}
        }
        return dataDir;
    }

    public static synchronized void setDataDirForTesting(Path dir) {
        dataDir = dir;
        try {
            Files.createDirectories(dataDir);
        } catch (Exception ignored) {}
    }

    private static Path serversFile() {
        return getDataDir().resolve("servers.json");
    }

    private static Path settingsFile() {
        return getDataDir().resolve("settings.json");
    }

    public static synchronized List<ServerModel> loadServers() {
        List<ServerModel> list = new ArrayList<>();
        try {
            Path file = serversFile();
            if (!Files.exists(file)) return list;
            String raw = Files.readString(file, StandardCharsets.UTF_8);
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                ServerModel s = ServerModel.fromJson(arr.getJSONObject(i));
                s.setPassword(CryptoManager.decrypt(s.getPassword()));
                list.add(s);
            }
        } catch (Exception ignored) {}
        return list;
    }

    public static synchronized void saveServers(List<ServerModel> list) {
        try {
            JSONArray arr = new JSONArray();
            for (ServerModel s : list) {
                JSONObject obj = s.toJson();
                obj.put("password", CryptoManager.encrypt(s.getPassword()));
                arr.put(obj);
            }
            Files.writeString(serversFile(), arr.toString(2), StandardCharsets.UTF_8);
        } catch (Exception ignored) {}
    }

    public static synchronized void saveOrUpdate(ServerModel server) {
        List<ServerModel> list = loadServers();
        boolean found = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getId().equals(server.getId())) {
                list.set(i, server);
                found = true;
                break;
            }
        }
        if (!found) list.add(server);
        saveServers(list);
    }

    public static synchronized void deleteServer(String id) {
        List<ServerModel> list = loadServers();
        list.removeIf(s -> s.getId().equals(id));
        saveServers(list);
    }

    public static class Settings {
        public String language = "ru";
        public boolean autoConnect = true;
        public boolean keepConnections = true;
    }

    public static synchronized Settings loadSettings() {
        Settings s = new Settings();
        try {
            Path file = settingsFile();
            if (!Files.exists(file)) return s;
            JSONObject obj = new JSONObject(Files.readString(file, StandardCharsets.UTF_8));
            s.language = obj.optString("language", "ru");
            s.autoConnect = obj.optBoolean("autoConnect", true);
            s.keepConnections = obj.optBoolean("keepConnections", true);
        } catch (Exception ignored) {}
        return s;
    }

    public static synchronized void saveSettings(Settings s) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("language", s.language);
            obj.put("autoConnect", s.autoConnect);
            obj.put("keepConnections", s.keepConnections);
            Files.writeString(settingsFile(), obj.toString(2), StandardCharsets.UTF_8);
        } catch (Exception ignored) {}
    }
}
