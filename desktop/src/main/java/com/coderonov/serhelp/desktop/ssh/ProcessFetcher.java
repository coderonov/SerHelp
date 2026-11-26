package com.coderonov.serhelp.desktop.ssh;

import com.coderonov.serhelp.desktop.model.ProcessItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ProcessFetcher {
    public static String buildCommand(TelemetryParser.OsType os, boolean sortByRam) {
        if (os == TelemetryParser.OsType.WINDOWS) {
            String sortProp = sortByRam ? "WorkingSet64" : "CPU";
            return "powershell -NoProfile -NonInteractive -Command \"" +
                    "Get-Process | Sort-Object " + sortProp + " -Descending | Select-Object -First 40 | " +
                    "ForEach-Object { \\\"$($_.Id)|$($_.ProcessName)|$([math]::Round($_.CPU,1))|$([math]::Round($_.WorkingSet64/1MB,1))\\\" }\"";
        }
        if (os == TelemetryParser.OsType.MACOS) {
            String flag = sortByRam ? "-amcwwwxo" : "-arcwwwxo";
            return "ps " + flag + " pid,comm,%cpu,%mem,rss 2>/dev/null | head -n 41";
        }
        String sortKey = sortByRam ? "-rss" : "-%cpu";
        return "ps -eo pid,comm,%cpu,%mem,rss --sort=" + sortKey + " 2>/dev/null | head -n 41";
    }

    public static List<ProcessItem> parseOutput(String output) {
        List<ProcessItem> result = new ArrayList<>();
        if (output == null || output.isEmpty()) return result;

        for (String line : output.split("\r?\n")) {
            String t = line.trim();
            if (t.isEmpty() || t.toUpperCase(Locale.US).startsWith("PID")) continue;

            if (t.contains("|")) {
                String[] p = t.split("\\|");
                if (p.length >= 4) {
                    String pid = p[0].trim();
                    String name = p[1].trim();
                    float cpuVal = parseFloat(p[2].trim());
                    float mbVal = parseFloat(p[3].trim());
                    int pct = Math.max(0, Math.min(100, Math.round(cpuVal)));
                    result.add(new ProcessItem(
                            pid, name, p[2].trim() + "s", fmtMb(mbVal), pct, cpuVal, mbVal));
                }
            } else {
                String[] p = t.split("\\s+");
                if (p.length >= 5) {
                    String pid = p[0];
                    String rssStr = p[p.length - 1];
                    String memPctStr = p[p.length - 2];
                    String cpuStr = p[p.length - 3];
                    StringBuilder name = new StringBuilder();
                    for (int i = 1; i < p.length - 3; i++) {
                        if (name.length() > 0) name.append(" ");
                        name.append(p[i]);
                    }
                    float cpuVal = parseFloat(cpuStr);
                    float rssKb = parseFloat(rssStr);
                    float mbVal = rssKb / 1024f;
                    int pct = Math.max(0, Math.min(100, Math.round(cpuVal)));
                    String memLabel = mbVal > 0 ? fmtMb(mbVal) + " (" + memPctStr + "%)" : memPctStr + "%";
                    result.add(new ProcessItem(
                            pid, name.toString(), cpuStr + "%", memLabel, pct, cpuVal, mbVal));
                }
            }
        }
        return result;
    }

    private static float parseFloat(String s) {
        try {
            return Float.parseFloat(s.replace(",", "."));
        } catch (Exception e) {
            return 0f;
        }
    }

    private static String fmtMb(float mb) {
        if (mb >= 1024) return String.format(Locale.US, "%.1f GB", mb / 1024f);
        return String.format(Locale.US, "%.0f MB", mb);
    }
}
