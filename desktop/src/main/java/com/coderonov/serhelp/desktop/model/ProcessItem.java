package com.coderonov.serhelp.desktop.model;

public class ProcessItem {
    public final String pid;
    public final String name;
    public final String cpuLabel;
    public final String memLabel;
    public final int cpuPercent;
    public final float cpuSort;
    public final float memSort;

    public ProcessItem(String pid, String name, String cpuLabel, String memLabel,
                       int cpuPercent, float cpuSort, float memSort) {
        this.pid = pid;
        this.name = name;
        this.cpuLabel = cpuLabel;
        this.memLabel = memLabel;
        this.cpuPercent = cpuPercent;
        this.cpuSort = cpuSort;
        this.memSort = memSort;
    }
}
