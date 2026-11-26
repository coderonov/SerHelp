package com.coderonov.serhelp.desktop.ssh;

import com.coderonov.serhelp.desktop.model.ProcessItem;
import com.coderonov.serhelp.desktop.model.TelemetryData;

import java.util.Locale;

public class TelemetryParser {
    public enum OsType { UNKNOWN, LINUX, WINDOWS, MACOS, BSD }

    private long prevRx = -1, prevTx = -1, prevNetTime = 0;
    private long prevCpuTotal = -1, prevCpuIdle = -1;

    public void reset() {
        prevRx = -1;
        prevTx = -1;
        prevNetTime = 0;
        prevCpuTotal = -1;
        prevCpuIdle = -1;
    }

    public static OsType detectOs(String output) {
        if (output == null) return OsType.LINUX;
        String lower = output.toLowerCase(Locale.US);
        if (lower.contains("linux")) return OsType.LINUX;
        if (lower.contains("darwin")) return OsType.MACOS;
        if (lower.contains("bsd")) return OsType.BSD;
        return OsType.WINDOWS;
    }

    public static String buildCommand(OsType os, boolean includeSysInfo) {
        return switch (os) {
            case WINDOWS -> buildWindowsCommand(includeSysInfo);
            case MACOS -> buildMacCommand(includeSysInfo);
            default -> buildLinuxCommand(includeSysInfo);
        };
    }

    private static String buildLinuxCommand(boolean includeSysInfo) {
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

    private static String buildMacCommand(boolean includeSysInfo) {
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

    private static String buildWindowsCommand(boolean includeSysInfo) {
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

    public TelemetryData parse(String output) {
        TelemetryData data = new TelemetryData();
        if (output == null || output.isEmpty()) return data;

        boolean inTop = false;
        StringBuilder topSb = new StringBuilder();

        for (String raw : output.split("\r?\n")) {
            String line = raw.trim();
            if ("TOP_BEGIN".equals(line)) { inTop = true; continue; }
            if ("TOP_END".equals(line)) { inTop = false; continue; }
            if (inTop) {
                if (!line.isEmpty()) {
                    if (topSb.length() > 0) topSb.append("\n");
                    topSb.append(raw);
                }
                continue;
            }

            if (line.startsWith("CPUSTAT:")) {
                data.cpuPercent = parseProcStat(line.substring(8).trim());
            } else if (line.startsWith("CPU_PCT:")) {
                try {
                    data.cpuPercent = Math.max(0, Math.min(100, Math.round(Float.parseFloat(line.substring(8).trim()))));
                } catch (Exception ignored) {}
            } else if (line.startsWith("MEM:")) {
                try {
                    String[] p = line.substring(4).trim().split("\\s+");
                    long used = (long) Double.parseDouble(p[0]);
                    long total = (long) Double.parseDouble(p[1]);
                    if (total > 0) {
                        data.ramPercent = (int) Math.max(0, Math.min(100, used * 100 / total));
                        data.ramDetail = fmtBytes(used) + " / " + fmtBytes(total);
                    }
                } catch (Exception ignored) {}
            } else if (line.startsWith("DISK:")) {
                try {
                    String[] p = line.substring(5).trim().split("\\s+");
                    long used = (long) Double.parseDouble(p[0]);
                    long total = (long) Double.parseDouble(p[1]);
                    int pct = Integer.parseInt(p[2].replace("%", ""));
                    data.diskPercent = Math.max(0, Math.min(100, pct));
                    data.diskDetail = fmtBytes(used) + " / " + fmtBytes(total);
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
                            data.netRx = fmtSpeed(Math.max(0, rx - prevRx) / dt);
                            data.netTx = fmtSpeed(Math.max(0, tx - prevTx) / dt);
                        }
                    } else {
                        data.netRx = fmtBytes(rx);
                        data.netTx = fmtBytes(tx);
                    }
                    prevRx = rx;
                    prevTx = tx;
                    prevNetTime = now;
                } catch (Exception ignored) {}
            } else if (line.startsWith("CONN:")) {
                String v = line.substring(5).trim();
                if (!v.isEmpty()) data.netConn = v;
            } else if (line.startsWith("LOAD:")) {
                String[] p = line.substring(5).trim().split("\\s+");
                if (p.length >= 3) {
                    data.load1 = p[0];
                    data.load5 = p[1];
                    data.load15 = p[2];
                }
            } else if (line.startsWith("OS:")) {
                data.os = nonEmpty(line.substring(3));
            } else if (line.startsWith("KERNEL:")) {
                data.kernel = nonEmpty(line.substring(7));
            } else if (line.startsWith("HOSTNAME:")) {
                data.hostname = nonEmpty(line.substring(9));
            } else if (line.startsWith("UPTIME:")) {
                data.uptime = nonEmpty(line.substring(7));
            } else if (line.startsWith("CPU_MODEL:")) {
                data.cpuModel = nonEmpty(line.substring(10));
            } else if (line.startsWith("CORES:")) {
                data.cores = nonEmpty(line.substring(6));
            } else if (line.startsWith("PROCS:")) {
                data.procs = nonEmpty(line.substring(6));
            } else if (line.startsWith("IP:")) {
                data.ip = nonEmpty(line.substring(3));
            }
        }

        String topStr = topSb.toString().trim();
        if (!topStr.isEmpty()) {
            parseTopProcesses(topStr, data);
        }
        return data;
    }

    private Integer parseProcStat(String statLine) {
        try {
            String[] p = statLine.split("\\s+");
            if (p.length < 5 || !p[0].equals("cpu")) return null;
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

            Integer pct = null;
            if (prevCpuTotal > 0 && total > prevCpuTotal) {
                long diffTotal = total - prevCpuTotal;
                long diffIdle = idleAll - prevCpuIdle;
                pct = (int) Math.max(0, Math.min(100, (diffTotal - diffIdle) * 100 / diffTotal));
            }
            prevCpuTotal = total;
            prevCpuIdle = idleAll;
            return pct;
        } catch (Exception e) {
            return null;
        }
    }

    private void parseTopProcesses(String raw, TelemetryData data) {
        for (String line : raw.split("\r?\n")) {
            String t = line.trim();
            if (t.isEmpty() || t.toUpperCase(Locale.US).startsWith("PID")) continue;
            if (t.contains("|")) {
                String[] parts = t.split("\\|");
                if (parts.length >= 4) {
                    float cpu = parseFloat(parts[2]);
                    int pct = Math.max(0, Math.min(100, Math.round(cpu)));
                    data.topProcesses.add(new ProcessItem(
                            parts[0].trim(), parts[1].trim(), parts[2].trim() + "s", parts[3].trim(), pct, cpu, 0));
                }
            } else {
                String[] parts = t.split("\\s+");
                if (parts.length >= 4) {
                    String pid = parts[0];
                    String mem = parts[parts.length - 1];
                    String cpuStr = parts[parts.length - 2];
                    StringBuilder name = new StringBuilder();
                    for (int i = 1; i < parts.length - 2; i++) {
                        if (name.length() > 0) name.append(" ");
                        name.append(parts[i]);
                    }
                    float cpu = parseFloat(cpuStr);
                    int pct = Math.max(0, Math.min(100, Math.round(cpu)));
                    data.topProcesses.add(new ProcessItem(
                            pid, name.toString(), cpuStr + "%", mem + "%", pct, cpu, parseFloat(mem)));
                }
            }
            if (data.topProcesses.size() >= 5) break;
        }
    }

    private static String nonEmpty(String s) {
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static float parseFloat(String s) {
        try {
            return Float.parseFloat(s.trim().replace(",", "."));
        } catch (Exception e) {
            return 0f;
        }
    }

    public static String fmtBytes(long b) {
        if (b < 1024) return b + " B";
        if (b < 1024 * 1024) return String.format(Locale.US, "%.1f KB", b / 1024.0);
        if (b < 1024L * 1024 * 1024) return String.format(Locale.US, "%.1f MB", b / (1024.0 * 1024));
        return String.format(Locale.US, "%.1f GB", b / (1024.0 * 1024 * 1024));
    }

    public static String fmtSpeed(double bytesPerSec) {
        if (bytesPerSec < 1024) return String.format(Locale.US, "%.0f B/s", bytesPerSec);
        if (bytesPerSec < 1024 * 1024) return String.format(Locale.US, "%.1f KB/s", bytesPerSec / 1024);
        if (bytesPerSec < 1024L * 1024 * 1024) return String.format(Locale.US, "%.1f MB/s", bytesPerSec / (1024 * 1024));
        return String.format(Locale.US, "%.1f GB/s", bytesPerSec / (1024L * 1024 * 1024));
    }
}
