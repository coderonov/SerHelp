package com.coderonov.serhelp;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.google.android.material.button.MaterialButton;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ServerDetailActivity extends BaseActivity {

    private SshManager ssh;
    private ServerModel server;
    private Handler handler = new Handler(Looper.getMainLooper());
    private ScheduledExecutorService scheduler;
    private boolean connected = false;
    private boolean ownConnection = false;

    private TextView tvName, tvHost, tvStatus;
    private View viewStatus;
    private ProgressBar progressCpu, progressRam, progressDisk;
    private TextView tvCpu, tvRam, tvRamDetail, tvDisk, tvDiskDetail;
    private TextView tvNetTx, tvNetRx, tvNetConn;
    private TextView tvLoad1, tvLoad5, tvLoad15;
    private TextView tvTopProcesses;
    private LinearLayout topProcessesCard;
    private MaterialButton btnConnect, btnRefresh;

    private TextView rowOsV, rowKernelV, rowUptimeV, rowHostnameV, rowCpuModelV, rowCoresV, rowProcsV, rowIpV;

    private TextView tvPing, tvPingMin, tvPingMax;
    private long pingMin = Long.MAX_VALUE, pingMax = 0;

    private long prevRx = -1, prevTx = -1;
    private long prevTime = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_server_detail);

        String id = getIntent().getStringExtra("server_id");
        server = ServerStorage.findById(this, id);
        if (server == null) { finish(); return; }

        initViews();
        setupLabels();

        tvName.setText(server.getName());
        tvHost.setText(server.getUsername() + "@" + server.getHost() + ":" + server.getPort());

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnEdit).setOnClickListener(v -> {
            Intent i = new Intent(this, AddEditServerActivity.class);
            i.putExtra("server_id", server.getId());
            startActivity(i);
        });

        btnConnect.setOnClickListener(v -> {
            if (connected) { disconnectSsh(); } else { connectSsh(); }
        });

        btnRefresh.setOnClickListener(v -> { fetchCpu(); fetchPing(); fetchStats(); });

        ConnectionManager cm = ConnectionManager.getInstance();
        if (cm.isConnected(server.getId())) {
            ssh = cm.get(server.getId());
            ownConnection = false;
            connected = true;
            setStatus("Подключено к " + server.getHost(), 0xFF4ADE80, R.drawable.bg_status_online);
            btnConnect.setText(R.string.disconnect);
            btnRefresh.setVisibility(View.VISIBLE);
            fetchCpu();
            fetchPing();
            fetchStats();
            startAutoRefresh();
        } else {
            connectSsh();
        }
    }

    private void initViews() {
        tvName = findViewById(R.id.tvServerName);
        tvHost = findViewById(R.id.tvServerHost);
        tvStatus = findViewById(R.id.tvConnectionStatus);
        viewStatus = findViewById(R.id.viewStatus);
        progressCpu = findViewById(R.id.progressCpu);
        progressRam = findViewById(R.id.progressRam);
        progressDisk = findViewById(R.id.progressDisk);
        tvCpu = findViewById(R.id.tvCpu);
        tvRam = findViewById(R.id.tvRam);
        tvRamDetail = findViewById(R.id.tvRamDetail);
        tvDisk = findViewById(R.id.tvDisk);
        tvDiskDetail = findViewById(R.id.tvDiskDetail);
        tvNetTx = findViewById(R.id.tvNetTx);
        tvNetRx = findViewById(R.id.tvNetRx);
        tvNetConn = findViewById(R.id.tvNetConn);
        tvLoad1 = findViewById(R.id.tvLoad1);
        tvLoad5 = findViewById(R.id.tvLoad5);
        tvLoad15 = findViewById(R.id.tvLoad15);
        tvTopProcesses = findViewById(R.id.tvTopProcesses);
        topProcessesCard = findViewById(R.id.topProcessesCard);
        btnConnect = findViewById(R.id.btnConnect);
        btnRefresh = findViewById(R.id.btnRefresh);

        View rOs = findViewById(R.id.rowOs);
        View rKernel = findViewById(R.id.rowKernel);
        View rUptime = findViewById(R.id.rowUptime);
        View rHostname = findViewById(R.id.rowHostname);
        View rCpuModel = findViewById(R.id.rowCpuModel);
        View rCores = findViewById(R.id.rowCores);
        View rProcs = findViewById(R.id.rowProcs);
        View rIp = findViewById(R.id.rowIp);

        rowOsV = rOs.findViewById(R.id.tvValue);
        rowKernelV = rKernel.findViewById(R.id.tvValue);
        rowUptimeV = rUptime.findViewById(R.id.tvValue);
        rowHostnameV = rHostname.findViewById(R.id.tvValue);
        rowCpuModelV = rCpuModel.findViewById(R.id.tvValue);
        rowCoresV = rCores.findViewById(R.id.tvValue);
        rowProcsV = rProcs.findViewById(R.id.tvValue);
        rowIpV = rIp.findViewById(R.id.tvValue);

        tvPing = findViewById(R.id.tvPing);
        tvPingMin = findViewById(R.id.tvPingMin);
        tvPingMax = findViewById(R.id.tvPingMax);
    }

    private void setupLabels() {
        setRowLabel(R.id.rowOs, "OS");
        setRowLabel(R.id.rowKernel, "Kernel");
        setRowLabel(R.id.rowUptime, "Uptime");
        setRowLabel(R.id.rowHostname, "Hostname");
        setRowLabel(R.id.rowCpuModel, "CPU");
        setRowLabel(R.id.rowCores, "Cores");
        setRowLabel(R.id.rowProcs, "Processes");
        setRowLabel(R.id.rowIp, "IP");
    }

    private void setRowLabel(int rowId, String label) {
        View row = findViewById(rowId);
        if (row != null) {
            TextView tv = row.findViewById(R.id.tvLabel);
            if (tv != null) tv.setText(label);
        }
    }

    private void connectSsh() {
        setStatus("Подключение...", 0xFFFBBF24, R.drawable.bg_status_connecting);
        btnConnect.setEnabled(false);

        ssh = ConnectionManager.getInstance().getOrCreate(server.getId());
        ownConnection = false;

        ssh.connect(server.getHost(), server.getPort(), server.getUsername(), server.getPassword(),
                new SshManager.ConnectCallback() {
                    @Override
                    public void onConnected() {
                        handler.post(() -> {
                            connected = true;
                            setStatus("Подключено к " + server.getHost(), 0xFF4ADE80, R.drawable.bg_status_online);
                            btnConnect.setText(R.string.disconnect);
                            btnConnect.setEnabled(true);
                            btnRefresh.setVisibility(View.VISIBLE);
                            fetchCpu();
                            fetchPing();
                            fetchStats();
                            startAutoRefresh();
                        });
                    }

                    @Override
                    public void onError(String error) {
                        handler.post(() -> {
                            connected = false;
                            setStatus("Ошибка: " + error, 0xFFFB7185, R.drawable.bg_status_offline);
                            btnConnect.setText(R.string.connect);
                            btnConnect.setEnabled(true);
                        });
                    }
                });
    }

    private void disconnectSsh() {
        stopAutoRefresh();
        boolean keepAlive = SettingsActivity.isKeepConnections(this);
        if (!keepAlive) {
            ConnectionManager.getInstance().remove(server.getId());
        }
        connected = false;
        setStatus("Отключено", 0xFF94A3B8, R.drawable.bg_status_offline);
        btnConnect.setText(R.string.connect);
        btnRefresh.setVisibility(View.GONE);
        prevRx = -1; prevTx = -1;
        pingMin = Long.MAX_VALUE; pingMax = 0;
        tvPing.setText("—"); tvPingMin.setText("—"); tvPingMax.setText("—");
    }

    private void setStatus(String text, int color, int dotRes) {
        tvStatus.setText(text);
        tvStatus.setTextColor(color);
        viewStatus.setBackgroundResource(dotRes);
    }

    private void startAutoRefresh() {
        stopAutoRefresh();
        scheduler = Executors.newSingleThreadScheduledExecutor();

        scheduler.scheduleWithFixedDelay(() -> {
            if (connected && ssh.isConnected()) {
                handler.post(this::fetchCpu);
                handler.post(this::fetchPing);
            }
        }, 2, 3, TimeUnit.SECONDS);

        scheduler.scheduleWithFixedDelay(() -> {
            if (connected && ssh.isConnected()) {
                handler.post(this::fetchStats);
            }
        }, 3, 10, TimeUnit.SECONDS);
    }

    private void stopAutoRefresh() {
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
    }

    private void fetchCpu() {
        if (!connected || !ssh.isConnected()) return;
        ssh.executeCommand(
                "top -bn1 -d0.2 | grep 'Cpu(s)' | tail -1 | awk '{print $2+$4}'",
                new SshManager.CommandCallback() {
                    @Override public void onOutput(String o) {
                        handler.post(() -> {
                            try {
                                float cpu = Float.parseFloat(o.trim());
                                int cpuInt = Math.round(cpu);
                                progressCpu.animate().setDuration(500).start();
                                progressCpu.setProgress(cpuInt);
                                tvCpu.setText(cpuInt + "%");
                            } catch (Exception ignored) {}
                        });
                    }
                    @Override public void onError(String e) {}
                });
    }

    private void fetchPing() {
        if (!connected || !ssh.isConnected()) return;
        final long start = System.currentTimeMillis();
        ssh.executeCommand("echo pong",
                new SshManager.CommandCallback() {
                    @Override public void onOutput(String o) {
                        long ms = System.currentTimeMillis() - start;
                        handler.post(() -> {
                            tvPing.setText(String.valueOf(ms));
                            if (ms < pingMin) { pingMin = ms; tvPingMin.setText(ms + "ms"); }
                            if (ms > pingMax) { pingMax = ms; tvPingMax.setText(ms + "ms"); }
                        });
                    }
                    @Override public void onError(String e) {
                        handler.post(() -> tvPing.setText("—"));
                    }
                });
    }

    private void fetchStats() {
        if (!connected || !ssh.isConnected()) return;

        ssh.executeCommand(
                "free -b | awk 'NR==2{printf \"%d %d\", $3, $2}'",
                new SshManager.CommandCallback() {
                    @Override public void onOutput(String o) {
                        handler.post(() -> {
                            try {
                                String[] p = o.trim().split("\\s+");
                                long used = Long.parseLong(p[0]);
                                long total = Long.parseLong(p[1]);
                                int pct = (int) (used * 100 / total);
                                progressRam.setProgress(pct);
                                tvRam.setText(pct + "%");
                                tvRamDetail.setVisibility(View.VISIBLE);
                                tvRamDetail.setText(fmtBytes(used) + " / " + fmtBytes(total));
                            } catch (Exception ignored) {}
                        });
                    }
                    @Override public void onError(String e) {}
                });

        ssh.executeCommand(
                "df -B1 / | awk 'NR==2{printf \"%d %d %s\", $3, $2, $5}'",
                new SshManager.CommandCallback() {
                    @Override public void onOutput(String o) {
                        handler.post(() -> {
                            try {
                                String[] p = o.trim().split("\\s+");
                                long used = Long.parseLong(p[0]);
                                long total = Long.parseLong(p[1]);
                                String pctStr = p[2].replace("%", "");
                                int pct = Integer.parseInt(pctStr);
                                progressDisk.setProgress(pct);
                                tvDisk.setText(pct + "%");
                                tvDiskDetail.setVisibility(View.VISIBLE);
                                tvDiskDetail.setText(fmtBytes(used) + " / " + fmtBytes(total));
                            } catch (Exception ignored) {}
                        });
                    }
                    @Override public void onError(String e) {}
                });

        ssh.executeCommand(
                "cat /proc/net/dev | awk 'NR>2{rx+=$2; tx+=$10} END{printf \"%d %d\", rx, tx}'",
                new SshManager.CommandCallback() {
                    @Override public void onOutput(String o) {
                        handler.post(() -> {
                            try {
                                String[] p = o.trim().split("\\s+");
                                long rx = Long.parseLong(p[0]);
                                long tx = Long.parseLong(p[1]);
                                long now = System.currentTimeMillis();
                                if (prevRx >= 0 && prevTime > 0) {
                                    double dt = (now - prevTime) / 1000.0;
                                    if (dt > 0) {
                                        long drx = rx - prevRx;
                                        long dtx = tx - prevTx;
                                        tvNetRx.setText(fmtSpeed(drx / dt));
                                        tvNetTx.setText(fmtSpeed(dtx / dt));
                                    }
                                } else {
                                    tvNetRx.setText(fmtBytes(rx));
                                    tvNetTx.setText(fmtBytes(tx));
                                }
                                prevRx = rx; prevTx = tx; prevTime = now;
                            } catch (Exception ignored) {}
                        });
                    }
                    @Override public void onError(String e) {}
                });

        ssh.executeCommand(
                "ss -s 2>/dev/null | head -1 | awk '{print $2}'",
                new SshManager.CommandCallback() {
                    @Override public void onOutput(String o) {
                        handler.post(() -> {
                            String v = o.trim();
                            if (!v.isEmpty()) tvNetConn.setText(v);
                        });
                    }
                    @Override public void onError(String e) {}
                });

        ssh.executeCommand("cat /proc/loadavg | awk '{print $1, $2, $3}'",
                new SshManager.CommandCallback() {
                    @Override public void onOutput(String o) {
                        handler.post(() -> {
                            try {
                                String[] p = o.trim().split("\\s+");
                                tvLoad1.setText(p[0]);
                                tvLoad5.setText(p[1]);
                                tvLoad15.setText(p[2]);
                            } catch (Exception ignored) {}
                        });
                    }
                    @Override public void onError(String e) {}
                });

        ssh.executeCommand(
                "echo \"OS:$(cat /etc/os-release 2>/dev/null | grep PRETTY_NAME | cut -d'\"' -f2)\";" +
                "echo \"KERNEL:$(uname -r)\";" +
                "echo \"HOSTNAME:$(hostname)\";" +
                "echo \"UPTIME:$(uptime -p 2>/dev/null || uptime)\";" +
                "echo \"CPU:$(grep 'model name' /proc/cpuinfo 2>/dev/null | head -1 | cut -d: -f2)\";" +
                "echo \"CORES:$(nproc 2>/dev/null || echo -)\";" +
                "echo \"PROCS:$(ps aux 2>/dev/null | wc -l)\";" +
                "echo \"IP:$(hostname -I 2>/dev/null | awk '{print $1}')\"",
                new SshManager.CommandCallback() {
                    @Override public void onOutput(String o) {
                        handler.post(() -> {
                            for (String line : o.split("\n")) {
                                if (line.startsWith("OS:")) rowOsV.setText(line.substring(3).trim());
                                else if (line.startsWith("KERNEL:")) rowKernelV.setText(line.substring(7).trim());
                                else if (line.startsWith("HOSTNAME:")) rowHostnameV.setText(line.substring(9).trim());
                                else if (line.startsWith("UPTIME:")) rowUptimeV.setText(line.substring(7).trim());
                                else if (line.startsWith("CPU:")) rowCpuModelV.setText(line.substring(4).trim());
                                else if (line.startsWith("CORES:")) rowCoresV.setText(line.substring(6).trim());
                                else if (line.startsWith("PROCS:")) rowProcsV.setText(line.substring(6).trim());
                                else if (line.startsWith("IP:")) rowIpV.setText(line.substring(3).trim());
                            }
                        });
                    }
                    @Override public void onError(String e) {}
                });

        ssh.executeCommand(
                "ps aux --sort=-%cpu 2>/dev/null | head -6",
                new SshManager.CommandCallback() {
                    @Override public void onOutput(String o) {
                        handler.post(() -> {
                            String trimmed = o.trim();
                            if (!trimmed.isEmpty()) {
                                topProcessesCard.setVisibility(View.VISIBLE);
                                tvTopProcesses.setText(trimmed);
                            }
                        });
                    }
                    @Override public void onError(String e) {}
                });
    }

    private String fmtBytes(long b) {
        if (b < 1024) return b + " B";
        if (b < 1024 * 1024) return String.format("%.1f KB", b / 1024.0);
        if (b < 1024L * 1024 * 1024) return String.format("%.1f MB", b / (1024.0 * 1024));
        return String.format("%.1f GB", b / (1024.0 * 1024 * 1024));
    }

    private String fmtSpeed(double bytesPerSec) {
        if (bytesPerSec < 1024) return String.format("%.0f B/s", bytesPerSec);
        if (bytesPerSec < 1024 * 1024) return String.format("%.1f KB/s", bytesPerSec / 1024);
        if (bytesPerSec < 1024L * 1024 * 1024) return String.format("%.1f MB/s", bytesPerSec / (1024 * 1024));
        return String.format("%.1f GB/s", bytesPerSec / (1024L * 1024 * 1024));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopAutoRefresh();
        boolean keepAlive = SettingsActivity.isKeepConnections(this);
        if (!keepAlive && ssh != null) {
            ConnectionManager.getInstance().remove(server.getId());
        }
    }
}
