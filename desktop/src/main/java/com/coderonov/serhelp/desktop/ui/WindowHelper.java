package com.coderonov.serhelp.desktop.ui;

import javafx.geometry.Rectangle2D;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.util.List;

public class WindowHelper {
    private static final double BORDER = 6.0;

    private final Stage stage;
    private final Runnable onMaximizeChanged;
    private double xOffset, yOffset;
    private double startX, startY, startW, startH;
    private Cursor resizeCursor = Cursor.DEFAULT;

    private boolean maximized = false;
    private double restoreX, restoreY, restoreW = 980, restoreH = 760;

    private WindowHelper(Stage stage, Runnable onMaximizeChanged) {
        this.stage = stage;
        this.onMaximizeChanged = onMaximizeChanged;
    }

    public boolean isMaximized() {
        return maximized;
    }

    public void toggleMaximize() {
        if (maximized) {
            restore();
        } else {
            maximizeToScreen(stage.getX() + stage.getWidth() / 2.0, stage.getY() + 20);
        }
    }

    public void restoreIfMaximized() {
        if (maximized) {
            restore();
        }
    }

    private void maximizeToScreen(double refX, double refY) {
        if (!maximized) {
            restoreX = stage.getX();
            restoreY = stage.getY();
            restoreW = stage.getWidth();
            restoreH = stage.getHeight();
        }
        Screen target = findScreen(refX, refY);
        Rectangle2D vb = target.getVisualBounds();
        stage.setX(vb.getMinX());
        stage.setY(vb.getMinY());
        stage.setWidth(vb.getWidth());
        stage.setHeight(vb.getHeight());
        maximized = true;
        if (onMaximizeChanged != null) onMaximizeChanged.run();
    }

    private void restore() {
        maximized = false;
        stage.setX(restoreX);
        stage.setY(restoreY);
        stage.setWidth(Math.max(stage.getMinWidth(), restoreW));
        stage.setHeight(Math.max(stage.getMinHeight(), restoreH));
        if (onMaximizeChanged != null) onMaximizeChanged.run();
    }

    private static Screen findScreen(double x, double y) {
        List<Screen> screens = Screen.getScreensForRectangle(x, y, 1, 1);
        return screens.isEmpty() ? Screen.getPrimary() : screens.get(0);
    }

    public static WindowHelper attach(Stage stage, Region root, Node titleBar, Runnable onMaximizeChanged) {
        WindowHelper h = new WindowHelper(stage, onMaximizeChanged);

        titleBar.setOnMousePressed(e -> {
            if (e.getClickCount() == 2) {
                h.toggleMaximize();
                return;
            }
            h.xOffset = e.getSceneX();
            h.yOffset = e.getSceneY();
        });

        titleBar.setOnMouseDragged(e -> {
            if (h.resizeCursor != Cursor.DEFAULT) return;
            if (h.maximized) {

                double ratio = e.getSceneX() / Math.max(1, stage.getWidth());
                h.maximized = false;
                stage.setWidth(h.restoreW);
                stage.setHeight(h.restoreH);
                h.xOffset = h.restoreW * ratio;
                if (onMaximizeChanged != null) onMaximizeChanged.run();
            }
            stage.setX(e.getScreenX() - h.xOffset);
            stage.setY(e.getScreenY() - h.yOffset);
        });

titleBar.setOnMouseReleased(e -> {
            if (h.resizeCursor != Cursor.DEFAULT) return;
            Screen scr = findScreen(e.getScreenX(), e.getScreenY());
            Rectangle2D vb = scr.getVisualBounds();
            if (!h.maximized && e.getScreenY() <= vb.getMinY() + 8) {
                h.maximizeToScreen(e.getScreenX(), e.getScreenY());
            }
        });

root.addEventFilter(MouseEvent.MOUSE_MOVED, e -> {
            if (h.maximized) {
                root.setCursor(Cursor.DEFAULT);
                h.resizeCursor = Cursor.DEFAULT;
                return;
            }
            double x = e.getSceneX();
            double y = e.getSceneY();
            double w = stage.getWidth();
            double ht = stage.getHeight();

            boolean left = x < BORDER;
            boolean right = x > w - BORDER;
            boolean top = y < BORDER;
            boolean bottom = y > ht - BORDER;

            Cursor c = Cursor.DEFAULT;
            if (left && top) c = Cursor.NW_RESIZE;
            else if (right && top) c = Cursor.NE_RESIZE;
            else if (left && bottom) c = Cursor.SW_RESIZE;
            else if (right && bottom) c = Cursor.SE_RESIZE;
            else if (left) c = Cursor.W_RESIZE;
            else if (right) c = Cursor.E_RESIZE;
            else if (top) c = Cursor.N_RESIZE;
            else if (bottom) c = Cursor.S_RESIZE;

            h.resizeCursor = c;
            root.setCursor(c);
        });

        root.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
            if (h.resizeCursor != Cursor.DEFAULT) {
                h.startX = e.getScreenX();
                h.startY = e.getScreenY();
                h.startW = stage.getWidth();
                h.startH = stage.getHeight();
                h.xOffset = stage.getX();
                h.yOffset = stage.getY();
            }
        });

        root.addEventFilter(MouseEvent.MOUSE_DRAGGED, e -> {
            if (h.resizeCursor == Cursor.DEFAULT || h.maximized) return;
            double dx = e.getScreenX() - h.startX;
            double dy = e.getScreenY() - h.startY;
            double minW = stage.getMinWidth();
            double minH = stage.getMinHeight();

            if (h.resizeCursor == Cursor.E_RESIZE || h.resizeCursor == Cursor.NE_RESIZE || h.resizeCursor == Cursor.SE_RESIZE) {
                stage.setWidth(Math.max(minW, h.startW + dx));
            }
            if (h.resizeCursor == Cursor.S_RESIZE || h.resizeCursor == Cursor.SE_RESIZE || h.resizeCursor == Cursor.SW_RESIZE) {
                stage.setHeight(Math.max(minH, h.startH + dy));
            }
            if (h.resizeCursor == Cursor.W_RESIZE || h.resizeCursor == Cursor.NW_RESIZE || h.resizeCursor == Cursor.SW_RESIZE) {
                double newW = Math.max(minW, h.startW - dx);
                stage.setX(h.xOffset + (h.startW - newW));
                stage.setWidth(newW);
            }
            if (h.resizeCursor == Cursor.N_RESIZE || h.resizeCursor == Cursor.NE_RESIZE || h.resizeCursor == Cursor.NW_RESIZE) {
                double newH = Math.max(minH, h.startH - dy);
                stage.setY(h.yOffset + (h.startH - newH));
                stage.setHeight(newH);
            }
            e.consume();
        });

        return h;
    }
}
