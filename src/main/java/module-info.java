module com.mavenbot {
    requires javafx.controls;
    requires javafx.fxml;

    opens com.mavenbot to javafx.fxml;
    exports com.mavenbot;
}
