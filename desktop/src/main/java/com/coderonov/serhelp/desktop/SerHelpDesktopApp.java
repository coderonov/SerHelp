package com.coderonov.serhelp.desktop;

import com.coderonov.serhelp.desktop.i18n.I18n;
import com.coderonov.serhelp.desktop.model.ServerModel;
import com.coderonov.serhelp.desktop.model.TelemetryData;
import com.coderonov.serhelp.desktop.ssh.ConnectionManager;
import com.coderonov.serhelp.desktop.ssh.SshManager;
import com.coderonov.serhelp.desktop.ssh.TelemetryParser;
import com.coderonov.serhelp.desktop.storage.ServerStorage;
import com.coderonov.serhelp.desktop.ui.Icons;
import com.coderonov.serhelp.desktop.ui.MonitorPane;
import com.coderonov.serhelp.desktop.ui.ProcessesPane;
import com.coderonov.serhelp.desktop.ui.ServerDialog;
import com.coderonov.serhelp.desktop.ui.SettingsDialog;
import com.coderonov.serhelp.desktop.ui.WindowHelper;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class SerHelpDesktopApp extends Application {
    private static final double COMPACT_BREAKPOINT = 760.0;

    private Stage primaryStage;
    private ServerStorage.Settings settings;
    private final List<ServerModel> servers = new ArrayList<>();
    private ServerModel selectedServer;
    private boolean compactShowingDetail = false;
    private boolean showingProcesses = false;

private final VBox windowFrame = new VBox();
    private final HBox root = new HBox();
    private final StackPane sidebarContainer = new StackPane();
    private final VBox sidebar = new VBox();
    private final VBox serverListBox = new VBox(8);
    private final VBox workspace = new VBox();
    private final StackPane contentStack = new StackPane();

private WindowHelper windowHelper;
    private final Button btnWinToggle = iconBtn();
    private final Button btnWinMin = iconBtn();
    private final Button btnWinMax = iconBtn();
    private final Button btnWinClose = iconBtn();

private final Label lblSubtitle = new Label();
    private final Label lblServerCount = new Label();
    private final Button btnSettings = iconBtn();
    private final Button fabAdd = iconBtn();
    private final VBox emptyServersBox = new VBox(8);
    private final Label lblNoServers = new Label();
    private final Label lblNoServersSub = new Label();

private final Button btnBack = iconBtn();
    private final Label lblToolbarTitle = new Label();
    private final Label lblToolbarSub = new Label();
    private final Circle statusDot = new Circle(5, Color.web("#FB7185"));
    private final Button btnEdit = iconBtn();

private final VBox placeholderBox = new VBox(8);
    private final Label lblSelectTitle = new Label();
    private final Label lblSelectSub = new Label();

    private MonitorPane monitorPane;
    private ProcessesPane processesPane;

private SshManager activeSsh;
    private TelemetryParser.OsType remoteOs = TelemetryParser.OsType.UNKNOWN;
    private final TelemetryParser telemetryParser = new TelemetryParser();
    private ScheduledExecutorService telemetryScheduler;
    private final AtomicBoolean isFetchingTelemetry = new AtomicBoolean(false);
    private boolean sysInfoLoaded = false;

    private static Button iconBtn() {
        Button b = new Button();
        b.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        b.setAlignment(Pos.CENTER);
        b.setFocusTraversable(false);
        return b;
    }

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        stage.initStyle(StageStyle.UNDECORATED);
        settings = ServerStorage.loadSettings();
        I18n.setLanguage(settings.language);

        HBox titleBar = buildTitleBar();
        buildSidebar();
        buildWorkspace();

        root.getChildren().addAll(sidebarContainer, workspace);
        HBox.setHgrow(workspace, Priority.ALWAYS);
        VBox.setVgrow(root, Priority.ALWAYS);

        windowFrame.getStyleClass().add("window-frame");
        windowFrame.getChildren().addAll(titleBar, root);

        Scene scene = new Scene(windowFrame, 980, 760);
        scene.getStylesheets().add(getClass().getResource("/styles/serhelp-dark.css").toExternalForm());

scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                if (showingProcesses) {
                    closeProcessesView();
                    e.consume();
                } else if (selectedServer != null) {
                    closeServerToMainMenu();
                    e.consume();
                }
            }
        });

        stage.setTitle("SerHelp");
        Icons.applyAppIcon(stage);
        stage.setMinWidth(360);
        stage.setMinHeight(520);
        stage.setScene(scene);

        windowHelper = WindowHelper.attach(stage, windowFrame, titleBar,
                () -> btnWinMax.setGraphic(Icons.maximize(14, windowHelper != null && windowHelper.isMaximized())));

        scene.widthProperty().addListener((obs, ov, nv) -> updateResponsiveLayout(nv.doubleValue()));
        stage.setOnCloseRequest(e -> shutdownApp());

        loadServersAndAutoCheck();
        updateResponsiveLayout(scene.getWidth());
        stage.show();
    }

    private HBox buildTitleBar() {
        HBox bar = new HBox(6);
        bar.getStyleClass().add("window-titlebar");
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(5, 8, 5, 12));
        bar.setMinHeight(38);
        bar.setPrefHeight(38);

        Label title = new Label("SerHelp");
        title.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #94A3B8;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        btnWinToggle.getStyleClass().add("win-btn");
        btnWinToggle.setGraphic(Icons.windowToggle(15, false));
        btnWinToggle.setOnAction(e -> toggleWindowCompactMode());

        btnWinMin.getStyleClass().add("win-btn");
        btnWinMin.setGraphic(Icons.minimize(14));
        btnWinMin.setOnAction(e -> primaryStage.setIconified(true));

        btnWinMax.getStyleClass().add("win-btn");
        btnWinMax.setGraphic(Icons.maximize(14, false));
        btnWinMax.setOnAction(e -> {
            if (windowHelper != null) windowHelper.toggleMaximize();
        });

        btnWinClose.getStyleClass().add("win-btn-close");
        btnWinClose.setGraphic(Icons.close(14));
        btnWinClose.setOnAction(e -> {
            shutdownApp();
            primaryStage.close();
        });

        bar.getChildren().addAll(Icons.terminalLogo(16), title, spacer, btnWinToggle, btnWinMin, btnWinMax, btnWinClose);
        return bar;
    }

    private void shutdownApp() {
        stopTelemetryPolling();
        processesPane.stop();
        ConnectionManager.getInstance().disconnectAll();
    }

    private void buildSidebar() {
        sidebar.getStyleClass().add("sidebar");

javafx.scene.Node iconTerm = Icons.terminalLogo(28);

        Label lblTitle = new Label("SerHelp");
        lblTitle.getStyleClass().add("app-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        lblServerCount.getStyleClass().add("count-chip");
        lblServerCount.setVisible(false);
        lblServerCount.setManaged(false);

        btnSettings.getStyleClass().add("btn-icon");
        btnSettings.setGraphic(Icons.settings(22));
        btnSettings.setOnAction(e -> SettingsDialog.show(primaryStage, settings, this::refreshLocale));

        HBox topRow = new HBox(10, iconTerm, lblTitle, spacer, lblServerCount, btnSettings);
        topRow.setAlignment(Pos.CENTER_LEFT);

        lblSubtitle.getStyleClass().add("app-subtitle");
        VBox.setMargin(lblSubtitle, new Insets(2, 0, 0, 38));

        VBox header = new VBox(2, topRow, lblSubtitle);
        header.setPadding(new Insets(14, 16, 10, 18));

javafx.scene.Node emptyIco = Icons.server(64);
        emptyIco.setOpacity(0.3);
        lblNoServers.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #94A3B8;");
        lblNoServersSub.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748B;");
        lblNoServersSub.setWrapText(true);
        emptyServersBox.setAlignment(Pos.CENTER);
        emptyServersBox.setPadding(new Insets(60, 16, 60, 16));
        emptyServersBox.getChildren().addAll(emptyIco, lblNoServers, lblNoServersSub);

        ScrollPane listScroll = new ScrollPane(serverListBox);
        listScroll.setFitToWidth(true);
        VBox.setVgrow(listScroll, Priority.ALWAYS);
        serverListBox.setPadding(new Insets(4, 14, 80, 14));

        sidebar.getChildren().addAll(header, listScroll);

fabAdd.getStyleClass().add("fab-add");
        fabAdd.setGraphic(Icons.add(24));
        fabAdd.setOnAction(e -> openServerDialog(null));
        StackPane.setAlignment(fabAdd, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(fabAdd, new Insets(0, 20, 20, 0));

        sidebarContainer.getChildren().addAll(sidebar, fabAdd);
        sidebarContainer.setPrefWidth(340);
        sidebarContainer.setMinWidth(280);
    }

    private void buildWorkspace() {
        monitorPane = new MonitorPane(
                this::toggleConnect,
                this::openProcessesView,
                () -> {
                    sysInfoLoaded = false;
                    fetchTelemetry(true);
                }
        );
        processesPane = new ProcessesPane();

btnBack.getStyleClass().add("btn-icon");
        btnBack.setGraphic(Icons.back(20));
        btnBack.setOnAction(e -> onBackPressed());

        lblToolbarTitle.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #F1F5F9;");
        lblToolbarSub.setStyle("-fx-font-size: 11px; -fx-font-family: 'Consolas', monospace; -fx-text-fill: #94A3B8;");
        VBox titleBox = new VBox(1, lblToolbarTitle, lblToolbarSub);
        HBox.setHgrow(titleBox, Priority.ALWAYS);

        btnEdit.getStyleClass().add("btn-icon");
        btnEdit.setGraphic(Icons.edit(20));
        btnEdit.setOnAction(e -> {
            if (selectedServer != null) openServerDialog(selectedServer);
        });

        HBox toolbar = new HBox(6, btnBack, titleBox, statusDot, btnEdit);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(8, 12, 8, 12));
        toolbar.setMinHeight(52);
        toolbar.getStyleClass().add("topbar");

lblSelectTitle.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #94A3B8;");
        lblSelectSub.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748B;");
        lblSelectSub.setWrapText(true);
        placeholderBox.setAlignment(Pos.CENTER);
        placeholderBox.getChildren().addAll(lblSelectTitle, lblSelectSub);

        VBox.setVgrow(contentStack, Priority.ALWAYS);
        contentStack.getChildren().addAll(placeholderBox, monitorPane, processesPane);

        workspace.getChildren().addAll(toolbar, contentStack);
        refreshLocale();
        showPlaceholder(true);
    }

    private void refreshLocale() {
        lblSubtitle.setText(I18n.t("subtitle"));
        lblNoServers.setText(I18n.t("no_servers_title"));
        lblNoServersSub.setText(I18n.t("no_servers_subtitle"));
        lblSelectTitle.setText(I18n.t("select_server_title"));
        lblSelectSub.setText(I18n.t("select_server_subtitle"));
        updateServerCountChip();
        monitorPane.refreshLocale();
        processesPane.refreshLocale();
        updateToolbar();
        renderServerList();
    }

    private void updateServerCountChip() {
        if (servers.isEmpty()) {
            lblServerCount.setVisible(false);
            lblServerCount.setManaged(false);
        } else {
            lblServerCount.setText(I18n.t("servers_count", servers.size()));
            lblServerCount.setVisible(true);
            lblServerCount.setManaged(true);
        }
    }

    private void updateResponsiveLayout(double width) {
        boolean isCompact = width < COMPACT_BREAKPOINT;
        if (isCompact) {
            btnWinToggle.setGraphic(Icons.windowToggle(15, true));
            if (compactShowingDetail && selectedServer != null) {
                sidebarContainer.setVisible(false);
                sidebarContainer.setManaged(false);
                workspace.setVisible(true);
                workspace.setManaged(true);
            } else {
                sidebarContainer.setVisible(true);
                sidebarContainer.setManaged(true);
                sidebarContainer.setPrefWidth(width);
                HBox.setHgrow(sidebarContainer, Priority.ALWAYS);
                workspace.setVisible(false);
                workspace.setManaged(false);
            }
        } else {
            btnWinToggle.setGraphic(Icons.windowToggle(15, false));
            sidebarContainer.setVisible(true);
            sidebarContainer.setManaged(true);
            sidebarContainer.setPrefWidth(340);
            HBox.setHgrow(sidebarContainer, Priority.NEVER);
            workspace.setVisible(true);
            workspace.setManaged(true);
        }
        updateBackButtonVisibility(isCompact);
    }

    private void updateBackButtonVisibility(boolean isCompact) {
        boolean showBack = showingProcesses || isCompact || selectedServer != null;
        btnBack.setVisible(showBack);
        btnBack.setManaged(showBack);
    }

    private void toggleWindowCompactMode() {
        if (windowHelper != null && windowHelper.isMaximized()) {
            windowHelper.restoreIfMaximized();
        }
        if (primaryStage.getWidth() < COMPACT_BREAKPOINT) {
            primaryStage.setWidth(980);
            primaryStage.setHeight(760);
        } else {
            primaryStage.setWidth(420);
            primaryStage.setHeight(760);
            if (selectedServer != null) compactShowingDetail = true;
        }
    }

    private void onBackPressed() {
        if (showingProcesses) {
            closeProcessesView();
        } else {
            closeServerToMainMenu();
        }
    }

    private void closeServerToMainMenu() {
        stopTelemetryPolling();
        processesPane.stop();
        if (selectedServer != null && !settings.keepConnections) {
            ConnectionManager.getInstance().remove(selectedServer.getId());
        }
        selectedServer = null;
        showingProcesses = false;
        compactShowingDetail = false;
        showPlaceholder(true);
        renderServerList();
        updateResponsiveLayout(primaryStage.getScene().getWidth());
    }

    private void openProcessesView() {
        if (selectedServer == null) return;
        showingProcesses = true;
        monitorPane.setVisible(false);
        monitorPane.setManaged(false);
        processesPane.setVisible(true);
        processesPane.setManaged(true);
        updateToolbar();
        updateBackButtonVisibility(primaryStage.getScene().getWidth() < COMPACT_BREAKPOINT);
        if (activeSsh != null && activeSsh.isConnected()) {
            processesPane.start(activeSsh, remoteOs);
        }
    }

    private void closeProcessesView() {
        showingProcesses = false;
        processesPane.stop();
        processesPane.setVisible(false);
        processesPane.setManaged(false);
        monitorPane.setVisible(true);
        monitorPane.setManaged(true);
        updateToolbar();
        updateBackButtonVisibility(primaryStage.getScene().getWidth() < COMPACT_BREAKPOINT);
    }

    private void updateToolbar() {
        if (selectedServer == null) {
            lblToolbarTitle.setText("SerHelp");
            lblToolbarSub.setText("");
            statusDot.setVisible(false);
            btnEdit.setVisible(false);
            btnEdit.setManaged(false);
            return;
        }
        if (showingProcesses) {
            lblToolbarTitle.setText(I18n.t("processes_title"));
            lblToolbarSub.setText(selectedServer.getName() + " · " + selectedServer.getHost());
            statusDot.setVisible(false);
            btnEdit.setVisible(false);
            btnEdit.setManaged(false);
        } else {
            lblToolbarTitle.setText(selectedServer.getName());
            lblToolbarSub.setText(selectedServer.getUsername() + "@" + selectedServer.getHost() + ":" + selectedServer.getPort());
            statusDot.setVisible(true);
            btnEdit.setVisible(true);
            btnEdit.setManaged(true);
        }
    }

    private void loadServersAndAutoCheck() {
        servers.clear();
        servers.addAll(ServerStorage.loadServers());
        updateServerCountChip();
        renderServerList();

        if (settings.autoConnect && !servers.isEmpty()) {
            for (ServerModel s : servers) {
                quickCheckServer(s);
            }
        }
    }

    private void quickCheckServer(ServerModel s) {
        s.setStatus(ServerModel.STATUS_CONNECTING);
        s.setStatusText(I18n.t("checking"));
        renderServerList();
        SshManager.quickCheck(s.getHost(), s.getPort(), s.getUsername(), s.getPassword(), "echo ok",
                new SshManager.CommandCallback() {
                    @Override
                    public void onOutput(String output) {
                        Platform.runLater(() -> {
                            s.setStatus(ServerModel.STATUS_ONLINE);
                            s.setStatusText(I18n.t("online"));
                            renderServerList();
                        });
                    }

                    @Override
                    public void onError(String error) {
                        Platform.runLater(() -> {
                            s.setStatus(ServerModel.STATUS_OFFLINE);
                            s.setStatusText(I18n.t("unavailable"));
                            renderServerList();
                        });
                    }
                });
    }

    private void renderServerList() {
        serverListBox.getChildren().clear();
        if (servers.isEmpty()) {
            serverListBox.getChildren().add(emptyServersBox);
            return;
        }
        for (ServerModel s : servers) {
            boolean isSelected = selectedServer != null && selectedServer.getId().equals(s.getId());
            HBox card = new HBox(12);
            card.getStyleClass().add(isSelected ? "server-card-selected" : "server-card");
            card.setPadding(new Insets(14));
            card.setAlignment(Pos.CENTER_LEFT);

Circle bgCircle = new Circle(22, Color.web(s.getStatus() == ServerModel.STATUS_ONLINE ? "#162E25" : "#1E2538"));
            javafx.scene.Node ico = Icons.server(22);
            Circle dot = new Circle(6, statusColor(s.getStatus()));
            dot.setStroke(Color.web("#1A1F2E"));
            dot.setStrokeWidth(1.5);
            StackPane.setAlignment(dot, Pos.BOTTOM_RIGHT);
            StackPane iconPane = new StackPane(bgCircle, ico, dot);
            iconPane.setMinSize(44, 44);
            iconPane.setMaxSize(44, 44);

Label name = new Label(s.getName());
            name.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #F1F5F9;");
            Label host = new Label(s.getUsername() + "@" + s.getHost() + ":" + s.getPort());
            host.setStyle("-fx-font-size: 12px; -fx-font-family: 'Consolas', monospace; -fx-text-fill: #94A3B8;");

            VBox info = new VBox(2, name, host);
            HBox.setHgrow(info, Priority.ALWAYS);

            if (s.getStatusText() != null && !s.getStatusText().isEmpty()) {
                Label stLbl = new Label(s.getStatusText());
                stLbl.setStyle("-fx-font-size: 11px; -fx-text-fill: " + statusHex(s.getStatus()) + ";");
                info.getChildren().add(stLbl);
            }
            if (s.getDescription() != null && !s.getDescription().isEmpty()) {
                Label desc = new Label(s.getDescription());
                desc.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
                info.getChildren().add(desc);
            }

            javafx.scene.Node chevron = Icons.chevronRight(16);

            card.getChildren().addAll(iconPane, info, chevron);
            card.setOnMouseClicked(e -> selectServer(s));
            serverListBox.getChildren().add(card);
        }
    }

    private void selectServer(ServerModel s) {
        if (selectedServer != null && !selectedServer.getId().equals(s.getId())) {
            stopTelemetryPolling();
            processesPane.stop();
            if (!settings.keepConnections) {
                ConnectionManager.getInstance().remove(selectedServer.getId());
            }
        }
        selectedServer = s;
        showingProcesses = false;
        compactShowingDetail = true;
        showPlaceholder(false);
        renderServerList();
        updateToolbar();
        updateResponsiveLayout(primaryStage.getScene().getWidth());

        monitorPane.reset();
        telemetryParser.reset();
        sysInfoLoaded = false;

        ConnectionManager cm = ConnectionManager.getInstance();
        if (cm.isConnected(s.getId())) {
            activeSsh = cm.get(s.getId());
            onSshConnected();
        } else {
            connectToSelected();
        }
    }

    private void toggleConnect() {
        if (selectedServer == null) return;
        if (activeSsh != null && activeSsh.isConnected()) {
            stopTelemetryPolling();
            processesPane.stop();
            ConnectionManager.getInstance().remove(selectedServer.getId());
            activeSsh = null;
            selectedServer.setStatus(ServerModel.STATUS_OFFLINE);
            selectedServer.setStatusText(I18n.t("disconnected"));
            statusDot.setFill(Color.web("#FB7185"));
            monitorPane.setConnectionState(false, false, I18n.t("disconnected"), "#94A3B8");
            renderServerList();
        } else {
            connectToSelected();
        }
    }

    private void connectToSelected() {
        if (selectedServer == null) return;
        ServerModel target = selectedServer;
        target.setStatus(ServerModel.STATUS_CONNECTING);
        target.setStatusText(I18n.t("connecting"));
        statusDot.setFill(Color.web("#FBBF24"));
        monitorPane.setConnectionState(false, true, I18n.t("connecting"), "#FBBF24");
        renderServerList();

        activeSsh = ConnectionManager.getInstance().getOrCreate(target.getId());
        activeSsh.connect(target.getHost(), target.getPort(), target.getUsername(), target.getPassword(),
                new SshManager.ConnectCallback() {
                    @Override
                    public void onConnected() {
                        Platform.runLater(() -> {
                            if (selectedServer != target) return;
                            onSshConnected();
                        });
                    }

                    @Override
                    public void onError(String error) {
                        Platform.runLater(() -> {
                            if (selectedServer != target) return;
                            target.setStatus(ServerModel.STATUS_OFFLINE);
                            target.setStatusText(I18n.t("unavailable"));
                            statusDot.setFill(Color.web("#FB7185"));
                            monitorPane.setConnectionState(false, false, I18n.t("error_prefix", error), "#FB7185");
                            renderServerList();
                        });
                    }
                });
    }

    private void onSshConnected() {
        selectedServer.setStatus(ServerModel.STATUS_ONLINE);
        selectedServer.setStatusText(I18n.t("online"));
        statusDot.setFill(Color.web("#4ADE80"));
        monitorPane.setConnectionState(true, false, I18n.t("connected_to", selectedServer.getHost()), "#4ADE80");
        renderServerList();

        activeSsh.executeCommand("uname -s 2>/dev/null || uname -s 2>nul || ver", new SshManager.CommandCallback() {
            @Override
            public void onOutput(String output) {
                remoteOs = TelemetryParser.detectOs(output);
                Platform.runLater(() -> {
                    fetchTelemetry(true);
                    startTelemetryPolling();
                    if (showingProcesses) processesPane.start(activeSsh, remoteOs);
                });
            }

            @Override
            public void onError(String error) {
                remoteOs = TelemetryParser.OsType.LINUX;
                Platform.runLater(() -> {
                    fetchTelemetry(true);
                    startTelemetryPolling();
                });
            }
        });
    }

    private void startTelemetryPolling() {
        stopTelemetryPolling();
        telemetryScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "telemetry-poll");
            t.setDaemon(true);
            return t;
        });
        telemetryScheduler.scheduleWithFixedDelay(() -> {
            if (activeSsh != null && activeSsh.isConnected() && !showingProcesses) {
                fetchTelemetry(false);
            }
        }, 5, 5, TimeUnit.SECONDS);
    }

    private void stopTelemetryPolling() {
        if (telemetryScheduler != null) {
            telemetryScheduler.shutdownNow();
            telemetryScheduler = null;
        }
        isFetchingTelemetry.set(false);
    }

    private void fetchTelemetry(boolean includeSysInfo) {
        if (activeSsh == null || !activeSsh.isConnected()) return;
        if (!isFetchingTelemetry.compareAndSet(false, true)) return;

        boolean fetchFull = includeSysInfo || !sysInfoLoaded;
        String cmd = TelemetryParser.buildCommand(remoteOs, fetchFull);
        long startMs = System.currentTimeMillis();

        activeSsh.executeCommand(cmd, new SshManager.CommandCallback() {
            @Override
            public void onOutput(String output) {
                long ping = System.currentTimeMillis() - startMs;
                TelemetryData parsed = telemetryParser.parse(output);
                Platform.runLater(() -> {
                    isFetchingTelemetry.set(false);
                    monitorPane.updatePing(ping);
                    monitorPane.applyTelemetry(parsed);
                    if (fetchFull) sysInfoLoaded = true;
                });
            }

            @Override
            public void onError(String error) {
                Platform.runLater(() -> isFetchingTelemetry.set(false));
            }
        });
    }

    private void showPlaceholder(boolean show) {
        placeholderBox.setVisible(show);
        placeholderBox.setManaged(show);
        if (show) {
            monitorPane.setVisible(false);
            monitorPane.setManaged(false);
            processesPane.setVisible(false);
            processesPane.setManaged(false);
        } else {
            monitorPane.setVisible(!showingProcesses);
            monitorPane.setManaged(!showingProcesses);
            processesPane.setVisible(showingProcesses);
            processesPane.setManaged(showingProcesses);
        }
        updateToolbar();
    }

    private void openServerDialog(ServerModel existing) {
        ServerDialog.show(primaryStage, existing, new ServerDialog.ResultHandler() {
            @Override
            public void onSave(ServerModel server) {
                ServerStorage.saveOrUpdate(server);
                servers.clear();
                servers.addAll(ServerStorage.loadServers());
                updateServerCountChip();
                if (selectedServer != null && selectedServer.getId().equals(server.getId())) {
                    selectedServer = server;
                    updateToolbar();
                }
                renderServerList();
            }

            @Override
            public void onDelete(ServerModel server) {
                ConnectionManager.getInstance().remove(server.getId());
                ServerStorage.deleteServer(server.getId());
                servers.clear();
                servers.addAll(ServerStorage.loadServers());
                updateServerCountChip();
                if (selectedServer != null && selectedServer.getId().equals(server.getId())) {
                    selectedServer = null;
                    showingProcesses = false;
                    compactShowingDetail = false;
                    showPlaceholder(true);
                    updateResponsiveLayout(primaryStage.getScene().getWidth());
                }
                renderServerList();
            }
        });
    }

    private static Color statusColor(int status) {
        return switch (status) {
            case ServerModel.STATUS_ONLINE -> Color.web("#4ADE80");
            case ServerModel.STATUS_CONNECTING -> Color.web("#FBBF24");
            case ServerModel.STATUS_OFFLINE -> Color.web("#FB7185");
            default -> Color.web("#64748B");
        };
    }

    private static String statusHex(int status) {
        return switch (status) {
            case ServerModel.STATUS_ONLINE -> "#4ADE80";
            case ServerModel.STATUS_CONNECTING -> "#FBBF24";
            case ServerModel.STATUS_OFFLINE -> "#FB7185";
            default -> "#64748B";
        };
    }

    public static void main(String[] args) {
        launch(args);
    }
}
