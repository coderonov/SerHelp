package com.coderonov.serhelp;

import android.content.Context;
import java.util.HashMap;
import java.util.Map;

public class ConnectionManager {
    private static ConnectionManager instance;
    private final Map<String, SshManager> connections = new HashMap<>();

    private ConnectionManager() {}

    public static synchronized ConnectionManager getInstance() {
        if (instance == null) instance = new ConnectionManager();
        return instance;
    }

    public SshManager get(String serverId) {
        return connections.get(serverId);
    }

    public SshManager getOrCreate(String serverId) {
        SshManager mgr = connections.get(serverId);
        if (mgr == null || !mgr.isConnected()) {
            if (mgr != null) mgr.shutdown();
            mgr = new SshManager();
            connections.put(serverId, mgr);
        }
        return mgr;
    }

    public void remove(String serverId) {
        SshManager mgr = connections.remove(serverId);
        if (mgr != null) mgr.shutdown();
    }

    public boolean isConnected(String serverId) {
        SshManager mgr = connections.get(serverId);
        return mgr != null && mgr.isConnected();
    }

    public void disconnectAll() {
        for (SshManager mgr : connections.values()) {
            mgr.shutdown();
        }
        connections.clear();
    }

    public void cleanup() {
        Map<String, SshManager> alive = new HashMap<>();
        for (Map.Entry<String, SshManager> e : connections.entrySet()) {
            if (e.getValue().isConnected()) {
                alive.put(e.getKey(), e.getValue());
            } else {
                e.getValue().shutdown();
            }
        }
        connections.clear();
        connections.putAll(alive);
    }
}
