package com.coderonov.serhelp.desktop.ui;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.StrokeLineCap;
import javafx.util.Duration;

public class CircularGauge extends VBox {
    private final DoubleProperty progress = new SimpleDoubleProperty(0);
    private final Arc activeArc;
    private final Label lblPercent;
    private final Label lblTitle;
    private final Label lblDetail;
    private Timeline timeline;

    public CircularGauge(String title, String accentHex) {
        getStyleClass().add("stat-card");
        setAlignment(Pos.TOP_CENTER);
        setSpacing(4);
        setStyle("-fx-padding: 12;");
        setMaxWidth(Double.MAX_VALUE);

        lblTitle = new Label(title);
        lblTitle.getStyleClass().add("section-title");

        double size = 64;
        double center = size / 2.0;
        double radius = 27;
        double stroke = 5.5;

        Circle track = new Circle(center, center, radius);
        track.setFill(Color.TRANSPARENT);
        track.setStroke(Color.web("#1E293B"));
        track.setStrokeWidth(stroke);

        activeArc = new Arc(center, center, radius, radius, 90, 0);
        activeArc.setType(ArcType.OPEN);
        activeArc.setFill(Color.TRANSPARENT);
        activeArc.setStroke(Color.web(accentHex));
        activeArc.setStrokeWidth(stroke);
        activeArc.setStrokeLineCap(StrokeLineCap.ROUND);

        progress.addListener((obs, oldV, newV) ->
                activeArc.setLength(-360.0 * (newV.doubleValue() / 100.0)));

        Pane ringPane = new Pane(track, activeArc);
        ringPane.setPrefSize(size, size);
        ringPane.setMinSize(size, size);
        ringPane.setMaxSize(size, size);

        lblPercent = new Label("—");
        lblPercent.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-font-family: 'Consolas', monospace; -fx-text-fill: " + accentHex + ";");

        StackPane ring = new StackPane(ringPane, lblPercent);
        ring.setPrefSize(size, size);
        ring.setMinSize(size, size);
        ring.setMaxSize(size, size);
        VBox.setMargin(ring, new Insets(6, 0, 2, 0));

        lblDetail = new Label();
        lblDetail.setStyle("-fx-font-size: 11px; -fx-font-family: 'Consolas', monospace; -fx-text-fill: #64748B;");
        lblDetail.setVisible(false);
        lblDetail.setManaged(false);

        getChildren().addAll(lblTitle, ring, lblDetail);
    }

    public void setTitle(String title) {
        lblTitle.setText(title);
    }

    public void setValue(Integer percent, String detail) {
        if (percent == null) {
            reset();
            return;
        }
        int clamped = Math.max(0, Math.min(100, percent));
        lblPercent.setText(clamped + "%");
        if (detail != null && !detail.isEmpty()) {
            lblDetail.setText(detail);
            lblDetail.setVisible(true);
            lblDetail.setManaged(true);
        } else {
            lblDetail.setVisible(false);
            lblDetail.setManaged(false);
        }

        if (timeline != null) timeline.stop();
        timeline = new Timeline(new KeyFrame(Duration.millis(420), new KeyValue(progress, clamped)));
        timeline.play();
    }

    public void reset() {
        if (timeline != null) timeline.stop();
        progress.set(0);
        lblPercent.setText("—");
        lblDetail.setVisible(false);
        lblDetail.setManaged(false);
    }
}
