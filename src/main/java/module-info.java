module com.cbf.actiontools {
    requires javafx.base;
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;

    // 编译时需要，jlink 阶段外挂
  //  requires com.sun.jna.platform;


    requires java.desktop;
    requires java.net.http;

    opens com.cbf.actiontools to javafx.fxml;
    exports com.cbf.actiontools;
}