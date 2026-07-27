package com.coderonov.serhelp;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SettingsActivity extends BaseActivity {

    private static final String PREFS = "serhelp_settings";
    private static final String KEY_LANG = "language";
    private static final String KEY_AUTO_CONNECT = "auto_connect";
    private static final String KEY_KEEP_CONNECTIONS = "keep_connections";
    private static final String TG_USER = "nektorik";

    private TextView tvCurrentLang;

    public static boolean isAutoConnect(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_AUTO_CONNECT, true);
    }

    public static void saveAutoConnect(Context ctx, boolean enabled) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_AUTO_CONNECT, enabled).apply();
    }

    public static boolean isKeepConnections(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_KEEP_CONNECTIONS, true);
    }

    public static void saveKeepConnections(Context ctx, boolean enabled) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_KEEP_CONNECTIONS, enabled).apply();
    }

    public static Context wrap(Context base) {
        String lang = base.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_LANG, "default");
        if (lang.equals("default")) return base;
        Locale locale;
        switch (lang) {
            case "ru": locale = new Locale("ru"); break;
            case "sr": locale = new Locale("sr"); break;
            default: locale = Locale.ENGLISH;
        }
        Configuration c = new Configuration(base.getResources().getConfiguration());
        c.setLocale(locale);
        return base.createConfigurationContext(c);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        tvCurrentLang = findViewById(R.id.tvCurrentLang);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        updateCurrentLangLabel();
        fillAppInfo();

        findViewById(R.id.switchAutoConnect).setOnClickListener(v -> {
            boolean checked = ((android.widget.CompoundButton) v).isChecked();
            saveAutoConnect(this, checked);
        });
        ((android.widget.CompoundButton) findViewById(R.id.switchAutoConnect))
                .setChecked(isAutoConnect(this));
        findViewById(R.id.rowAutoConnect).setOnClickListener(v -> {
            android.widget.CompoundButton sw = findViewById(R.id.switchAutoConnect);
            sw.setChecked(!sw.isChecked());
        });

        findViewById(R.id.rowLanguage).setOnClickListener(v -> showLanguageDialog());
        findViewById(R.id.tvCreator).setOnClickListener(v -> openTelegram());

        android.widget.CompoundButton swKeep = findViewById(R.id.switchKeepConnections);
        swKeep.setChecked(isKeepConnections(this));
        swKeep.setOnClickListener(v -> {
            saveKeepConnections(this, swKeep.isChecked());
        });
        findViewById(R.id.rowKeepConnections).setOnClickListener(v -> swKeep.setChecked(!swKeep.isChecked()));
    }

    private void openTelegram() {
        Intent tg = new Intent(Intent.ACTION_VIEW, Uri.parse("tg://resolve?domain=" + TG_USER));
        tg.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { startActivity(tg); return; } catch (Exception ignored) {}
        try {
            Intent web = new Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/" + TG_USER));
            web.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(web);
        } catch (Exception e) {
            Toast.makeText(this, "Telegram", Toast.LENGTH_SHORT).show();
        }
    }

    private void fillAppInfo() {
        try {
            PackageManager pm = getPackageManager();
            PackageInfo pi = pm.getPackageInfo(getPackageName(), 0);

            ((TextView) findViewById(R.id.tvVersionName)).setText(pi.versionName);
        } catch (Exception ignored) {}
    }

    private void updateCurrentLangLabel() {
        String lang = getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LANG, "default");
        switch (lang) {
            case "en": tvCurrentLang.setText(R.string.lang_english); break;
            case "ru": tvCurrentLang.setText(R.string.lang_russian); break;
            case "sr": tvCurrentLang.setText(R.string.lang_serbian); break;
            default: tvCurrentLang.setText(R.string.lang_english); break;
        }
    }

    private void showLanguageDialog() {
        String[] langs = {"English", "Русский", "Srpski"};
        String[] codes = {"en", "ru", "sr"};
        String current = getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LANG, "en");
        int checked = 0;
        for (int i = 0; i < codes.length; i++) {
            if (codes[i].equals(current)) { checked = i; break; }
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.choose_language)
                .setSingleChoiceItems(langs, checked, (d, w) -> {
                    getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                            .edit().putString(KEY_LANG, codes[w]).apply();
                    d.dismiss();
                    Toast.makeText(this, R.string.app_restart_msg, Toast.LENGTH_SHORT).show();
                    recreate();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
