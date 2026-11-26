package com.coderonov.serhelp.desktop.model;

import java.util.ArrayList;
import java.util.List;

public class TelemetryData {
    public Integer cpuPercent;
    public Integer ramPercent;
    public String ramDetail;
    public Integer diskPercent;
    public String diskDetail;
    public String netRx;
    public String netTx;
    public String netConn;
    public String load1;
    public String load5;
    public String load15;

    public String os;
    public String kernel;
    public String uptime;
    public String hostname;
    public String cpuModel;
    public String cores;
    public String procs;
    public String ip;

    public final List<ProcessItem> topProcesses = new ArrayList<>();
}
