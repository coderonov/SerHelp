package com.coderonov.serhelp.desktop.ui;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.transform.Scale;
import javafx.stage.Stage;

import java.io.InputStream;

public class Icons {

    private static Image appIcon;

    public static void applyAppIcon(Stage stage) {
        try {
            if (appIcon == null) {
                try (InputStream is = Icons.class.getResourceAsStream("/icons/serhelp.png")) {
                    if (is != null) appIcon = new Image(is);
                }
            }
            if (appIcon != null) {
                stage.getIcons().setAll(appIcon);
            }
        } catch (Exception ignored) {}
    }

    public static Node terminalLogo(double size) {
        SVGPath bg = path("M4,4h16c1.1,0 2,0.9 2,2v12c0,1.1 -0.9,2 -2,2H4c-1.1,0 -2,-0.9 -2,-2V6C2,4.9 2.9,4 4,4z");
        bg.setFill(Color.web("#38BDF8", 0.15));

        SVGPath border = path("M4,4h16c1.1,0 2,0.9 2,2v12c0,1.1 -0.9,2 -2,2H4c-1.1,0 -2,-0.9 -2,-2V6C2,4.9 2.9,4 4,4z");
        border.setFill(Color.TRANSPARENT);
        border.setStroke(Color.web("#38BDF8"));
        border.setStrokeWidth(1.5);

        SVGPath prompt = path("M6.5,9.5l3,2.5 -3,2.5");
        prompt.setFill(Color.TRANSPARENT);
        prompt.setStroke(Color.web("#4ADE80"));
        prompt.setStrokeWidth(2.0);
        prompt.setStrokeLineCap(StrokeLineCap.ROUND);
        prompt.setStrokeLineJoin(StrokeLineJoin.ROUND);

        SVGPath cursor = path("M12,16h5");
        cursor.setFill(Color.TRANSPARENT);
        cursor.setStroke(Color.web("#38BDF8"));
        cursor.setStrokeWidth(2.0);
        cursor.setStrokeLineCap(StrokeLineCap.ROUND);

        return wrap(size, bg, border, prompt, cursor);
    }

    public static Node server(double size) {
        return server(size, "#38BDF8", 0.08);
    }

    public static Node serverWhite(double size) {
        return server(size, "#FFFFFF", 0.12);
    }

    private static Node server(double size, String strokeHex, double fillAlpha) {
        SVGPath top = path("M4,3h16c0.55,0 1,0.45 1,1v4c0,0.55 -0.45,1 -1,1H4C3.45,9 3,8.55 3,8V4C3,3.45 3.45,3 4,3z");
        top.setStroke(Color.web(strokeHex));
        top.setStrokeWidth(1.5);
        top.setFill(Color.web(strokeHex, fillAlpha));

        SVGPath bottom = path("M4,13h16c0.55,0 1,0.45 1,1v4c0,0.55 -0.45,1 -1,1H4C3.45,19 3,18.55 3,18V14C3,13.45 3.45,13 4,13z");
        bottom.setStroke(Color.web(strokeHex));
        bottom.setStrokeWidth(1.5);
        bottom.setFill(Color.web(strokeHex, fillAlpha));

        SVGPath led1 = path("M6.5,6m-1,0a1,1 0,1 1,2 0a1,1 0,1 1,-2 0");
        led1.setFill(Color.web("#4ADE80"));

        SVGPath led2 = path("M6.5,16m-1,0a1,1 0,1 1,2 0a1,1 0,1 1,-2 0");
        led2.setFill(Color.web("#4ADE80"));

        SVGPath line = path("M12,9v4");
        line.setStroke(Color.web("#64748B"));
        line.setStrokeWidth(1.5);
        line.setStrokeLineCap(StrokeLineCap.ROUND);

        return wrap(size, top, bottom, led1, led2, line);
    }

    public static Node settings(double size) {
        SVGPath p = path("M19.14,12.94c0.04,-0.31 0.06,-0.63 0.06,-0.94c0,-0.31 -0.02,-0.63 -0.06,-0.94l2.03,-1.58c0.18,-0.14 0.23,-0.41 0.12,-0.61l-1.92,-3.32c-0.12,-0.22 -0.37,-0.29 -0.59,-0.22l-2.39,0.96c-0.5,-0.38 -1.03,-0.7 -1.62,-0.94L14.4,2.81c-0.04,-0.24 -0.24,-0.41 -0.48,-0.41h-3.84c-0.24,0 -0.43,0.17 -0.47,0.41L9.25,5.35C8.66,5.59 8.12,5.92 7.63,6.29L5.24,5.33c-0.22,-0.08 -0.47,0 -0.59,0.22L2.74,8.87C2.62,9.08 2.66,9.34 2.86,9.48l2.03,1.58C4.84,11.36 4.8,11.69 4.8,12s0.02,0.64 0.07,0.94l-2.03,1.58c-0.18,0.14 -0.23,0.41 -0.12,0.61l1.92,3.32c0.12,0.22 0.37,0.29 0.59,0.22l2.39,-0.96c0.5,0.38 1.03,0.7 1.62,0.94l0.36,2.54c0.05,0.24 0.24,0.41 0.48,0.41h3.84c0.24,0 0.44,-0.17 0.47,-0.41l0.36,-2.54c0.59,-0.24 1.13,-0.56 1.62,-0.94l2.39,0.96c0.22,0.08 0.47,0 0.59,-0.22l1.92,-3.32c0.12,-0.22 0.07,-0.47 -0.12,-0.61L19.14,12.94zM12,15.6c-1.98,0 -3.6,-1.62 -3.6,-3.6s1.62,-3.6 3.6,-3.6s3.6,1.62 3.6,3.6S13.98,15.6 12,15.6z");
        p.setFill(Color.web("#94A3B8"));
        return wrap(size, p);
    }

    public static Node back(double size) {
        SVGPath p = path("M20,11H7.83l5.59,-5.59L12,4l-8,8 8,8 1.41,-1.41L7.83,13H20v-2z");
        p.setFill(Color.web("#E6EDF3"));
        return wrap(size, p);
    }

    public static Node edit(double size) {
        SVGPath p = path("M3,17.25V21h3.75L17.81,9.94l-3.75,-3.75L3,17.25zM20.71,7.04c0.39,-0.39 0.39,-1.02 0,-1.41l-2.34,-2.34c-0.39,-0.39 -1.02,-0.39 -1.41,0l-1.83,1.83 3.75,3.75 1.83,-1.83z");
        p.setFill(Color.web("#94A3B8"));
        return wrap(size, p);
    }

    public static Node refresh(double size) {
        SVGPath arc = path("M17.65,6.35C16.2,4.9 14.21,4 12,4c-4.42,0 -7.99,3.58 -7.99,8s3.57,8 7.99,8c3.73,0 6.84,-2.55 7.73,-6");
        arc.setFill(Color.TRANSPARENT);
        arc.setStroke(Color.web("#94A3B8"));
        arc.setStrokeWidth(2.0);
        arc.setStrokeLineCap(StrokeLineCap.ROUND);

        SVGPath arrow = path("M20,4v6h-6l3,-3");
        arrow.setFill(Color.web("#94A3B8"));
        return wrap(size, arc, arrow);
    }

    public static Node add(double size) {
        SVGPath p = path("M19,13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z");
        p.setFill(Color.WHITE);
        return wrap(size, p);
    }

    public static Node chevronRight(double size) {
        SVGPath p = path("M10,6L8.59,7.41 13.17,12l-4.58,4.59L10,18l6,-6z");
        p.setFill(Color.web("#8B949E", 0.55));
        return wrap(size, p);
    }

    public static Node windowToggle(double size, boolean compact) {
        SVGPath outer = path("M4,4h16c1.1,0 2,0.9 2,2v12c0,1.1 -0.9,2 -2,2H4c-1.1,0 -2,-0.9 -2,-2V6C2,4.9 2.9,4 4,4z");
        outer.setFill(Color.TRANSPARENT);
        outer.setStroke(Color.web("#94A3B8"));
        outer.setStrokeWidth(1.6);

        if (compact) {
            SVGPath expand = path("M14,8h4v4 M18,8l-5,5 M10,16H6v-4 M6,16l5,-5");
            expand.setFill(Color.TRANSPARENT);
            expand.setStroke(Color.web("#94A3B8"));
            expand.setStrokeWidth(1.6);
            expand.setStrokeLineCap(StrokeLineCap.ROUND);
            return wrap(size, outer, expand);
        } else {
            SVGPath split = path("M9,4v16");
            split.setFill(Color.TRANSPARENT);
            split.setStroke(Color.web("#94A3B8"));
            split.setStrokeWidth(1.6);
            return wrap(size, outer, split);
        }
    }

    public static Node minimize(double size) {
        SVGPath p = path("M6,12h12");
        p.setFill(Color.TRANSPARENT);
        p.setStroke(Color.web("#94A3B8"));
        p.setStrokeWidth(1.8);
        p.setStrokeLineCap(StrokeLineCap.ROUND);
        return wrap(size, p);
    }

    public static Node maximize(double size, boolean isMaximized) {
        if (isMaximized) {
            SVGPath back = path("M8,6h9c0.55,0 1,0.45 1,1v9");
            back.setFill(Color.TRANSPARENT);
            back.setStroke(Color.web("#94A3B8"));
            back.setStrokeWidth(1.5);
            SVGPath front = path("M6,9h9v9H6z");
            front.setFill(Color.TRANSPARENT);
            front.setStroke(Color.web("#94A3B8"));
            front.setStrokeWidth(1.5);
            return wrap(size, back, front);
        }
        SVGPath box = path("M6,6h12v12H6z");
        box.setFill(Color.TRANSPARENT);
        box.setStroke(Color.web("#94A3B8"));
        box.setStrokeWidth(1.6);
        return wrap(size, box);
    }

    public static Node close(double size) {
        SVGPath p = path("M7,7l10,10 M17,7L7,17");
        p.setFill(Color.TRANSPARENT);
        p.setStroke(Color.web("#94A3B8"));
        p.setStrokeWidth(1.8);
        p.setStrokeLineCap(StrokeLineCap.ROUND);
        return wrap(size, p);
    }

    public static Node github(double size) {
        SVGPath p = path("M12,2C6.477,2 2,6.484 2,12.017c0,4.425 2.865,8.18 6.839,9.504 0.5,0.092 0.682,-0.217 0.682,-0.483 0,-0.237 -0.008,-0.868 -0.013,-1.703 -2.782,0.605 -3.369,-1.343 -3.369,-1.343 -0.454,-1.158 -1.11,-1.466 -1.11,-1.466 -0.908,-0.62 0.069,-0.608 0.069,-0.608 1.003,0.07 1.53,1.032 1.53,1.032 0.892,1.53 2.341,1.088 2.91,0.832 0.092,-0.647 0.35,-1.088 0.636,-1.338 -2.22,-0.253 -4.555,-1.113 -4.555,-4.951 0,-1.093 0.39,-1.988 1.029,-2.688 -0.103,-0.253 -0.446,-1.272 0.098,-2.65 0,0 0.84,-0.27 2.75,1.026A9.564,9.564 0 0,1 12,6.844c0.85,0.004 1.705,0.115 2.504,0.337 1.909,-1.296 2.747,-1.027 2.747,-1.027 0.546,1.379 0.202,2.398 0.1,2.651 0.64,0.7 1.028,1.595 1.028,2.688 0,3.848 -2.339,4.695 -4.566,4.943 0.359,0.309 0.678,0.92 0.678,1.855 0,1.338 -0.012,2.419 -0.012,2.747 0,0.268 0.18,0.58 0.688,0.482A10.019,10.019 0 0,0 22,12.017C22,6.484 17.522,2 12,2z");
        p.setFill(Color.web("#E2E8F0"));
        return wrap(size, p);
    }

    public static Node language(double size) {
        SVGPath p = path("M11.99,2C6.47,2 2,6.48 2,12s4.47,10 9.99,10C17.52,22 22,17.52 22,12S17.52,2 11.99,2zM18.92,8h-2.95c-0.32,-1.25 -0.78,-2.45 -1.38,-3.56 1.84,0.63 3.37,1.91 4.33,3.56zM12,4.04c0.83,1.2 1.48,2.53 1.91,3.96h-3.82c0.43,-1.43 1.08,-2.76 1.91,-3.96zM4.26,14C4.1,13.36 4,12.69 4,12s0.1,-1.36 0.26,-2h3.38c-0.08,0.66 -0.14,1.32 -0.14,2 0,0.68 0.06,1.34 0.14,2L4.26,14zM5.08,16h2.95c0.32,1.25 0.78,2.45 1.38,3.56 -1.84,-0.63 -3.37,-1.9 -4.33,-3.56zM8.03,8L5.08,8c0.96,-1.66 2.49,-2.93 4.33,-3.56C8.81,5.55 8.35,6.75 8.03,8zM12,19.96c-0.83,-1.2 -1.48,-2.53 -1.91,-3.96h3.82c-0.43,1.43 -1.08,2.76 -1.91,3.96zM14.34,14L9.66,14c-0.09,-0.66 -0.16,-1.32 -0.16,-2 0,-0.68 0.07,-1.35 0.16,-2h4.68c0.09,0.65 0.16,1.32 0.16,2 0,0.68 -0.07,1.34 -0.16,2zM14.59,19.56c0.6,-1.11 1.06,-2.31 1.38,-3.56h2.95c-0.96,1.65 -2.49,2.93 -4.33,3.56zM16.36,14c0.08,-0.66 0.14,-1.32 0.14,-2 0,-0.68 -0.06,-1.34 -0.14,-2h3.38c0.16,0.64 0.26,1.31 0.26,2s-0.1,1.36 -0.26,2h-3.38z");
        p.setFill(Color.web("#38BDF8"));
        return wrap(size, p);
    }

    public static Node info(double size) {
        SVGPath p = path("M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2zM13,17h-2v-6h2v6zM13,9h-2L11,7h2v2z");
        p.setFill(Color.web("#64748B"));
        return wrap(size, p);
    }

    private static SVGPath path(String d) {
        SVGPath p = new SVGPath();
        p.setContent(d);
        return p;
    }

    private static Pane wrap(double size, Node... nodes) {
        Group g = new Group();
        Rectangle bounds = new Rectangle(0, 0, 24, 24);
        bounds.setFill(Color.TRANSPARENT);
        g.getChildren().add(bounds);
        g.getChildren().addAll(nodes);
        double scale = size / 24.0;
        g.getTransforms().add(new Scale(scale, scale, 0, 0));

        Pane box = new Pane(g);
        box.setMinSize(size, size);
        box.setPrefSize(size, size);
        box.setMaxSize(size, size);
        return box;
    }
}
