package com.coderonov.serhelp.desktop.ui;

import com.coderonov.serhelp.desktop.i18n.I18n;
import com.coderonov.serhelp.desktop.storage.ServerStorage;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.awt.Desktop;
import java.net.URI;

public class SettingsDialog {
    private static final String GITHUB_URL = "https://github.com/coderonov/SerHelp";
    private static final String TELEGRAM_URL = "https://t.me/nektorik";

    public static void show(Stage owner, ServerStorage.Settings settings, Runnable onSaved) {
        Stage dialog = new Stage();
        dialog.initOwner(owner);
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initStyle(StageStyle.UNDECORATED);
        dialog.setTitle(I18n.t("settings"));
        Icons.applyAppIcon(dialog);

Label titleLbl = new Label(I18n.t("settings"));
        titleLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #F1F5F9;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button btnClose = new Button();
        btnClose.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        btnClose.setAlignment(Pos.CENTER);
        btnClose.getStyleClass().add("win-btn-close");
        btnClose.setGraphic(Icons.close(14));
        btnClose.setOnAction(e -> dialog.close());

        HBox titleBar = new HBox(8, Icons.settings(16), titleLbl, spacer, btnClose);
        titleBar.getStyleClass().add("window-titlebar");
        titleBar.setAlignment(Pos.CENTER_LEFT);
        titleBar.setPadding(new Insets(6, 8, 6, 14));
        titleBar.setMinHeight(38);

Label lblLang = new Label(I18n.t("language"));
        lblLang.setStyle("-fx-font-size: 14px; -fx-text-fill: #F1F5F9;");
        ComboBox<String> cbLang = new ComboBox<>();
        cbLang.getItems().addAll("Русский", "English", "Srpski");
        String cur = settings.language;
        if ("en".equals(cur)) cbLang.getSelectionModel().select(1);
        else if ("sr".equals(cur)) cbLang.getSelectionModel().select(2);
        else cbLang.getSelectionModel().select(0);
        Region langSpacer = new Region();
        HBox.setHgrow(langSpacer, Priority.ALWAYS);
        HBox langCard = new HBox(10, Icons.language(18), lblLang, langSpacer, cbLang);
        langCard.getStyleClass().add("stat-card");
        langCard.setAlignment(Pos.CENTER_LEFT);
        langCard.setPadding(new Insets(12, 14, 12, 14));

CheckBox chkAuto = new CheckBox();
        chkAuto.setSelected(settings.autoConnect);
        VBox autoText = new VBox(2,
                titleLabel(I18n.t("auto_connect")),
                descLabel(I18n.t("auto_connect_desc"))
        );
        HBox.setHgrow(autoText, Priority.ALWAYS);
        HBox autoCard = new HBox(12, autoText, chkAuto);
        autoCard.getStyleClass().add("stat-card");
        autoCard.setAlignment(Pos.CENTER_LEFT);
        autoCard.setPadding(new Insets(12, 14, 12, 14));
        autoCard.setOnMouseClicked(e -> chkAuto.setSelected(!chkAuto.isSelected()));

CheckBox chkKeep = new CheckBox();
        chkKeep.setSelected(settings.keepConnections);
        VBox keepText = new VBox(2,
                titleLabel(I18n.t("keep_connections")),
                descLabel(I18n.t("keep_connections_desc"))
        );
        HBox.setHgrow(keepText, Priority.ALWAYS);
        HBox keepCard = new HBox(12, keepText, chkKeep);
        keepCard.getStyleClass().add("stat-card");
        keepCard.setAlignment(Pos.CENTER_LEFT);
        keepCard.setPadding(new Insets(12, 14, 12, 14));
        keepCard.setOnMouseClicked(e -> chkKeep.setSelected(!chkKeep.isSelected()));

Region divider = new Region();
        divider.setPrefHeight(1);
        divider.setMinHeight(1);
        divider.setMaxHeight(1);
        divider.setStyle("-fx-background-color: #1E293B;");

Label lblVerKey = new Label(I18n.t("info_version_name"));
        lblVerKey.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748B;");
        Region verSpacer = new Region();
        HBox.setHgrow(verSpacer, Priority.ALWAYS);
        Label lblVerVal = new Label("0.1.2 (Desktop)");
        lblVerVal.setStyle("-fx-font-size: 13px; -fx-font-family: 'Consolas', monospace; -fx-text-fill: #F1F5F9;");
        HBox versionCard = new HBox(10, Icons.info(18), lblVerKey, verSpacer, lblVerVal);
        versionCard.getStyleClass().add("stat-card");
        versionCard.setAlignment(Pos.CENTER_LEFT);
        versionCard.setPadding(new Insets(12, 14, 12, 14));

Label lblGhTitle = new Label(I18n.t("source_code"));
        lblGhTitle.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #F1F5F9;");
        Label lblGhUrl = new Label(I18n.t("github_repo"));
        lblGhUrl.setStyle("-fx-font-size: 12px; -fx-font-family: 'Consolas', monospace; -fx-text-fill: #60A5FA;");
        VBox ghText = new VBox(2, lblGhTitle, lblGhUrl);
        HBox.setHgrow(ghText, Priority.ALWAYS);
        HBox githubCard = new HBox(12, Icons.github(24), ghText, Icons.chevronRight(16));
        githubCard.getStyleClass().add("server-card");
        githubCard.setAlignment(Pos.CENTER_LEFT);
        githubCard.setPadding(new Insets(12, 14, 12, 14));
        githubCard.setOnMouseClicked(e -> openUrl(GITHUB_URL));

Label lblCreator = new Label(I18n.t("creator_handle"));
        lblCreator.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-font-family: 'Consolas', monospace; -fx-text-fill: #60A5FA; -fx-cursor: hand;");
        lblCreator.setOnMouseClicked(e -> openUrl(TELEGRAM_URL));
        HBox creatorRow = new HBox(lblCreator);
        creatorRow.setAlignment(Pos.CENTER);
        creatorRow.setPadding(new Insets(4, 0, 0, 0));

Button btnCancel = new Button(I18n.t("cancel"));
        btnCancel.getStyleClass().add("btn-ghost");
        btnCancel.setOnAction(e -> dialog.close());

        Button btnSave = new Button(I18n.t("save"));
        btnSave.getStyleClass().add("btn-primary");
        btnSave.setOnAction(e -> {
            int idx = cbLang.getSelectionModel().getSelectedIndex();
            settings.language = idx == 1 ? "en" : (idx == 2 ? "sr" : "ru");
            settings.autoConnect = chkAuto.isSelected();
            settings.keepConnections = chkKeep.isSelected();
            ServerStorage.saveSettings(settings);
            I18n.setLanguage(settings.language);
            onSaved.run();
            dialog.close();
        });

        HBox buttons = new HBox(10, btnCancel, btnSave);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox body = new VBox(10,
                langCard,
                autoCard,
                keepCard,
                divider,
                versionCard,
                githubCard,
                creatorRow,
                buttons
        );
        body.setPadding(new Insets(16));

        VBox frame = new VBox(titleBar, body);
        frame.getStyleClass().add("window-frame");
        frame.setPrefWidth(410);

        Scene scene = new Scene(frame);
        scene.getStylesheets().add(SettingsDialog.class.getResource("/styles/serhelp-dark.css").toExternalForm());
        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE) dialog.close();
        });

        WindowHelper.attach(dialog, frame, titleBar, null);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    private static Label titleLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 13.5px; -fx-text-fill: #F1F5F9;");
        return l;
    }

    private static Label descLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #94A3B8;");
        l.setWrapText(true);
        return l;
    }

    private static void openUrl(String url) {
        try {
            String os = System.getProperty("os.name", "").toLowerCase();
            if (os.contains("linux")) {
                new ProcessBuilder("xdg-open", url).start();
                return;
            }
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(url));
            }
        } catch (Exception ignored) {}
    }
}
