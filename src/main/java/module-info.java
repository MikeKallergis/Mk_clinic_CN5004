module com.mkclinic {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;
    requires com.opencsv;
    requires java.desktop;

    opens com.mkclinic to javafx.fxml;
    opens com.mkclinic.ui to javafx.fxml;
    opens com.mkclinic.model to javafx.base;
    opens com.mkclinic.repository to javafx.base;
    opens com.mkclinic.service to javafx.base;

    exports com.mkclinic;
    exports com.mkclinic.ui;
    exports com.mkclinic.model;
    exports com.mkclinic.service;
    exports com.mkclinic.repository;
}