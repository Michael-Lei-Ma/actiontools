package com.cbf.actiontools;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.geom.AffineTransform;

public final class HDRobot {

    /** 全屏物理像素截屏 */
    public static BufferedImage captureFullScreen() throws AWTException {
        GraphicsConfiguration gc = getDefaultCfg();
        Rectangle rect = gc.getBounds();          // 物理像素边界
        return new Robot().createScreenCapture(rect);
    }

    /** 指定区域（物理像素）截屏 */
    public static BufferedImage captureArea(int x, int y, int w, int h) throws AWTException {
        return new Robot().createScreenCapture(new Rectangle(x, y, w, h));
    }

    /** 获取主屏配置 */
    private static GraphicsConfiguration getDefaultCfg() {
        return GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getDefaultScreenDevice()
                .getDefaultConfiguration();
    }

    /* 工具类禁止实例化 */
    private HDRobot() {}
}
