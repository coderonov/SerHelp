package com.coderonov.serhelp;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class ProcessesActivity extends BaseActivity {

    private ServerModel server;
    private SshManager ssh;
    private String remoteOs = "LINUX";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ScheduledExecutorService scheduler;
    private final AtomicBoolean isFetching = new AtomicBoolean(false);

    private ProcessAdapter adapter;
    private final List<ProcessAdapter.ProcessItem> allItems = new ArrayList<>();
    private String searchQuery = "";
    private boolean sortByRam = false;

    private TextView tvCount, tvSubtitle;
    private MaterialButton btnSortCpu, btnSortRam;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_processes);

        String id = getIntent().getStringExtra("server_id");
        String osExtra = getIntent().getStringExtra("remote_os");
        if (osExtra != null && !osExtra.isEmpty()) remoteOs = osExtra;

        server = ServerStorage.findById(this, id);
        if (server == null) { finish(); return; }

        tvSubtitle = findViewById(R.id.tvSubtitle);
        tvCount = findViewById(R.id.tvCount);
        btnSortCpu = findViewById(R.id.btnSortCpu);
        btnSortRam = findViewById(R.id.btnSortRam);
        EditText etSearch = findViewById(R.id.etSearch);
        RecyclerView rv = findViewById(R.id.rvProcesses);

        tvSubtitle.setText(server.getName() + " · " + server.getHost());
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setItemAnimator(null);
        adapter = new ProcessAdapter();
        rv.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString().trim().toLowerCase(Locale.US) : "";
                applyFilterAndSort();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnSortCpu.setOnClickListener(v -> {
            if (sortByRam) {
                sortByRam = false;
                updateSortButtons();
                applyFilterAndSort();
                fetchProcesses();
            }
        });

        btnSortRam.setOnClickListener(v -> {
            if (!sortByRam) {
                sortByRam = true;
                updateSortButtons();
                applyFilterAndSort();
                fetchProcesses();
            }
        });

        updateSortButtons();
        ssh = ConnectionManager.getInstance().getOrCreate(server.getId());
        if (!ssh.isConnected()) {
            ssh.connect(server.getHost(), server.getPort(), server.getUsername(), server.getPassword(),
                    new SshManager.ConnectCallback() {
                        @Override public void onConnected() {
                            handler.post(() -> startLiveUpdates());
                        }
                        @Override public void onError(String error) {}
                    });
        } else {
            startLiveUpdates();
        }
    }

    private void updateSortButtons() {
        if (sortByRam) {
            btnSortRam.setBackgroundColor(getColor(R.color.primary));
            btnSortRam.setTextColor(getColor(R.color.white));
            btnSortCpu.setBackgroundColor(0x00000000);
            btnSortCpu.setTextColor(getColor(R.color.text_secondary));
        } else {
            btnSortCpu.setBackgroundColor(getColor(R.color.primary));
            btnSortCpu.setTextColor(getColor(R.color.white));
            btnSortRam.setBackgroundColor(0x00000000);
            btnSortRam.setTextColor(getColor(R.color.text_secondary));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ssh != null && ssh.isConnected() && scheduler == null) {
            startLiveUpdates();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopLiveUpdates();
    }

    private void startLiveUpdates() {
        stopLiveUpdates();
        fetchProcesses();
        scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleWithFixedDelay(() -> {
            if (ssh != null && ssh.isConnected()) {
                fetchProcesses();
            }
        }, 2500, 2500, TimeUnit.MILLISECONDS);
    }

    private void stopLiveUpdates() {
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
    }

    private void fetchProcesses() {
        if (ssh == null || !ssh.isConnected()) return;
        if (!isFetching.compareAndSet(false, true)) return;

        String cmd = buildCommand();
        ssh.executeCommand(cmd, new SshManager.CommandCallback() {
            @Override
            public void onOutput(String output) {
                List<ProcessAdapter.ProcessItem> parsed = parseOutput(output);
                handler.post(() -> {
                    isFetching.set(false);
                    allItems.clear();
                    allItems.addAll(parsed);
                    applyFilterAndSort();
                });
            }

            @Override
            public void onError(String error) {
                handler.post(() -> isFetching.set(false));
            }
        });
    }

    private String buildCommand() {
        if ("WINDOWS".equals(remoteOs)) {
            String sortProp = sortByRam ? "WorkingSet64" : "CPU";
            return "powershell -NoProfile -NonInteractive -Command \"" +
                    "Get-Process | Sort-Object " + sortProp + " -Descending | Select-Object -First 40 | " +
                    "ForEach-Object { \\\"$($_.Id)|$($_.ProcessName)|$([math]::Round($_.CPU,1))|$([math]::Round($_.WorkingSet64/1MB,1))\\\" }\"";
        }
        if ("MACOS".equals(remoteOs)) {
            String flag = sortByRam ? "-amcwwwxo" : "-arcwwwxo";
            return "ps " + flag + " pid,comm,%cpu,%mem,rss 2>/dev/null | head -n 41";
        }
        String sortKey = sortByRam ? "-rss" : "-%cpu";
        return "ps -eo pid,comm,%cpu,%mem,rss --sort=" + sortKey + " 2>/dev/null | head -n 41";
    }

    private List<ProcessAdapter.ProcessItem> parseOutput(String output) {
        List<ProcessAdapter.ProcessItem> result = new ArrayList<>();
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
                    result.add(new ProcessAdapter.ProcessItem(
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
                    result.add(new ProcessAdapter.ProcessItem(
                            pid, name.toString(), cpuStr + "%", memLabel, pct, cpuVal, mbVal));
                }
            }
        }
        return result;
    }

    private void applyFilterAndSort() {
        List<ProcessAdapter.ProcessItem> filtered = new ArrayList<>();
        for (ProcessAdapter.ProcessItem item : allItems) {
            if (searchQuery.isEmpty()
                    || item.name.toLowerCase(Locale.US).contains(searchQuery)
                    || item.pid.contains(searchQuery)) {
                filtered.add(item);
            }
        }
        Collections.sort(filtered, (a, b) -> sortByRam
                ? Float.compare(b.memSort, a.memSort)
                : Float.compare(b.cpuSort, a.cpuSort));
        adapter.updateList(filtered);
        tvCount.setText(getString(R.string.processes_count, filtered.size()));
    }

    private static float parseFloat(String s) {
        try { return Float.parseFloat(s.replace(",", ".")); } catch (Exception e) { return 0f; }
    }

    private static String fmtMb(float mb) {
        if (mb >= 1024f) return String.format(Locale.US, "%.1f GB", mb / 1024f);
        if (mb >= 10f) return String.format(Locale.US, "%.0f MB", mb);
        return String.format(Locale.US, "%.1f MB", mb);
    }
}
