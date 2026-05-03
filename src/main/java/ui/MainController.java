package com.mkclinic.ui;

import com.mkclinic.MainApp;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class MainController implements Initializable {

    @FXML private StackPane contentArea;
    @FXML private Button btnDashboard;
    @FXML private Button btnDoctors;
    @FXML private Button btnPatients;
    @FXML private Button btnAppointments;
    @FXML private Button btnSearch;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        showDashboard();
    }

    @FXML public void showDashboard() {
        setActive(btnDashboard);
        loadView("/com/mkclinic/fxml/dashboard.fxml");
    }

    @FXML public void showAppointments() {
        setActive(btnAppointments);
        loadView("/com/mkclinic/fxml/appointments.fxml");
    }

    @FXML public void showPatients() {
        setActive(btnPatients);
        loadView("/com/mkclinic/fxml/patients.fxml");
    }

    @FXML public void showDoctors() {
        setActive(btnDoctors);
        loadView("/com/mkclinic/fxml/doctors.fxml");
    }

    @FXML public void showSearch() {
        setActive(btnSearch);
        loadView("/com/mkclinic/fxml/search.fxml");
    }

    @FXML private void exitApp() {
        Stage stage = (Stage) contentArea.getScene().getWindow();
        stage.close();
    }

    private void loadView(String fxmlPath) {
        try {
            URL resource = MainApp.class.getResource(fxmlPath);
            if (resource == null) {
                System.err.println("❌ FXML not found: " + fxmlPath);
                return;
            }
            FXMLLoader loader = new FXMLLoader(resource);
            Node view = loader.load();

            Object controller = loader.getController();
            if (controller instanceof com.mkclinic.ui.DashboardController) {
                ((com.mkclinic.ui.DashboardController) controller).setMainController(this);
            }

            contentArea.getChildren().setAll(view);
        } catch (IOException e) {
            System.err.println("❌ Could not load: " + fxmlPath);
            e.printStackTrace();
        }
    }

    private void setActive(Button active) {
        btnDashboard.getStyleClass().remove("active");
        btnDoctors.getStyleClass().remove("active");
        btnPatients.getStyleClass().remove("active");
        btnAppointments.getStyleClass().remove("active");
        btnSearch.getStyleClass().remove("active");
        if (!active.getStyleClass().contains("active"))
            active.getStyleClass().add("active");
    }
}