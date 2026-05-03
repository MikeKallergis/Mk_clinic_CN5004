package com.mkclinic.ui;

import com.mkclinic.MainApp;
import com.mkclinic.model.Appointment;
import com.mkclinic.model.Doctor;
import com.mkclinic.model.Patient;
import com.mkclinic.service.ClinicService;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

public class DoctorController implements Initializable {

    @FXML private TextField         doctorSearch;
    @FXML private Label             doctorCountLabel;
    @FXML private TableView<Doctor> doctorTable;
    @FXML private TableColumn<Doctor, Integer> dColId;
    @FXML private TableColumn<Doctor, String>  dColName;
    @FXML private TableColumn<Doctor, String>  dColSpecialty;
    @FXML private TableColumn<Doctor, Integer> dColAppCount;
    @FXML private TableColumn<Doctor, Void>    dColCalendar;

    private ClinicService          service;
    private ObservableList<Doctor> allDoctors;
    private FilteredList<Doctor>   filteredDoctors;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        service = MainApp.getService();
        setupTable();
        loadDoctors();
        setupSearch();
    }

    private void setupTable() {
        doctorTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        dColId.setCellValueFactory(data ->
                new SimpleIntegerProperty(data.getValue().getId()).asObject());
        dColName.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getName()));
        dColSpecialty.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getSpecialty()));
        dColAppCount.setCellValueFactory(data ->
                new SimpleIntegerProperty(
                        service.getAppointmentsForDoctor(
                                data.getValue().getId()).size()).asObject());

        dColCalendar.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button("Ημερολόγιο");
            {
                btn.getStyleClass().add("btn-ghost");
                btn.setOnAction(e -> openCalendarPopup(
                        getTableView().getItems().get(getIndex())));
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });
    }

    private void loadDoctors() {
        allDoctors      = FXCollections.observableArrayList(service.getAllDoctors());
        filteredDoctors = new FilteredList<>(allDoctors, d -> true);
        doctorTable.setItems(filteredDoctors);
        doctorCountLabel.setText(allDoctors.size() + " ιατροί");
    }

    private void setupSearch() {
        doctorSearch.textProperty().addListener((obs, old, query) ->
                filteredDoctors.setPredicate(d -> {
                    if (query == null || query.isBlank()) return true;
                    String q = query.toLowerCase(new java.util.Locale("el", "GR"));
                    return d.getName().toLowerCase(
                            new java.util.Locale("el", "GR")).contains(q)
                            || d.getSpecialty().toLowerCase(
                            new java.util.Locale("el", "GR")).contains(q);
                }));
    }

    // ── Add Doctor Dialog ─────────────────────────────────────────────────────

    @FXML
    private void addDoctor() {
        Dialog<Doctor> dialog = new Dialog<>();
        dialog.setTitle("Νέος Ιατρός");
        dialog.setHeaderText("Εισαγωγή στοιχείων νέου ιατρού");

        ButtonType saveBtn = new ButtonType(
                "Αποθήκευση", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes()
                .addAll(saveBtn, ButtonType.CANCEL);

        TextField nameField      = new TextField();
        nameField.setPromptText("Ονοματεπώνυμο");
        TextField specialtyField = new TextField();
        specialtyField.setPromptText("Ειδικότητα (π.χ. ΚΑΡΔΙΟΛΟΓΟΣ)");

        VBox form = new VBox(10,
                new Label("Ονοματεπώνυμο:"), nameField,
                new Label("Ειδικότητα:"),    specialtyField);
        form.setStyle("-fx-padding: 16;");
        dialog.getDialogPane().setContent(form);

        // Focus on name field when dialog opens
        dialog.setOnShown(e -> nameField.requestFocus());

        dialog.setResultConverter(btn -> {
            if (btn == saveBtn &&
                    !nameField.getText().isBlank() &&
                    !specialtyField.getText().isBlank()) {
                return new Doctor(0,
                        nameField.getText().trim(),
                        specialtyField.getText().trim());
            }
            return null;
        });

        dialog.showAndWait().ifPresent(d -> {
            try {
                service.addDoctor(d.getName(), d.getSpecialty());
                loadDoctors();
                showInfo("Ο ιατρός " + d.getName().toUpperCase() +
                        " προστέθηκε επιτυχώς.");
            } catch (Exception e) {
                new Alert(Alert.AlertType.ERROR,
                        "Σφάλμα: " + e.getMessage()).showAndWait();
            }
        });
    }

    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("MK Clinic");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // ── Calendar Popup ────────────────────────────────────────────────────────

    private void openCalendarPopup(Doctor doctor) {
        Stage popup = new Stage();
        popup.initModality(Modality.APPLICATION_MODAL);
        popup.setTitle("Ημερολόγιο — " + doctor.getName());
        popup.setMinWidth(520);
        popup.setMinHeight(520);

        DatePicker calPicker = new DatePicker(LocalDate.now());

        Label countLabel = new Label();
        countLabel.setStyle(
                "-fx-background-color: #eff6ff; -fx-text-fill: #1d4ed8;" +
                        "-fx-font-size: 12px; -fx-font-weight: bold;" +
                        "-fx-padding: 4 12 4 12; -fx-background-radius: 20;");

        VBox apptRows = new VBox(6);
        apptRows.setPadding(new Insets(0, 16, 16, 16));

        ScrollPane scroll = new ScrollPane(apptRows);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent;" +
                "-fx-background: transparent;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("HH:mm");

        Runnable refresh = () -> {
            LocalDate date = calPicker.getValue();
            List<Appointment> appts =
                    service.getAppointmentsForDoctorAndDate(doctor.getId(), date);

            countLabel.setText(appts.size() + " ραντεβού");
            apptRows.getChildren().clear();

            if (appts.isEmpty()) {
                Label empty = new Label("Δεν υπάρχουν ραντεβού αυτή την ημέρα.");
                empty.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 13px;");
                apptRows.getChildren().add(empty);
                return;
            }

            for (Appointment a : appts) {
                String patientName = service
                        .getPatientById(a.getPatientId())
                        .map(Patient::getFullName).orElse("—");

                Label statusBadge = new Label();
                statusBadge.getStyleClass().add("badge");
                switch (a.getStatus()) {
                    case CONFIRMED -> {
                        statusBadge.setText("Επιβεβαιωμένο");
                        statusBadge.getStyleClass().add("badge-confirmed");
                    }
                    case COMPLETED -> {
                        statusBadge.setText("Ολοκληρώθηκε");
                        statusBadge.getStyleClass().add("badge-completed");
                    }
                    case CANCELLED -> {
                        statusBadge.setText("Ακυρωμένο");
                        statusBadge.getStyleClass().add("badge-cancelled");
                    }
                    case PENDING -> {
                        statusBadge.setText("Εκκρεμεί");
                        statusBadge.getStyleClass().add("badge-pending");
                    }
                }

                Label timeLabel = new Label(a.getTime().format(timeFmt));
                timeLabel.setStyle(
                        "-fx-font-weight: bold; -fx-font-size: 13px;" +
                                "-fx-text-fill: #1d4ed8; -fx-min-width: 48px;");

                Label nameLabel = new Label(patientName);
                nameLabel.setStyle(
                        "-fx-font-size: 13px; -fx-text-fill: #0f172a;");
                HBox.setHgrow(nameLabel, Priority.ALWAYS);

                Button cancelBtn = new Button("Ακύρωση");
                cancelBtn.getStyleClass().add("btn-danger");
                cancelBtn.setStyle(
                        "-fx-font-size: 11px; -fx-padding: 3 10 3 10;");
                cancelBtn.setDisable(
                        a.getStatus() == Appointment.Status.CANCELLED ||
                                a.getStatus() == Appointment.Status.COMPLETED);

                cancelBtn.setOnAction(ev -> {
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("Ακύρωση");
                    confirm.setHeaderText(
                            "Ακύρωση ραντεβού " +
                                    a.getTime().format(timeFmt) +
                                    " — " + patientName + ";");
                    confirm.setContentText("Είστε σίγουρος/η;");
                    confirm.showAndWait().ifPresent(r -> {
                        if (r == ButtonType.OK) {
                            try {
                                service.cancelAppointment(a.getId());
                                calPicker.fireEvent(
                                        new javafx.event.ActionEvent());
                            } catch (Exception ex) {
                                new Alert(Alert.AlertType.ERROR,
                                        ex.getMessage()).showAndWait();
                            }
                        }
                    });
                });

                HBox row = new HBox(10,
                        timeLabel, nameLabel, statusBadge, cancelBtn);
                row.setAlignment(Pos.CENTER_LEFT);
                row.setStyle(
                        "-fx-background-color: white;" +
                                "-fx-padding: 8 12 8 12;" +
                                "-fx-background-radius: 6;" +
                                "-fx-border-color: #e2e8f0;" +
                                "-fx-border-width: 0.5;" +
                                "-fx-border-radius: 6;");

                apptRows.getChildren().add(row);
            }
        };

        calPicker.valueProperty().addListener((obs, old, nv) -> refresh.run());
        refresh.run();

        HBox topRow = new HBox(12, calPicker, countLabel);
        topRow.setAlignment(Pos.CENTER_LEFT);
        topRow.setPadding(new Insets(16, 16, 8, 16));

        Label header = new Label("ΡΑΝΤΕΒΟΥ ΗΜΕΡΑΣ");
        header.setStyle(
                "-fx-font-size: 10px; -fx-font-weight: bold;" +
                        "-fx-text-fill: #64748b; -fx-padding: 0 16 4 16;");

        Button closeBtn = new Button("Κλείσιμο");
        closeBtn.getStyleClass().add("btn-ghost");
        closeBtn.setOnAction(e -> popup.close());
        HBox footer = new HBox(closeBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setPadding(new Insets(8, 16, 16, 16));

        VBox root = new VBox(4, topRow, header, scroll, footer);
        root.setStyle("-fx-background-color: #f8fafc;");

        Scene scene = new Scene(root, 520, 520);
        scene.getStylesheets().add(
                MainApp.class.getResource(
                        "/com/mkclinic/css/clinic.css").toExternalForm());
        popup.setScene(scene);
        popup.show();
    }
}