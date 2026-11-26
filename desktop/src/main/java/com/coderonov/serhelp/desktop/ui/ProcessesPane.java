package com.coderonov.serhelp.desktop.ui;

import com.coderonov.serhelp.desktop.i18n.I18n;
import com.coderonov.serhelp.desktop.model.ProcessItem;
import com.coderonov.serhelp.desktop.ssh.ProcessFetcher;
import com.coderonov.serhelp.desktop.ssh.SshManager;
import com.coderonov.serhelp.desktop.ssh.TelemetryParser;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class ProcessesPane extends VBox {
    private final TextField searchField = new TextField();
    private final Button btnSortCpu = new Button();
    private final Button btnSortRam = new Button();
    private final Label lblCount = new Label();
    private final VBox listContainer = new VBox(2);

    private final List<ProcessItem> allItems = new ArrayList<>();
    private boolean sortByRam = false;
    private String searchQuery = "";
    private SshManager ssh;
    private TelemetryParser.OsType remoteOs = TelemetryParser.OsType.LINUX;
    private ScheduledExecutorService scheduler;
    private final AtomicBoolean isFetching = new AtomicBoolean(false);

    public ProcessesPane() {
        setSpacing(8);
        setPadding(new Insets(10, 14, 14, 14));

        searchField.getStyleClass().add("input-dark");
        searchField.setPrefHeight(38);
        searchField.textProperty().addListener((obs, ov, nv) -> {
            searchQuery = nv != null ? nv.trim().toLowerCase(Locale.US) : "";
            applyFilterAndSort();
        });

        btnSortCpu.setOnAction(e -> {
            if (sortByRam) {
                sortByRam = false;
                updateSortButtons();
                applyFilterAndSort();
                fetchProcesses();
            }
        });

        btnSortRam.setOnAction(e -> {
            if (!sortByRam) {
                sortByRam = true;
                updateSortButtons();
                applyFilterAndSort();
                fetchProcesses();
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        lblCount.setStyle("-fx-font-size: 11px; -fx-font-family: 'Consolas', monospace; -fx-text-fill: #64748B;");

        HBox sortRow = new HBox(6, btnSortCpu, btnSortRam, spacer, lblCount);
        sortRow.setAlignment(Pos.CENTER_LEFT);

        ScrollPane scroll = new ScrollPane(listContainer);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        getChildren().addAll(searchField, sortRow, scroll);
        updateSortButtons();
        refreshLocale();
    }

    public void refreshLocale() {
        searchField.setPromptText(I18n.t("search_processes"));
        btnSortCpu.setText(I18n.t("sort_cpu"));
        btnSortRam.setText(I18n.t("sort_ram"));
        applyFilterAndSort();
    }

    private void updateSortButtons() {
        btnSortCpu.getStyleClass().setAll(sortByRam ? "btn-ghost" : "btn-primary");
        btnSortRam.getStyleClass().setAll(sortByRam ? "btn-primary" : "btn-ghost");
        btnSortCpu.setStyle("-fx-padding: 6 12 6 12; -fx-font-size: 12px;");
        btnSortRam.setStyle("-fx-padding: 6 12 6 12; -fx-font-size: 12px;");
    }

    public void start(SshManager sshManager, TelemetryParser.OsType osType) {
        this.ssh = sshManager;
        this.remoteOs = osType != null ? osType : TelemetryParser.OsType.LINUX;
        stop();
        if (ssh == null || !ssh.isConnected()) {
            allItems.clear();
            applyFilterAndSort();
            return;
        }
        fetchProcesses();
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "proc-poll");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleWithFixedDelay(() -> {
            if (ssh != null && ssh.isConnected()) {
                fetchProcesses();
            }
        }, 2500, 2500, TimeUnit.MILLISECONDS);
    }

    public void stop() {
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
        isFetching.set(false);
    }

    private void fetchProcesses() {
        if (ssh == null || !ssh.isConnected()) return;
        if (!isFetching.compareAndSet(false, true)) return;
        String cmd = ProcessFetcher.buildCommand(remoteOs, sortByRam);
        ssh.executeCommand(cmd, new SshManager.CommandCallback() {
            @Override
            public void onOutput(String output) {
                List<ProcessItem> parsed = ProcessFetcher.parseOutput(output);
                Platform.runLater(() -> {
                    isFetching.set(false);
                    allItems.clear();
                    allItems.addAll(parsed);
                    applyFilterAndSort();
                });
            }

            @Override
            public void onError(String error) {
                Platform.runLater(() -> isFetching.set(false));
            }
        });
    }

    private void applyFilterAndSort() {
        List<ProcessItem> filtered = new ArrayList<>();
        for (ProcessItem item : allItems) {
            if (searchQuery.isEmpty()
                    || item.name.toLowerCase(Locale.US).contains(searchQuery)
                    || item.pid.contains(searchQuery)) {
                filtered.add(item);
            }
        }
        filtered.sort((a, b) -> sortByRam
                ? Float.compare(b.memSort, a.memSort)
                : Float.compare(b.cpuSort, a.cpuSort));

        lblCount.setText(I18n.t("processes_count", filtered.size()));
        listContainer.getChildren().clear();
        for (ProcessItem p : filtered) {
            listContainer.getChildren().add(createProcessRow(p));
        }
    }

        public static VBox createProcessRow(ProcessItem p) {
        VBox row = new VBox(5);
        row.setPadding(new Insets(7, 0, 7, 0));

        Label lblName = new Label(p.name);
        lblName.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #F1F5F9;");

        Label lblPid = new Label("PID " + p.pid);
        lblPid.setStyle("-fx-font-size: 10px; -fx-font-family: 'Consolas', monospace; -fx-text-fill: #64748B;");

        VBox left = new VBox(1, lblName, lblPid);
        HBox.setHgrow(left, Priority.ALWAYS);

        String cpuColor = p.cpuPercent >= 70 ? "#FB7185" : (p.cpuPercent >= 30 ? "#FBBF24" : "#4ADE80");

        Label lblCpu = new Label("CPU " + p.cpuLabel);
        lblCpu.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-font-family: 'Consolas', monospace; -fx-text-fill: " + cpuColor + ";");

        Label lblMem = new Label("RAM " + p.memLabel);
        lblMem.setStyle("-fx-font-size: 12px; -fx-font-family: 'Consolas', monospace; -fx-text-fill: #4ADE80;");

        HBox top = new HBox(10, left, lblCpu, lblMem);
        top.setAlignment(Pos.CENTER_LEFT);

        ProgressBar bar = new ProgressBar(p.cpuPercent / 100.0);
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.setPrefHeight(4);
        bar.setMinHeight(3);
        bar.setMaxHeight(4);
        bar.setStyle("-fx-accent: " + cpuColor + "; -fx-control-inner-background: #1E293B;");

        row.getChildren().addAll(top, bar);
        return row;
    }
}
