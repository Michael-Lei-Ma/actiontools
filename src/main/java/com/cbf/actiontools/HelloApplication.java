package com.cbf.actiontools;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;

public class HelloApplication extends Application {


    private void initSystemTray() {
        if (!SystemTray.isSupported()) return;

        try {
            // 加载自定义图标（放在 resources 目录下）
            var url = getClass().getResource("/com/cbf/actiontools/tray.png");
            if (url == null) {
                System.err.println("❌ 图标文件没找到，路径可能错了");
                return;
            }
            BufferedImage image = ImageIO.read(url);
            TrayIcon trayIcon = new TrayIcon(image, "ActionTools");
            trayIcon.setImageAutoSize(true);
            // 右键菜单
            PopupMenu popup = new PopupMenu();
            MenuItem exitItem = new MenuItem("退出");
            exitItem.addActionListener(e -> System.exit(0));
            popup.add(exitItem);
            trayIcon.setPopupMenu(popup);
            SystemTray.getSystemTray().add(trayIcon);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void start(Stage stage) throws IOException {
        initSystemTray();  // ← 加这一行
        stage.initStyle(StageStyle.TRANSPARENT);
        stage.setAlwaysOnTop(true);
        stage.setTitle("ActionToolsFloater");   // 必须非空
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/cbf/actiontools/hello-view.fxml"));
        Scene scene = new Scene(loader.load(), 220, 220);
        scene.setFill(Color.TRANSPARENT);
        HelloController controller = loader.getController();
        controller.setStage(stage);   // 注入 stage

        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}