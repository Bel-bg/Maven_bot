module com.mavenbot {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;
    requires org.kordamp.ikonli.javafx;
    requires io.github.cdimascio.dotenv.java;
    requires com.google.genai;
    requires org.commonmark;
    requires org.kordamp.ikonli.feather;
    requires org.commonmark.ext.gfm.tables;
    requires org.commonmark.ext.gfm.strikethrough;
    requires org.commonmark.ext.task.list.items;

    opens com.mavenbot to javafx.fxml;
    exports com.mavenbot;
}
