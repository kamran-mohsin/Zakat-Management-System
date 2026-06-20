module com.example.zakatmanagementsystem {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    opens com.example.zakatmanagementsystem to javafx.fxml;
    exports com.example.zakatmanagementsystem;
    exports controllers;
    exports models;
    exports services;
}