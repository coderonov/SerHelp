package com.coderonov.serhelp;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.google.android.material.button.MaterialButton;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class ServerDetailActivity extends BaseActivity {

    private enum OsType { UNKNOWN, LINUX, WINDOWS, MACOS, BSD }

    private SshManager ssh;
    private ServerModel server;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ScheduledExecutorService scheduler;
    private boolean connected = false;
    private OsType remoteOs = OsType.UNKNOWN;
    private final AtomicBoolean isFetching = new AtomicBoolean(false);
    private long lastManualRefreshMs = 0;

    private TextView tvName, tvHost, tvStatus;
    private View viewStatus;
    private ProgressBar progressCpu, progressRam, progressDisk;
    private TextView tvCpu, tvRam, tvRamDetail, tvDisk, tvDiskDetail;
    private TextView tvNetTx, tvNetRx, tvNetConn;
    private TextView tvLoad1, tvLoad5, tvLoad15;
    private LinearLayout topProcessesCard, topProcessesContainer;
    private MaterialButton btnConnect, btnRefresh, btnProcesses;

    private TextView rowOsV, rowKernelV, rowUptimeV, rowHostnameV, rowCpuModelV, rowCoresV, rowProcsV, rowIpV;

    private TextView tvPing, tvPingMin, tvPingMax;
    private long pingMin = Long.MAX_VALUE, pingMax = 0;

    private long prevRx = -1, prevTx = -1;
    private long prevNetTime = 0;
    private long prevCpuTotal = -1, prevCpuIdle = -1;
    private boolean sysInfoLoaded = false;

    private static final DecelerateInterpolator DECEL = new DecelerateInterpolator();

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

        btnRefresh.setOnClickListener(v -> onManualRefresh());
        btnProcesses.setOnClickListener(v -> openProcesses());
        topProcessesCard.setOnClickListener(v -> openProcesses());

        ConnectionManager cm = ConnectionManager.getInstance();
        if (cm.isConnected(server.getId())) {
            ssh = cm.get(server.getId());
            connected = true;
            setStatus(getString(R.string.connected_to, server.getHost()), 0xFF4ADE80, R.drawable.bg_status_online);
            btnConnect.setText(R.string.disconnect);
            showRefreshButtonAnimated();
            detectOsAndFetch();
        } else {
            connectSsh();
        }
    }

    private void openProcesses() {
        Intent i = new Intent(this, ProcessesActivity.class);
        i.putExtra("server_id", server.getId());
        i.putExtra("remote_os", remoteOs.name());
        startActivity(i);
    }

    private void onManualRefresh() {
        long now = System.currentTimeMillis();
        if (now - lastManualRefreshMs < 1200) return;
        lastManualRefreshMs = now;

        sysInfoLoaded = false;
        fetchAllStats(true);
    }

    private void showRefreshButtonAnimated() {
        if (btnRefresh.getVisibility() != View.VISIBLE) {
            btnRefresh.setAlpha(0f);
            btnRefresh.setScaleX(0.85f);
            btnRefresh.setScaleY(0.85f);
            btnRefresh.setVisibility(View.VISIBLE);
            btnRefresh.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(250)
                    .setInterpolator(DECEL)
                    .start();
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
        topProcessesContainer = findViewById(R.id.topProcessesContainer);
        topProcessesCard = findViewById(R.id.topProcessesCard);
        btnConnect = findViewById(R.id.btnConnect);
        btnRefresh = findViewById(R.id.btnRefresh);
        btnProcesses = findViewById(R.id.btnProcesses);

        rowOsV = findViewById(R.id.rowOs).findViewById(R.id.tvValue);
        rowKernelV = findViewById(R.id.rowKernel).findViewById(R.id.tvValue);
        rowUptimeV = findViewById(R.id.rowUptime).findViewById(R.id.tvValue);
        rowHostnameV = findViewById(R.id.rowHostname).findViewById(R.id.tvValue);
        rowCpuModelV = findViewById(R.id.rowCpuModel).findViewById(R.id.tvValue);
        rowCoresV = findViewById(R.id.rowCores).findViewById(R.id.tvValue);
        rowProcsV = findViewById(R.id.rowProcs).findViewById(R.id.tvValue);
        rowIpV = findViewById(R.id.rowIp).findViewById(R.id.tvValue);

        tvPing = findViewById(R.id.tvPing);
        tvPingMin = findViewById(R.id.tvPingMin);
        tvPingMax = findViewById(R.id.tvPingMax);
    }

    private void setupLabels() {
        setRowLabel(R.id.rowOs, getString(R.string.label_os));
        setRowLabel(R.id.rowKernel, getString(R.string.label_kernel));
        setRowLabel(R.id.rowUptime, getString(R.string.label_uptime));
        setRowLabel(R.id.rowHostname, getString(R.string.label_hostname));
        setRowLabel(R.id.rowCpuModel, getString(R.string.label_cpu));
        setRowLabel(R.id.rowCores, getString(R.string.label_cores));
        setRowLabel(R.id.rowProcs, getString(R.string.label_procs));
        setRowLabel(R.id.rowIp, getString(R.string.label_ip));
    }

    private void setRowLabel(int rowId, String label) {
        View row = findViewById(rowId);
        if (row != null) {
            TextView tv = row.findViewById(R.id.tvLabel);
            if (tv != null) tv.setText(label);
        }
    }

    private void connectSsh() {
        setStatus(getString(R.string.connecting), 0xFFFBBF24, R.drawable.bg_status_connecting);
        btnConnect.setEnabled(false);

        ssh = ConnectionManager.getInstance().getOrCreate(server.getId());

        ssh.connect(server.getHost(), server.getPort(), server.getUsername(), server.getPassword(),
                new SshManager.ConnectCallback() {
                    @Override
                    public void onConnected() {
                        handler.post(() -> {
                            connected = true;
                            remoteOs = OsType.UNKNOWN;
                            sysInfoLoaded = false;
                            prevCpuTotal = -1;
                            prevCpuIdle = -1;
                            setStatus(getString(R.string.connected_to, server.getHost()), 0xFF4ADE80, R.drawable.bg_status_online);
                            btnConnect.setText(R.string.disconnect);
                            btnConnect.setEnabled(true);
                            showRefreshButtonAnimated();
                            detectOsAndFetch();
                        });
                    }

                    @Override
                    public void onError(String error) {
                        handler.post(() -> {
                            connected = false;
                            setStatus(getString(R.string.error_prefix, error), 0xFFFB7185, R.drawable.bg_status_offline);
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
        remoteOs = OsType.UNKNOWN;
        sysInfoLoaded = false;
        isFetching.set(false);
        setStatus(getString(R.string.disconnected), 0xFF94A3B8, R.drawable.bg_status_offline);
        btnConnect.setText(R.string.connect);
        btnRefresh.setVisibility(View.GONE);
        prevRx = -1;
        prevTx = -1;
        prevNetTime = 0;
        prevCpuTotal = -1;
        prevCpuIdle = -1;
        pingMin = Long.MAX_VALUE;
        pingMax = 0;
        tvPing.setText("—");
        tvPingMin.setText("—");
        tvPingMax.setText("—");
    }

    private void setStatus(String text, int color, int dotRes) {
        tvStatus.setText(text);
        tvStatus.setTextColor(color);
        viewStatus.setBackgroundResource(dotRes);
    }

    private void detectOsAndFetch() {
        if (!connected || ssh == null || !ssh.isConnected()) return;
        ssh.executeCommand("uname -s 2>/dev/null || uname -s 2>nul || ver", new SshManager.CommandCallback() {
            @Override
            public void onOutput(String output) {
                String lower = output.toLowerCase(Locale.US);
                if (lower.contains("linux")) remoteOs = OsType.LINUX;
                else if (lower.contains("darwin")) remoteOs = OsType.MACOS;
                else if (lower.contains("bsd")) remoteOs = OsType.BSD;
                else remoteOs = OsType.WINDOWS;

                handler.post(() -> {
                    fetchAllStats(true);
                    startAutoRefresh();
                });
            }

            @Override
            public void onError(String error) {
                remoteOs = OsType.LINUX;
                handler.post(() -> {
                    fetchAllStats(true);
                    startAutoRefresh();
                });
            }
        });
    }

    private void startAutoRefresh() {
        stopAutoRefresh();
        scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleWithFixedDelay(() -> {
            if (connected && ssh != null && ssh.isConnected()) {
                fetchAllStats(false);
            }
        }, 5, 5, TimeUnit.SECONDS);
    }

    private void stopAutoRefresh() {
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
    }

    private void fetchAllStats(boolean includeSysInfo) {
        if (!connected || ssh == null || !ssh.isConnected()) return;
        if (!isFetching.compareAndSet(false, true)) return;

        boolean fetchFull = includeSysInfo || !sysInfoLoaded;
        String cmd = buildTelemetryCommand(fetchFull);
        final long startMs = System.currentTimeMillis();

        ssh.executeCommand(cmd, new SshManager.CommandCallback() {
            @Override
            public void onOutput(String output) {
                long pingMs = System.currentTimeMillis() - startMs;
                handler.post(() -> {
                    isFetching.set(false);
                    updatePingUi(pingMs);
                    parseAndApplyTelemetry(output);
                    if (fetchFull) sysInfoLoaded = true;
                });
            }

            @Override
            public void onError(String error) {
                handler.post(() -> {
                    isFetching.set(false);
                    tvPing.setText("—");
                });
            }
        });
    }

    private String buildTelemetryCommand(boolean includeSysInfo) {
        switch (remoteOs) {
            case WINDOWS:
                return buildWindowsCommand(includeSysInfo);
            case MACOS:
                return buildMacCommand(includeSysInfo);
            case BSD:
            case LINUX:
            default:
                return buildLinuxCommand(includeSysInfo);
        }
    }

    private String buildLinuxCommand(boolean includeSysInfo) {
        StringBuilder sb = new StringBuilder();
        sb.append("printf 'CPUSTAT:'; head -n1 /proc/stat 2>/dev/null; ");
        sb.append("printf 'MEM:'; awk '/^MemTotal:/{t=$2} /^MemAvailable:/{a=$2} /^MemFree:/{f=$2} /^Buffers:/{b=$2} /^Cached:/{c=$2} END{if(t>0){av=(a>0)?a:(f+b+c); printf \"%d %d\\n\", (t-av)*1024, t*1024}}' /proc/meminfo 2>/dev/null; ");
        sb.append("printf 'DISK:'; df -kP / 2>/dev/null | awk 'NR==2{printf \"%.0f %.0f %s\\n\", $3*1024, $2*1024, $5}'; ");
        sb.append("printf 'NET:'; awk 'NR>2 && $1!=\"lo:\"{rx+=$2; tx+=$10} END{printf \"%.0f %.0f\\n\", rx, tx}' /proc/net/dev 2>/dev/null; ");
        sb.append("printf 'CONN:'; awk 'NR>1{c++} END{print c+0}' /proc/net/tcp /proc/net/tcp6 2>/dev/null; ");
        sb.append("printf 'LOAD:'; awk '{print $1,$2,$3}' /proc/loadavg 2>/dev/null; ");
        if (includeSysInfo) {
            sb.append("printf 'OS:'; (grep -m1 PRETTY_NAME /etc/os-release 2>/dev/null | cut -d'\"' -f2 || uname -s); ");
            sb.append("printf 'KERNEL:'; uname -r; ");
            sb.append("printf 'HOSTNAME:'; hostname; ");
            sb.append("printf 'UPTIME:'; (uptime -p 2>/dev/null || uptime | awk -F'up ' '{print $2}' | cut -d',' -f1); ");
            sb.append("printf 'CPU_MODEL:'; (grep -m1 'model name' /proc/cpuinfo 2>/dev/null | cut -d: -f2 || echo '-'); ");
            sb.append("printf 'CORES:'; (nproc 2>/dev/null || grep -c ^processor /proc/cpuinfo 2>/dev/null || echo '-'); ");
            sb.append("printf 'PROCS:'; ls -d /proc/[0-9]* 2>/dev/null | wc -l; ");
            sb.append("printf 'IP:'; (hostname -I 2>/dev/null | awk '{print $1}' || ip route get 1 2>/dev/null | awk '{print $7;exit}'); ");
        }
        sb.append("echo 'TOP_BEGIN'; ps -eo pid,comm,%cpu,%mem --sort=-%cpu 2>/dev/null | head -n 6; echo 'TOP_END'");
        return sb.toString();
    }

    private String buildMacCommand(boolean includeSysInfo) {
        StringBuilder sb = new StringBuilder();
        sb.append("printf 'CPU_PCT:'; top -l 1 -n 0 2>/dev/null | awk -F'[:,%]' '/CPU usage/{printf \"%.0f\\n\", $2+$4}'; ");
        sb.append("printf 'MEM:'; vm_stat 2>/dev/null | awk -v tot=$(sysctl -n hw.memsize 2>/dev/null) '/Pages active/{a=$3} /Pages wired/{w=$4} END{gsub(/\\./,\"\",a); gsub(/\\./,\"\",w); u=(a+w)*4096; printf \"%.0f %.0f\\n\", u, tot}'; ");
        sb.append("printf 'DISK:'; df -k / 2>/dev/null | awk 'NR==2{printf \"%.0f %.0f %s\\n\", $3*1024, $2*1024, $5}'; ");
        sb.append("printf 'LOAD:'; sysctl -n vm.loadavg 2>/dev/null | tr -d '{}' | awk '{print $1,$2,$3}'; ");
        if (includeSysInfo) {
            sb.append("printf 'OS:'; echo \"$(sw_vers -productName 2>/dev/null) $(sw_vers -productVersion 2>/dev/null)\"; ");
            sb.append("printf 'KERNEL:'; uname -r; ");
            sb.append("printf 'HOSTNAME:'; hostname; ");
            sb.append("printf 'UPTIME:'; uptime | awk -F'up ' '{print $2}' | cut -d',' -f1; ");
            sb.append("printf 'CPU_MODEL:'; sysctl -n machdep.cpu.brand_string 2>/dev/null; ");
            sb.append("printf 'CORES:'; sysctl -n hw.ncpu 2>/dev/null; ");
            sb.append("printf 'PROCS:'; ps -ax 2>/dev/null | wc -l; ");
            sb.append("printf 'IP:'; ipconfig getifaddr en0 2>/dev/null || echo '-'; ");
            sb.append("echo 'TOP_BEGIN'; ps -arcwwwxo pid,comm,%cpu,%mem 2>/dev/null | head -n 6; echo 'TOP_END'");
        }
        return sb.toString();
    }

    private String buildWindowsCommand(boolean includeSysInfo) {
        StringBuilder ps = new StringBuilder();
        ps.append("$c=(Get-CimInstance Win32_Processor | Measure-Object -Property LoadPercentage -Average).Average;");
        ps.append("Write-Output \"CPU_PCT:$([math]::Round($c))\";");
        ps.append("$o=Get-CimInstance Win32_OperatingSystem;");
        ps.append("$t=$o.TotalVisibleMemorySize*1024;$f=$o.FreePhysicalMemory*1024;");
        ps.append("Write-Output \"MEM:$($t-$f) $t\";");
        ps.append("$d=Get-CimInstance Win32_LogicalDisk -Filter \"DeviceID='C:'\";");
        ps.append("if($d){$du=$d.Size-$d.FreeSpace;$dp=[math]::Round($du*100/$d.Size);Write-Output \"DISK:$du $($d.Size) $dp%\"};");
        ps.append("$n=Get-NetAdapterStatistics | Measure-Object -Property ReceivedBytes,SentBytes -Sum;");
        ps.append("Write-Output \"NET:$($n[0].Sum) $($n[1].Sum)\";");
        ps.append("$cn=(Get-NetTCPConnection -State Established -EA SilentlyContinue).Count;");
        ps.append("Write-Output \"CONN:$cn\";");
        if (includeSysInfo) {
            ps.append("Write-Output \"OS:$($o.Caption)\";");
            ps.append("Write-Output \"KERNEL:$($o.Version)\";");
            ps.append("Write-Output \"HOSTNAME:$env:COMPUTERNAME\";");
            ps.append("$up=(Get-Date)-$o.LastBootUpTime;");
            ps.append("Write-Output \"UPTIME:$($up.Days)d $($up.Hours)h $($up.Minutes)m\";");
            ps.append("$cpu=(Get-CimInstance Win32_Processor | Select-Object -First 1);");
            ps.append("Write-Output \"CPU_MODEL:$($cpu.Name)\";");
            ps.append("Write-Output \"CORES:$($env:NUMBER_OF_PROCESSORS)\";");
            ps.append("Write-Output \"PROCS:$((Get-Process).Count)\";");
            ps.append("$ip=(Get-NetIPAddress -AddressFamily IPv4 | Where-Object {$_.IPAddress -ne '127.0.0.1'} | Select-Object -First 1).IPAddress;");
            ps.append("Write-Output \"IP:$ip\";");
            ps.append("Write-Output 'TOP_BEGIN';");
            ps.append("Get-Process | Sort-Object CPU -Descending | Select-Object -First 5 | ForEach-Object { \"$($_.Id)|$($_.ProcessName)|$([math]::Round($_.CPU,1))|$([math]::Round($_.WorkingSet64/1MB,0))MB\" };");
            ps.append("Write-Output 'TOP_END';");
        }
        return "powershell -NoProfile -NonInteractive -Command \"" + ps.toString().replace("\"", "\\\"") + "\"";
    }

    private void updatePingUi(long ms) {
        tvPing.setText(String.valueOf(ms));
        if (ms < pingMin) {
            pingMin = ms;
            tvPingMin.setText(ms + "ms");
        }
        if (ms > pingMax) {
            pingMax = ms;
            tvPingMax.setText(ms + "ms");
        }
    }

    private void parseAndApplyTelemetry(String output) {
        if (output == null || output.isEmpty()) return;
        String[] lines = output.split("\r?\n");
        boolean inTop = false;
        StringBuilder topSb = new StringBuilder();

        for (String raw : lines) {
            String line = raw.trim();
            if (line.equals("TOP_BEGIN")) {
                inTop = true;
                continue;
            }
            if (line.equals("TOP_END")) {
                inTop = false;
                continue;
            }
            if (inTop) {
                if (!line.isEmpty()) {
                    if (topSb.length() > 0) topSb.append("\n");
                    topSb.append(raw);
                }
                continue;
            }

            if (line.startsWith("CPUSTAT:")) {
                parseProcStat(line.substring(8).trim());
            } else if (line.startsWith("CPU_PCT:")) {
                try {
                    int pct = Math.max(0, Math.min(100, Math.round(Float.parseFloat(line.substring(8).trim()))));
                    animateProgress(progressCpu, pct);
                    tvCpu.setText(pct + "%");
                } catch (Exception ignored) {}
            } else if (line.startsWith("MEM:")) {
                try {
                    String[] p = line.substring(4).trim().split("\\s+");
                    long used = (long) Double.parseDouble(p[0]);
                    long total = (long) Double.parseDouble(p[1]);
                    if (total > 0) {
                        int pct = (int) Math.max(0, Math.min(100, used * 100 / total));
                        animateProgress(progressRam, pct);
                        tvRam.setText(pct + "%");
                        tvRamDetail.setVisibility(View.VISIBLE);
                        tvRamDetail.setText(fmtBytes(used) + " / " + fmtBytes(total));
                    }
                } catch (Exception ignored) {}
            } else if (line.startsWith("DISK:")) {
                try {
                    String[] p = line.substring(5).trim().split("\\s+");
                    long used = (long) Double.parseDouble(p[0]);
                    long total = (long) Double.parseDouble(p[1]);
                    int pct = Integer.parseInt(p[2].replace("%", ""));
                    animateProgress(progressDisk, Math.max(0, Math.min(100, pct)));
                    tvDisk.setText(pct + "%");
                    tvDiskDetail.setVisibility(View.VISIBLE);
                    tvDiskDetail.setText(fmtBytes(used) + " / " + fmtBytes(total));
                } catch (Exception ignored) {}
            } else if (line.startsWith("NET:")) {
                try {
                    String[] p = line.substring(4).trim().split("\\s+");
                    long rx = (long) Double.parseDouble(p[0]);
                    long tx = (long) Double.parseDouble(p[1]);
                    long now = System.currentTimeMillis();
                    if (prevRx >= 0 && prevNetTime > 0) {
                        double dt = (now - prevNetTime) / 1000.0;
                        if (dt > 0) {
                            tvNetRx.setText(fmtSpeed(Math.max(0, rx - prevRx) / dt));
                            tvNetTx.setText(fmtSpeed(Math.max(0, tx - prevTx) / dt));
                        }
                    } else {
                        tvNetRx.setText(fmtBytes(rx));
                        tvNetTx.setText(fmtBytes(tx));
                    }
                    prevRx = rx;
                    prevTx = tx;
                    prevNetTime = now;
                } catch (Exception ignored) {}
            } else if (line.startsWith("CONN:")) {
                String v = line.substring(5).trim();
                if (!v.isEmpty()) tvNetConn.setText(v);
            } else if (line.startsWith("LOAD:")) {
                try {
                    String[] p = line.substring(5).trim().split("\\s+");
                    if (p.length >= 3) {
                        tvLoad1.setText(p[0]);
                        tvLoad5.setText(p[1]);
                        tvLoad15.setText(p[2]);
                    }
                } catch (Exception ignored) {}
            } else if (line.startsWith("OS:")) {
                setNonEmpty(rowOsV, line.substring(3).trim());
            } else if (line.startsWith("KERNEL:")) {
                setNonEmpty(rowKernelV, line.substring(7).trim());
            } else if (line.startsWith("HOSTNAME:")) {
                setNonEmpty(rowHostnameV, line.substring(9).trim());
            } else if (line.startsWith("UPTIME:")) {
                setNonEmpty(rowUptimeV, line.substring(7).trim());
            } else if (line.startsWith("CPU_MODEL:")) {
                setNonEmpty(rowCpuModelV, line.substring(10).trim());
            } else if (line.startsWith("CORES:")) {
                setNonEmpty(rowCoresV, line.substring(6).trim());
            } else if (line.startsWith("PROCS:")) {
                setNonEmpty(rowProcsV, line.substring(6).trim());
            } else if (line.startsWith("IP:")) {
                setNonEmpty(rowIpV, line.substring(3).trim());
            }
        }

        String topStr = topSb.toString().trim();
        if (!topStr.isEmpty()) {
            renderTopProcesses(topStr);
        }
    }

    private void renderTopProcesses(String raw) {
        List<String[]> items = new ArrayList<>();
        for (String line : raw.split("\r?\n")) {
            String t = line.trim();
            if (t.isEmpty() || t.toUpperCase(Locale.US).startsWith("PID")) continue;
            if (t.contains("|")) {
                String[] parts = t.split("\\|");
                if (parts.length >= 4) {
                    items.add(new String[]{parts[1].trim(), parts[0].trim(), parts[2].trim() + "s", parts[3].trim(), parts[2].trim()});
                }
            } else {
                String[] parts = t.split("\\s+");
                if (parts.length >= 4) {
                    String pid = parts[0];
                    String mem = parts[parts.length - 1];
                    String cpu = parts[parts.length - 2];
                    StringBuilder name = new StringBuilder();
                    for (int i = 1; i < parts.length - 2; i++) {
                        if (name.length() > 0) name.append(" ");
                        name.append(parts[i]);
                    }
                    items.add(new String[]{name.toString(), pid, cpu + "%", mem + "%", cpu});
                }
            }
            if (items.size() >= 5) break;
        }
        if (items.isEmpty()) return;

        if (topProcessesCard.getVisibility() != View.VISIBLE) {
            topProcessesCard.setAlpha(0f);
            topProcessesCard.setVisibility(View.VISIBLE);
            topProcessesCard.animate().alpha(1f).setDuration(280).setInterpolator(DECEL).start();
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        while (topProcessesContainer.getChildCount() > items.size()) {
            topProcessesContainer.removeViewAt(topProcessesContainer.getChildCount() - 1);
        }
        for (int i = 0; i < items.size(); i++) {
            String[] p = items.get(i);
            View row;
            if (i < topProcessesContainer.getChildCount()) {
                row = topProcessesContainer.getChildAt(i);
            } else {
                row = inflater.inflate(R.layout.row_process, topProcessesContainer, false);
                row.setAlpha(0f);
                row.setTranslationY(12f);
                topProcessesContainer.addView(row);
                row.animate().alpha(1f).translationY(0f).setDuration(240).setStartDelay(i * 40L).setInterpolator(DECEL).start();
            }

            TextView tvName = row.findViewById(R.id.tvProcName);
            TextView tvPid = row.findViewById(R.id.tvProcPid);
            TextView tvCpu = row.findViewById(R.id.tvProcCpu);
            TextView tvMem = row.findViewById(R.id.tvProcMem);
            ProgressBar bar = row.findViewById(R.id.progressProcCpu);

            tvName.setText(p[0]);
            tvPid.setText("PID " + p[1]);
            tvCpu.setText("CPU " + p[2]);
            tvMem.setText("RAM " + p[3]);

            int cpuVal = 0;
            try {
                cpuVal = Math.max(0, Math.min(100, Math.round(Float.parseFloat(p[4]))));
            } catch (Exception ignored) {}

            int color = cpuVal >= 70 ? 0xFFFB7185 : (cpuVal >= 30 ? 0xFFFBBF24 : 0xFF4ADE80);
            tvCpu.setTextColor(color);
            bar.setProgressTintList(android.content.res.ColorStateList.valueOf(color));
            animateProgress(bar, cpuVal);
        }
    }

    private void parseProcStat(String statLine) {
        try {
            String[] p = statLine.split("\\s+");
            if (p.length < 5 || !p[0].equals("cpu")) return;
            long user = Long.parseLong(p[1]);
            long nice = Long.parseLong(p[2]);
            long system = Long.parseLong(p[3]);
            long idle = Long.parseLong(p[4]);
            long iowait = p.length > 5 ? Long.parseLong(p[5]) : 0;
            long irq = p.length > 6 ? Long.parseLong(p[6]) : 0;
            long softirq = p.length > 7 ? Long.parseLong(p[7]) : 0;
            long steal = p.length > 8 ? Long.parseLong(p[8]) : 0;

            long idleAll = idle + iowait;
            long total = user + nice + system + idleAll + irq + softirq + steal;

            if (prevCpuTotal > 0 && total > prevCpuTotal) {
                long diffTotal = total - prevCpuTotal;
                long diffIdle = idleAll - prevCpuIdle;
                int pct = (int) Math.max(0, Math.min(100, (diffTotal - diffIdle) * 100 / diffTotal));
                animateProgress(progressCpu, pct);
                tvCpu.setText(pct + "%");
            }
            prevCpuTotal = total;
            prevCpuIdle = idleAll;
        } catch (Exception ignored) {}
    }

    private void animateProgress(ProgressBar bar, int target) {
        int current = bar.getProgress();
        if (current == target) return;
        ObjectAnimator anim = ObjectAnimator.ofInt(bar, "progress", current, target);
        anim.setDuration(450);
        anim.setInterpolator(DECEL);
        anim.start();
    }

    private void setNonEmpty(TextView tv, String val) {
        if (val != null && !val.isEmpty()) {
            tv.setText(val);
        }
    }

    private String fmtBytes(long b) {
        if (b < 1024) return b + " B";
        if (b < 1024 * 1024) return String.format(Locale.US, "%.1f KB", b / 1024.0);
        if (b < 1024L * 1024 * 1024) return String.format(Locale.US, "%.1f MB", b / (1024.0 * 1024));
        return String.format(Locale.US, "%.1f GB", b / (1024.0 * 1024 * 1024));
    }

    private String fmtSpeed(double bytesPerSec) {
        if (bytesPerSec < 1024) return String.format(Locale.US, "%.0f B/s", bytesPerSec);
        if (bytesPerSec < 1024 * 1024) return String.format(Locale.US, "%.1f KB/s", bytesPerSec / 1024);
        if (bytesPerSec < 1024L * 1024 * 1024) return String.format(Locale.US, "%.1f MB/s", bytesPerSec / (1024 * 1024));
        return String.format(Locale.US, "%.1f GB/s", bytesPerSec / (1024L * 1024 * 1024));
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
