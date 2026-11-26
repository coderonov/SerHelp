package com.coderonov.serhelp.desktop.ssh;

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

    public synchronized SshManager get(String serverId) {
        return connections.get(serverId);
    }

    public synchronized SshManager getOrCreate(String serverId) {
        SshManager mgr = connections.get(serverId);
        if (mgr == null || !mgr.isConnected()) {
            if (mgr != null) mgr.shutdown();
            mgr = new SshManager();
            connections.put(serverId, mgr);
        }
        return mgr;
    }

    public synchronized void remove(String serverId) {
        SshManager mgr = connections.remove(serverId);
        if (mgr != null) mgr.shutdown();
    }

    public synchronized boolean isConnected(String serverId) {
        SshManager mgr = connections.get(serverId);
        return mgr != null && mgr.isConnected();
    }

    public synchronized void disconnectAll() {
        for (SshManager mgr : connections.values()) {
            mgr.shutdown();
        }
        connections.clear();
    }
}
