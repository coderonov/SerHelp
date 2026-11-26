package com.coderonov.serhelp.desktop.ui;

import com.coderonov.serhelp.desktop.i18n.I18n;
import com.coderonov.serhelp.desktop.model.ServerModel;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public class ServerDialog {
    public interface ResultHandler {
        void onSave(ServerModel server);
        void onDelete(ServerModel server);
    }

    public static void show(Stage owner, ServerModel existing, ResultHandler handler) {
        Stage dialog = new Stage();
        dialog.initOwner(owner);
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initStyle(StageStyle.UNDECORATED);
        String title = existing == null ? I18n.t("add_server") : I18n.t("edit_server");
        dialog.setTitle(title);
        Icons.applyAppIcon(dialog);

        Label titleLbl = new Label(title);
        titleLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #F1F5F9;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button btnClose = new Button();
        btnClose.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        btnClose.setAlignment(Pos.CENTER);
        btnClose.getStyleClass().add("win-btn-close");
        btnClose.setGraphic(Icons.close(14));
        btnClose.setOnAction(e -> dialog.close());

        HBox titleBar = new HBox(8, Icons.server(16), titleLbl, spacer, btnClose);
        titleBar.getStyleClass().add("window-titlebar");
        titleBar.setAlignment(Pos.CENTER_LEFT);
        titleBar.setPadding(new Insets(6, 8, 6, 14));
        titleBar.setMinHeight(38);

        TextField tfName = styledField(I18n.t("field_name"), existing != null ? existing.getName() : "");
        TextField tfHost = styledField(I18n.t("field_host"), existing != null ? existing.getHost() : "");
        TextField tfPort = styledField(I18n.t("field_port"), existing != null ? String.valueOf(existing.getPort()) : "22");
        TextField tfUser = styledField(I18n.t("field_username"), existing != null ? existing.getUsername() : "root");
        PasswordField pfPass = new PasswordField();
        pfPass.getStyleClass().add("input-dark");
        pfPass.setPromptText(I18n.t("field_password"));
        if (existing != null && existing.getPassword() != null) pfPass.setText(existing.getPassword());
        TextField tfDesc = styledField(I18n.t("field_description"), existing != null ? existing.getDescription() : "");

        Label lblError = new Label();
        lblError.setStyle("-fx-text-fill: #FB7185; -fx-font-size: 12px;");

        Button btnSave = new Button(I18n.t("save"));
        btnSave.getStyleClass().add("btn-primary");
        btnSave.setOnAction(e -> {
            String name = tfName.getText().trim();
            String host = tfHost.getText().trim();
            String user = tfUser.getText().trim();
            if (name.isEmpty() || host.isEmpty() || user.isEmpty()) {
                lblError.setText(I18n.t("required_field"));
                return;
            }
            int port = 22;
            try {
                port = Integer.parseInt(tfPort.getText().trim());
            } catch (NumberFormatException ignored) {}

            ServerModel model = existing != null ? existing : new ServerModel();
            model.setName(name);
            model.setHost(host);
            model.setPort(port);
            model.setUsername(user);
            model.setPassword(pfPass.getText());
            model.setDescription(tfDesc.getText().trim());
            handler.onSave(model);
            dialog.close();
        });

        Button btnCancel = new Button(I18n.t("cancel"));
        btnCancel.getStyleClass().add("btn-ghost");
        btnCancel.setOnAction(e -> dialog.close());

        HBox buttons = new HBox(10);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        if (existing != null) {
            Button btnDelete = new Button(I18n.t("delete"));
            btnDelete.getStyleClass().add("btn-danger");
            btnDelete.setOnAction(e -> {
                if (confirmDarkDelete(dialog)) {
                    handler.onDelete(existing);
                    dialog.close();
                }
            });
            HBox btnSpacer = new HBox();
            HBox.setHgrow(btnSpacer, Priority.ALWAYS);
            buttons.getChildren().addAll(btnDelete, btnSpacer, btnCancel, btnSave);
        } else {
            buttons.getChildren().addAll(btnCancel, btnSave);
        }

        VBox body = new VBox(12,
                labeled(I18n.t("field_name"), tfName),
                labeled(I18n.t("field_host"), tfHost),
                new HBox(10, labeled(I18n.t("field_port"), tfPort), labeled(I18n.t("field_username"), tfUser)),
                labeled(I18n.t("field_password"), pfPass),
                labeled(I18n.t("field_description"), tfDesc),
                lblError,
                buttons
        );
        body.setPadding(new Insets(18));

        VBox frame = new VBox(titleBar, body);
        frame.getStyleClass().add("window-frame");
        frame.setPrefWidth(410);

        Scene scene = new Scene(frame);
        scene.getStylesheets().add(ServerDialog.class.getResource("/styles/serhelp-dark.css").toExternalForm());
        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE) dialog.close();
        });

        WindowHelper.attach(dialog, frame, titleBar, null);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    private static boolean confirmDarkDelete(Stage owner) {
        final boolean[] confirmed = {false};
        Stage c = new Stage();
        c.initOwner(owner);
        c.initModality(Modality.APPLICATION_MODAL);
        c.initStyle(StageStyle.UNDECORATED);

        Label t = new Label(I18n.t("confirm_delete"));
        t.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #F1F5F9;");
        Label msg = new Label(I18n.t("confirm_delete_msg"));
        msg.getStyleClass().add("text-secondary");
        msg.setWrapText(true);

        Button no = new Button(I18n.t("cancel"));
        no.getStyleClass().add("btn-ghost");
        no.setOnAction(e -> c.close());

        Button yes = new Button(I18n.t("delete"));
        yes.getStyleClass().add("btn-danger");
        yes.setOnAction(e -> {
            confirmed[0] = true;
            c.close();
        });

        HBox row = new HBox(10, no, yes);
        row.setAlignment(Pos.CENTER_RIGHT);

        VBox frame = new VBox(12, t, msg, row);
        frame.getStyleClass().add("window-frame");
        frame.setPadding(new Insets(18));
        frame.setPrefWidth(320);

        Scene s = new Scene(frame);
        s.getStylesheets().add(ServerDialog.class.getResource("/styles/serhelp-dark.css").toExternalForm());
        s.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE) c.close();
        });
        c.setScene(s);
        c.showAndWait();
        return confirmed[0];
    }

    private static TextField styledField(String prompt, String value) {
        TextField tf = new TextField(value != null ? value : "");
        tf.getStyleClass().add("input-dark");
        tf.setPromptText(prompt);
        return tf;
    }

    private static VBox labeled(String title, javafx.scene.Node field) {
        Label l = new Label(title);
        l.getStyleClass().add("text-secondary");
        l.setStyle("-fx-font-size: 11.5px;");
        VBox box = new VBox(4, l, field);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }
}
