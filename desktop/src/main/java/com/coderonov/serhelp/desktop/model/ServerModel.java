package com.coderonov.serhelp.desktop.model;

import org.json.JSONObject;
import java.util.UUID;

public class ServerModel {
    public static final int STATUS_UNKNOWN = 0;
    public static final int STATUS_CONNECTING = 1;
    public static final int STATUS_ONLINE = 2;
    public static final int STATUS_OFFLINE = 3;

    private String id;
    private String name;
    private String host;
    private int port;
    private String username;
    private String password;
    private String description;

    private transient int status = STATUS_UNKNOWN;
    private transient String statusText = "";

    public ServerModel() {
        this.id = UUID.randomUUID().toString();
        this.port = 22;
    }

    public ServerModel(String name, String host, int port, String username, String password, String description) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.host = host;
        this.port = port;
        this.username = username;
        this.password = password;
        this.description = description;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getHost() { return host; }
    public void setHost(String host) { this.host = host; }
    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
    public String getStatusText() { return statusText; }
    public void setStatusText(String statusText) { this.statusText = statusText; }

    public JSONObject toJson() {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("name", name != null ? name : "");
        obj.put("host", host != null ? host : "");
        obj.put("port", port);
        obj.put("username", username != null ? username : "");
        obj.put("password", password != null ? password : "");
        obj.put("description", description != null ? description : "");
        return obj;
    }

    public static ServerModel fromJson(JSONObject obj) {
        ServerModel s = new ServerModel();
        s.id = obj.optString("id", UUID.randomUUID().toString());
        s.name = obj.optString("name", "");
        s.host = obj.optString("host", "");
        s.port = obj.optInt("port", 22);
        s.username = obj.optString("username", "");
        s.password = obj.optString("password", "");
        s.description = obj.optString("description", "");
        return s;
    }
}
