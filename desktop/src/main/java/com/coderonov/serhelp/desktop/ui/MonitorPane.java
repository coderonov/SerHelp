package com.coderonov.serhelp.desktop.ui;

import com.coderonov.serhelp.desktop.i18n.I18n;
import com.coderonov.serhelp.desktop.model.ProcessItem;
import com.coderonov.serhelp.desktop.model.TelemetryData;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.LinkedHashMap;
import java.util.Map;

public class MonitorPane extends ScrollPane {
    private final VBox content = new VBox(8);

    private final Button btnConnect = new Button();
    private final Button btnProcesses = new Button();
    private final Label lblConnStatus = new Label();

    private final CircularGauge cpuGauge = new CircularGauge("CPU", "#38BDF8");
    private final CircularGauge ramGauge = new CircularGauge("RAM", "#4ADE80");
    private final CircularGauge diskGauge = new CircularGauge("ДИСК", "#FBBF24");

    private final Label lblNetTitle = new Label();
    private final Label lblNetTx = new Label("—");
    private final Label lblNetRx = new Label("—");
    private final Label lblNetConnLabel = new Label();
    private final Label lblNetConn = new Label("—");

    private final Label lblLoadTitle = new Label();
    private final Label lblLoad1 = new Label("—");
    private final Label lblLoad5 = new Label("—");
    private final Label lblLoad15 = new Label("—");

    private final Label lblPingCur = new Label("—");
    private final Label lblPingMin = new Label("—");
    private final Label lblPingMax = new Label("—");

    private final Label lblSysTitle = new Label();
    private final VBox sysRowsBox = new VBox(6);
    private final Map<String, Label> sysKeyLabels = new LinkedHashMap<>();
    private final Map<String, Label> sysValueLabels = new LinkedHashMap<>();

    private final VBox topProcsCard = new VBox(6);
    private final Label lblTopTitle = new Label();
    private final Label lblViewAll = new Label();
    private final VBox topProcsContainer = new VBox(2);

    private final Button btnRefresh = new Button();

    private long pingMin = Long.MAX_VALUE;
    private long pingMax = 0;

    public MonitorPane(Runnable onToggleConnect, Runnable onOpenProcesses, Runnable onRefresh) {
        setFitToWidth(true);
        setContent(content);
        content.setPadding(new Insets(14));

btnConnect.getStyleClass().add("btn-primary");
        btnConnect.setGraphic(Icons.serverWhite(18));
        btnConnect.setGraphicTextGap(8);
        btnConnect.setAlignment(Pos.CENTER);
        btnConnect.setMinHeight(42);
        btnConnect.setPrefHeight(42);
        btnConnect.setMaxWidth(Double.MAX_VALUE);
        btnConnect.setOnAction(e -> onToggleConnect.run());
        HBox.setHgrow(btnConnect, Priority.ALWAYS);

        btnProcesses.getStyleClass().add("btn-outlined");
        btnProcesses.setAlignment(Pos.CENTER);
        btnProcesses.setMinHeight(42);
        btnProcesses.setPrefHeight(42);
        btnProcesses.setMaxWidth(Double.MAX_VALUE);
        btnProcesses.setOnAction(e -> onOpenProcesses.run());
        HBox.setHgrow(btnProcesses, Priority.ALWAYS);

        HBox actionsRow = new HBox(12, btnConnect, btnProcesses);
        VBox.setMargin(actionsRow, new Insets(0, 0, 4, 0));

lblConnStatus.getStyleClass().addAll("stat-card", "mono");
        lblConnStatus.setMaxWidth(Double.MAX_VALUE);
        lblConnStatus.setAlignment(Pos.CENTER);
        lblConnStatus.setPadding(new Insets(10));
        lblConnStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: #94A3B8;");
        VBox.setMargin(lblConnStatus, new Insets(0, 0, 6, 0));

GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(50);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(50);
        grid.getColumnConstraints().addAll(c1, c2);

        VBox netCard = buildNetCard();
        grid.add(cpuGauge, 0, 0);
        grid.add(ramGauge, 1, 0);
        grid.add(diskGauge, 0, 1);
        grid.add(netCard, 1, 1);

HBox loadCard = buildLoadCard();

HBox pingCard = buildPingCard();

VBox sysCard = buildSysCard();

topProcsCard.getStyleClass().add("stat-card");
        topProcsCard.setPadding(new Insets(14));
        topProcsCard.setOnMouseClicked(e -> onOpenProcesses.run());
        topProcsCard.setStyle("-fx-cursor: hand;");
        lblTopTitle.getStyleClass().add("section-title");
        lblViewAll.setStyle("-fx-text-fill: #3B82F6; -fx-font-size: 11px; -fx-font-weight: bold;");
        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);
        HBox topHeader = new HBox(lblTopTitle, topSpacer, lblViewAll);
        topHeader.setAlignment(Pos.CENTER_LEFT);
        topProcsCard.getChildren().addAll(topHeader, topProcsContainer);
        topProcsCard.setVisible(false);
        topProcsCard.setManaged(false);

btnRefresh.getStyleClass().add("btn-outlined");
        btnRefresh.setGraphic(Icons.refresh(16));
        btnRefresh.setGraphicTextGap(8);
        btnRefresh.setMaxWidth(Double.MAX_VALUE);
        btnRefresh.setOnAction(e -> onRefresh.run());
        btnRefresh.setVisible(false);
        btnRefresh.setManaged(false);

        content.getChildren().addAll(actionsRow, lblConnStatus, grid, loadCard, pingCard, sysCard, topProcsCard, btnRefresh);
        refreshLocale();
    }

    private VBox buildNetCard() {
        VBox card = new VBox(6);
        card.getStyleClass().add("stat-card");
        card.setPadding(new Insets(12));
        card.setMaxWidth(Double.MAX_VALUE);

        lblNetTitle.getStyleClass().add("section-title");

        HBox txRow = netRow("↑ TX", lblNetTx, true);
        VBox.setMargin(txRow, new Insets(4, 0, 0, 0));
        HBox rxRow = netRow("↓ RX", lblNetRx, true);

        lblNetConnLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
        lblNetConn.setStyle("-fx-font-size: 13px; -fx-font-family: 'Consolas', monospace; -fx-text-fill: #A78BFA;");
        HBox connRow = new HBox(6, lblNetConnLabel, lblNetConn);
        connRow.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(lblNetTitle, txRow, rxRow, connRow);
        return card;
    }

    private HBox netRow(String prefix, Label val, boolean bold) {
        Label p = new Label(prefix);
        p.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
        val.setStyle("-fx-font-size: 13px; -fx-font-family: 'Consolas', monospace; -fx-text-fill: #A78BFA;"
                + (bold ? " -fx-font-weight: bold;" : ""));
        HBox row = new HBox(6, p, val);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private HBox buildLoadCard() {
        HBox card = new HBox(10);
        card.getStyleClass().add("stat-card");
        card.setPadding(new Insets(12));
        card.setAlignment(Pos.CENTER_LEFT);

        lblLoadTitle.getStyleClass().add("section-title");
        lblLoadTitle.setMinWidth(Region.USE_PREF_SIZE);

        card.getChildren().addAll(
                lblLoadTitle,
                metricCol("1m", lblLoad1, "#FB7185"),
                vDivider(),
                metricCol("5m", lblLoad5, "#FB7185"),
                vDivider(),
                metricCol("15m", lblLoad15, "#FB7185")
        );
        return card;
    }

    private HBox buildPingCard() {
        HBox card = new HBox(10);
        card.getStyleClass().add("stat-card");
        card.setPadding(new Insets(12));
        card.setAlignment(Pos.CENTER_LEFT);

        Label lblPing = new Label("PING");
        lblPing.getStyleClass().add("section-title");
        lblPing.setMinWidth(Region.USE_PREF_SIZE);

        VBox curCol = new VBox(1);
        curCol.setAlignment(Pos.CENTER);
        HBox.setHgrow(curCol, Priority.ALWAYS);
        lblPingCur.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-font-family: 'Consolas', monospace; -fx-text-fill: #22D3EE;");
        Label msLbl = new Label("ms");
        msLbl.setStyle("-fx-font-size: 10px; -fx-text-fill: #64748B;");
        curCol.getChildren().addAll(lblPingCur, msLbl);

        card.getChildren().addAll(
                lblPing,
                curCol,
                vDivider(),
                metricCol("MIN", lblPingMin, "#94A3B8"),
                vDivider(),
                metricCol("MAX", lblPingMax, "#94A3B8")
        );
        return card;
    }

    private VBox metricCol(String caption, Label valLbl, String colorHex) {
        VBox col = new VBox(1);
        col.setAlignment(Pos.CENTER);
        HBox.setHgrow(col, Priority.ALWAYS);
        Label cap = new Label(caption);
        cap.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
        valLbl.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-font-family: 'Consolas', monospace; -fx-text-fill: " + colorHex + ";");
        col.getChildren().addAll(cap, valLbl);
        return col;
    }

    private Region vDivider() {
        Region d = new Region();
        d.setPrefWidth(1);
        d.setMinWidth(1);
        d.setMaxWidth(1);
        d.setPrefHeight(30);
        d.setStyle("-fx-background-color: #1E293B;");
        return d;
    }

    private VBox buildSysCard() {
        VBox card = new VBox(10);
        card.getStyleClass().add("stat-card");
        card.setPadding(new Insets(14));

        lblSysTitle.getStyleClass().add("section-title");
        String[] keys = {"os", "kernel", "uptime", "hostname", "cpuModel", "cores", "procs", "ip"};
        for (String k : keys) {
            Label kl = new Label();
            kl.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B;");
            kl.setMinWidth(100);
            Label vl = new Label("—");
            vl.setStyle("-fx-font-size: 12px; -fx-font-family: 'Consolas', monospace; -fx-text-fill: #F1F5F9;");
            vl.setWrapText(true);
            HBox row = new HBox(10, kl, vl);
            row.setAlignment(Pos.CENTER_LEFT);
            sysKeyLabels.put(k, kl);
            sysValueLabels.put(k, vl);
            sysRowsBox.getChildren().add(row);
        }
        card.getChildren().addAll(lblSysTitle, sysRowsBox);
        return card;
    }

    public void refreshLocale() {
        btnProcesses.setText(I18n.t("btn_processes"));
        btnRefresh.setText(I18n.t("refresh"));
        cpuGauge.setTitle(I18n.t("cpu"));
        ramGauge.setTitle(I18n.t("ram"));
        diskGauge.setTitle(I18n.t("disk"));
        lblNetTitle.setText(I18n.t("network"));
        lblNetConnLabel.setText(I18n.t("connections"));
        lblLoadTitle.setText(I18n.t("load"));
        lblSysTitle.setText(I18n.t("system_info"));
        lblTopTitle.setText(I18n.t("top_processes"));
        lblViewAll.setText(I18n.t("view_all"));

        sysKeyLabels.get("os").setText(I18n.t("label_os"));
        sysKeyLabels.get("kernel").setText(I18n.t("label_kernel"));
        sysKeyLabels.get("uptime").setText(I18n.t("label_uptime"));
        sysKeyLabels.get("hostname").setText(I18n.t("label_hostname"));
        sysKeyLabels.get("cpuModel").setText(I18n.t("label_cpu"));
        sysKeyLabels.get("cores").setText(I18n.t("label_cores"));
        sysKeyLabels.get("procs").setText(I18n.t("label_procs"));
        sysKeyLabels.get("ip").setText(I18n.t("label_ip"));
    }

    public void setConnectionState(boolean connected, boolean connecting, String statusText, String colorHex) {
        lblConnStatus.setText(statusText);
        lblConnStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: " + colorHex + ";");
        btnConnect.setDisable(connecting);
        if (connected) {
            btnConnect.setText(I18n.t("disconnect"));
            btnConnect.getStyleClass().setAll("btn-danger");
            btnRefresh.setVisible(true);
            btnRefresh.setManaged(true);
        } else {
            btnConnect.setText(I18n.t("connect"));
            btnConnect.getStyleClass().setAll("btn-primary");
            btnRefresh.setVisible(false);
            btnRefresh.setManaged(false);
        }
    }

    public void updatePing(long ms) {
        lblPingCur.setText(String.valueOf(ms));
        if (ms < pingMin) {
            pingMin = ms;
            lblPingMin.setText(ms + "ms");
        }
        if (ms > pingMax) {
            pingMax = ms;
            lblPingMax.setText(ms + "ms");
        }
    }

    public void applyTelemetry(TelemetryData d) {
        if (d.cpuPercent != null) cpuGauge.setValue(d.cpuPercent, null);
        if (d.ramPercent != null) ramGauge.setValue(d.ramPercent, d.ramDetail);
        if (d.diskPercent != null) diskGauge.setValue(d.diskPercent, d.diskDetail);

        if (d.netRx != null) lblNetRx.setText(d.netRx);
        if (d.netTx != null) lblNetTx.setText(d.netTx);
        if (d.netConn != null) lblNetConn.setText(d.netConn);

        if (d.load1 != null) lblLoad1.setText(d.load1);
        if (d.load5 != null) lblLoad5.setText(d.load5);
        if (d.load15 != null) lblLoad15.setText(d.load15);

        setSysVal("os", d.os);
        setSysVal("kernel", d.kernel);
        setSysVal("uptime", d.uptime);
        setSysVal("hostname", d.hostname);
        setSysVal("cpuModel", d.cpuModel);
        setSysVal("cores", d.cores);
        setSysVal("procs", d.procs);
        setSysVal("ip", d.ip);

        if (!d.topProcesses.isEmpty()) {
            topProcsCard.setVisible(true);
            topProcsCard.setManaged(true);
            topProcsContainer.getChildren().clear();
            for (ProcessItem p : d.topProcesses) {
                topProcsContainer.getChildren().add(ProcessesPane.createProcessRow(p));
            }
        }
    }

    private void setSysVal(String key, String val) {
        if (val != null && !val.isEmpty()) {
            Label l = sysValueLabels.get(key);
            if (l != null) l.setText(val);
        }
    }

    public void reset() {
        cpuGauge.reset();
        ramGauge.reset();
        diskGauge.reset();
        lblNetRx.setText("—");
        lblNetTx.setText("—");
        lblNetConn.setText("—");
        lblLoad1.setText("—");
        lblLoad5.setText("—");
        lblLoad15.setText("—");
        lblPingCur.setText("—");
        lblPingMin.setText("—");
        lblPingMax.setText("—");
        pingMin = Long.MAX_VALUE;
        pingMax = 0;
        for (Label l : sysValueLabels.values()) l.setText("—");
        topProcsContainer.getChildren().clear();
        topProcsCard.setVisible(false);
        topProcsCard.setManaged(false);
    }
}
