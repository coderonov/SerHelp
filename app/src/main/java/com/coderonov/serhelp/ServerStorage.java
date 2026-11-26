package com.coderonov.serhelp;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class ServerStorage {
    private static final String PREFS = "serhelp_servers";
    private static final String KEY = "servers_json";

    public static List<ServerModel> load(Context ctx) {
        List<ServerModel> list = new ArrayList<>();
        boolean needsMigration = false;
        try {
            String json = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getString(KEY, "[]");
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                String rawPass = obj.optString("password", "");
                if (!rawPass.isEmpty() && !CryptoManager.isEncrypted(rawPass)) {
                    needsMigration = true;
                }
                ServerModel model = ServerModel.fromJson(obj);
                model.setPassword(CryptoManager.decrypt(rawPass));
                list.add(model);
            }
        } catch (Exception ignored) {}
        if (needsMigration) {
            save(ctx, list);
        }
        return list;
    }

    public static void save(Context ctx, List<ServerModel> list) {
        JSONArray arr = new JSONArray();
        for (ServerModel s : list) {
            JSONObject obj = s.toJson();
            try {
                obj.put("password", CryptoManager.encrypt(s.getPassword()));
            } catch (Exception ignored) {}
            arr.put(obj);
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY, arr.toString()).apply();
    }

    public static ServerModel findById(Context ctx, String id) {
        for (ServerModel s : load(ctx)) {
            if (s.getId().equals(id)) return s;
        }
        return null;
    }

    public static void update(Context ctx, ServerModel updated) {
        List<ServerModel> list = load(ctx);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getId().equals(updated.getId())) {
                list.set(i, updated);
                break;
            }
        }
        save(ctx, list);
    }

    public static void delete(Context ctx, String id) {
        List<ServerModel> list = load(ctx);
        list.removeIf(s -> s.getId().equals(id));
        save(ctx, list);
    }
}
