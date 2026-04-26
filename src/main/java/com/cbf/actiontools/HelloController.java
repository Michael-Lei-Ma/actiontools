package com.cbf.actiontools;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.fxml.FXML;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.DialogPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.stage.Screen;
import javafx.stage.Stage;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef;
import javafx.stage.StageStyle;
import javafx.util.Duration;
import javafx.scene.control.Label;
import javafx.geometry.Insets;
//import javafx.scene.paint.Color;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javafx.scene.Cursor;
import javafx.scene.input.MouseEvent;

import java.net.URI;
import java.io.ByteArrayOutputStream;
import java.util.concurrent.atomic.AtomicBoolean;

public class HelloController {

    private final AtomicBoolean capturing = new AtomicBoolean(false);   // 截图互斥
    private static final Duration DBL_CLICK_GAP = Duration.millis(500); // 同一双击的容忍间隔

    @FXML
    private StackPane root;

    private Stage stage;
    @FXML
    private ImageView iconView;

    private double offsetX, offsetY;

    public void initialize() {
        /* 给 ImageView 绑定拖拽 */
        iconView.setOnMousePressed(e -> {
            offsetX = e.getSceneX();
            offsetY = e.getSceneY();
        });
        iconView.setPickOnBounds(false);
        iconView.setOnMouseEntered(e -> iconView.setCursor(Cursor.HAND));
        iconView.setOnMouseExited(e -> iconView.setCursor(Cursor.DEFAULT));
        iconView.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2)
                onIconDoubleClicked(e);
        });

        iconView.setOnMouseDragged(e -> {
            Stage stage = (Stage) iconView.getScene().getWindow();
            stage.setX(e.getScreenX() - offsetX);
            stage.setY(e.getScreenY() - offsetY);
        });
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    private void showSuccessTipFX() {
        Stage tipStage = new Stage();
        tipStage.initStyle(StageStyle.TRANSPARENT);
        tipStage.setAlwaysOnTop(true);

        Label label = new Label("截图上传成功！");
        label.setStyle("-fx-background-color: rgba(0,200,255,0.9); -fx-text-fill: white; -fx-padding: 20; -fx-font-size: 18; -fx-background-radius: 10;");

        StackPane root = new StackPane(label);
        root.setStyle("-fx-background-color: transparent;");
        Scene scene = new Scene(root);
        scene.setFill(null);
        tipStage.setScene(scene);

        // 显示在右下角
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        tipStage.setX(screen.getMaxX() - 250);
        tipStage.setY(screen.getMaxY() - 100);

        tipStage.show();

        // 3 秒后淡出关闭
        FadeTransition fade = new FadeTransition(Duration.seconds(3), root);
        fade.setFromValue(1);
        fade.setToValue(0);
        fade.setOnFinished(e -> tipStage.close());
        fade.play();
    }


    @FXML
    private void onIconDoubleClicked(MouseEvent event) {
        if (event.getClickCount() != 2) return;
        if (!capturing.compareAndSet(false, true)) return;   // 防重入

        /* 1. 图标同步闪隐 300 ms（1→0→1） */
        FadeTransition fade = new FadeTransition(Duration.millis(500), root);
        fade.setFromValue(1.0);
        fade.setToValue(0.0);
        fade.setAutoReverse(true);
        fade.setCycleCount(2);
        fade.play();
        hideWindow(true);
        PauseTransition wait = new PauseTransition(Duration.millis(500));
        wait.setOnFinished(e -> {
            BufferedImage screenshot = captureScreen();
            hideWindow(false);          // 恢复窗口
            capturing.set(false);       // 释放锁
            ByteArrayOutputStream os = new ByteArrayOutputStream();
            try {
                ImageIO.write(screenshot, "png", os);
            } catch (IOException ex) {
                ex.printStackTrace();
                return;
            }
            byte[] pngBytes = os.toByteArray();
            String boundary = "----" + System.currentTimeMillis();
            String header =
                    "--" + boundary + "\r\n" +
                            "Content-Disposition: form-data; name=\"file\"; filename=\"screenshot.png\"\r\n" +
                            "Content-Type: image/png\r\n\r\n";
            String footer = "\r\n--" + boundary + "--\r\n";

            ByteArrayOutputStream reqOs = new ByteArrayOutputStream();
            try {
                reqOs.write(header.getBytes());
                reqOs.write(pngBytes);
                reqOs.write(footer.getBytes());
            }  catch (Exception e1) {
                e1.printStackTrace();
                return;
            }

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://10.255.100.202:8000/upload?token=cbf123456."))
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(reqOs.toByteArray()))
                    .build();
            HttpClient client = HttpClient.newHttpClient();
            client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenAccept(res -> {
                        System.out.println("上传结果：" + res.statusCode() + " " + res.body());
                        showSuccessTip();
                    })
                    .exceptionally(ex -> {
                        ex.printStackTrace();
                        javafx.application.Platform.runLater(() ->
                                showErrorAlert("ERROR：\n" + ex.getMessage()));
                        return null;
                    });
        });
        wait.play();
    }

    /* 红色错误弹窗 */
    private void showErrorAlert(String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("截图失败");
        alert.setHeaderText(null);
        alert.setContentText(msg);

        DialogPane dp = alert.getDialogPane();
        // 红色背景 + 白色文字
        dp.setStyle("-fx-background-color: #c62828; -fx-text-fill: white;");
        // 让按钮也可见
        dp.lookup(".button").setStyle("-fx-text-fill: black;");
        // 去掉默认图标区域，防止白色方块
        dp.setMinHeight(Region.USE_PREF_SIZE);
        alert.showAndWait();
    }

    private void showSuccessTip() {
        // 系统托盘气泡
        try {
            SystemTray tray = SystemTray.getSystemTray();
            BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = image.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0, 200, 255, 220));
            g2.fillOval(0, 0, 64, 64);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 36));
            g2.drawString("✓", 18, 42);
            g2.dispose();
            TrayIcon icon = new TrayIcon(image, "ActionTools");
            icon.setImageAutoSize(true);
            tray.add(icon);
            icon.displayMessage("太棒喽！！！", "成功", TrayIcon.MessageType.NONE);
            // 2 秒后移除
            new Thread(() -> {
                try { Thread.sleep(2000); } catch (InterruptedException ignored) {}
                tray.remove(icon);
            }).start();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void onHelloButtonClick() {

        /* 让图标（整个窗口内容）同步隐藏 300 ms */
        FadeTransition fade = new FadeTransition(Duration.millis(500), root);
        fade.setFromValue(1.0);
        fade.setToValue(0.0);
        fade.setAutoReverse(true);
        fade.setCycleCount(2);   // 0→1→0 相当于 300 ms 消失 + 300 ms 显现
        fade.play();

        hideWindow(true);                 // 1. 隐藏窗口
        BufferedImage screenshot = captureScreen();
        hideWindow(false);                // 2. 恢复窗口

        File dir = new File("C:\\Users\\hujl\\Desktop\\tupian\\jietu");
        dir.mkdirs();
        File out = new File(dir,
                "screenshot_" + LocalDateTime.now().format(
                        DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".png");
        try {
            ImageIO.write(screenshot, "png", out);
        } catch (IOException e) {
            showErrorAlert("error，但保存文件失败：\n" + e.getMessage());
            e.printStackTrace();
        }
    }

    /* 隐藏/显示窗口（系统级） */
    private void hideWindow(boolean hide) {
        WinDef.HWND hwnd = User32.INSTANCE.FindWindow(null, stage.getTitle());
        int SW_HIDE = 0;
        int SW_SHOW = 5;
        User32.INSTANCE.ShowWindow(hwnd, hide ? SW_HIDE : SW_SHOW);
    }

    private BufferedImage captureScreen() {
        try {
            Robot robot = new Robot();
            Rectangle screen = new Rectangle(
                    Toolkit.getDefaultToolkit().getScreenSize());
            return robot.createScreenCapture(screen);
        } catch (AWTException e) {
            showErrorAlert("ERROR，请检查系统权限或屏幕状态。");
            return null;   // 调用方需判空
        }
    }
}