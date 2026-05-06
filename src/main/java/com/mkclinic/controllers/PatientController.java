package com.mkclinic.controllers;

import com.mkclinic.MainApp;
import com.mkclinic.helpers.DialogHelper;
import com.mkclinic.helpers.IconHelper;
import com.mkclinic.model.Appointment;
import com.mkclinic.model.Doctor;
import com.mkclinic.model.Patient;
import com.mkclinic.service.ClinicService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

public class PatientController implements Initializable {

    @FXML private TextField          patientSearch;
    @FXML private ListView<Patient>  patientList;

    @FXML private VBox   emptyDetail;
    @FXML private VBox   detailPane;
    @FXML private Circle avatarCircle;
    @FXML private Label  avatarInitials;
    @FXML private Label  detailName;
    @FXML private Label  detailAmka;
    @FXML private Label  detailPhone;
    @FXML private Label  detailAmkaValue;

    @FXML private TableView<Appointment>            historyTable;
    @FXML private TableColumn<Appointment, String>  hColDate;
    @FXML private TableColumn<Appointment, String>  hColTime;
    @FXML private TableColumn<Appointment, String>  hColDoctor;
    @FXML private TableColumn<Appointment, String>  hColStatus;

    private ClinicService service;
    private ObservableList<Patient> allPatients;
    private FilteredList<Patient>   filteredPatients;
    private Patient selectedPatient;

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        service = MainApp.getService();
        setupHistoryTable();
        loadPatients();
        setupSearch();
        setupSelection();

        detailPane.setVisible(false);
        detailPane.setManaged(false);
    }

    // ── Patient list ──────────────────────────────────────────────────────────

    private void loadPatients() {
        allPatients      = FXCollections.observableArrayList(
                service.getAllPatients());
        filteredPatients = new FilteredList<>(allPatients, p -> true);
        patientList.setItems(filteredPatients);
    }

    private void setupSearch() {
        patientSearch.textProperty().addListener((obs, old, query) ->
                filteredPatients.setPredicate(p -> p.matchesQuery(query)));
    }

    private void setupSelection() {
        patientList.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, selected) -> {
                    if (selected != null) {
                        selectedPatient = selected;
                        showDetail(selected);
                    }
                });
    }

    // ── Detail panel ──────────────────────────────────────────────────────────

    private void showDetail(Patient p) {
        avatarInitials.setText(
                p.getFirstName().substring(0, 1) +
                        p.getLastName().substring(0, 1));
        detailName.setText(p.getFullName());
        detailAmka.setText("ΑΜΚΑ: " + p.getAmka());
        detailPhone.setText(p.getPhone());
        detailAmkaValue.setText(p.getAmka());

        List<Appointment> history =
                service.getAppointmentsForPatient(p.getId());
        historyTable.setItems(
                FXCollections.observableArrayList(history));

        emptyDetail.setVisible(false);
        emptyDetail.setManaged(false);
        detailPane.setVisible(true);
        detailPane.setManaged(true);
    }

    // ── History table ─────────────────────────────────────────────────────────

    private void setupHistoryTable() {
        historyTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        hColDate.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getDate().format(DATE_FMT)));

        hColTime.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getTime().toString()));

        hColDoctor.setCellValueFactory(data -> {
            String name = service
                    .getDoctorById(data.getValue().getDoctorId())
                    .map(Doctor::getName).orElse("—");
            return new SimpleStringProperty(name);
        });

        hColStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null ||
                        getTableRow().getItem() == null) {
                    setGraphic(null); return;
                }
                Appointment a = (Appointment) getTableRow().getItem();
                Label badge = new Label();
                badge.getStyleClass().add("badge");
                switch (a.getStatus()) {
                    case CONFIRMED -> {
                        badge.setText("Επιβεβαιωμένο");
                        badge.getStyleClass().add("badge-confirmed");
                    }
                    case COMPLETED -> {
                        badge.setText("Ολοκληρώθηκε");
                        badge.getStyleClass().add("badge-completed");
                    }
                    case CANCELLED -> {
                        badge.setText("Ακυρωμένο");
                        badge.getStyleClass().add("badge-cancelled");
                    }
                    case PENDING -> {
                        badge.setText("Εκκρεμεί");
                        badge.getStyleClass().add("badge-pending");
                    }
                }
                setGraphic(badge);
                setText(null);
            }
        });

        historyTable.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Appointment item, boolean empty) {
                super.updateItem(item, empty);
                setStyle("");
                if (item != null && !empty &&
                        item.getStatus() == Appointment.Status.COMPLETED) {
                    setStyle("-fx-background-color: #f0fdf4;");
                }
            }
        });
    }

    // ── Validation ────────────────────────────────────────────────────────────

    private boolean validatePatientFields(String firstName, String lastName,
                                          String amka, String phone) {
        // Όνομα / Επώνυμο
        if (firstName.isBlank() || lastName.isBlank()) {
            DialogHelper.showWarning("MK Clinic",
                    "Ελλιπή στοιχεία",
                    "Το όνομα και το επώνυμο είναι υποχρεωτικά.");
            return false;
        }

        // ΑΜΚΑ — ακριβώς 11 ψηφία
        if (!amka.matches("\\d{11}")) {
            DialogHelper.showWarning("MK Clinic",
                    "Μη έγκυρο ΑΜΚΑ",
                    "Το ΑΜΚΑ πρέπει να αποτελείται ακριβώς από 11 ψηφία.\n" +
                            "Εισάγατε: \"" + amka + "\" (" + amka.length() + " χαρακτήρες).");
            return false;
        }

        // Τηλέφωνο — ακριβώς 10 ψηφία και αρχίζει με 69
        if (!phone.matches("69\\d{8}")) {
            DialogHelper.showWarning("MK Clinic",
                    "Μη έγκυρο τηλέφωνο",
                    "Το τηλέφωνο πρέπει να είναι 10 ψηφία και να ξεκινά με 69.\n" +
                            "Παράδειγμα: 6912345678\n" +
                            "Εισάγατε: \"" + phone + "\"");
            return false;
        }

        return true;
    }

    // ── Add patient ───────────────────────────────────────────────────────────

    @FXML
    private void addPatient() {
        Dialog<Patient> dialog = new Dialog<>();
        dialog.setTitle("Νέος Ασθενής");
        dialog.setHeaderText("Εισαγωγή στοιχείων νέου ασθενή");

        Stage stage = (Stage) dialog.getDialogPane().getScene().getWindow();
        IconHelper.applyIcon(stage);

        ButtonType saveBtn = new ButtonType(
                "Αποθήκευση", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes()
                .addAll(saveBtn, ButtonType.CANCEL);

        TextField firstName = new TextField();
        firstName.setPromptText("π.χ. ΓΙΩΡΓΟΣ");

        TextField lastName = new TextField();
        lastName.setPromptText("π.χ. ΠΑΠΠΑΣ");

        TextField amka = new TextField();
        amka.setPromptText("11 ψηφία π.χ. 01234567890");

        TextField phone = new TextField();
        phone.setPromptText("10 ψηφία π.χ. 6912345678");

        // Περιορισμός — μόνο αριθμοί στο ΑΜΚΑ
        amka.textProperty().addListener((obs, old, nv) -> {
            if (!nv.matches("\\d*")) amka.setText(nv.replaceAll("[^\\d]", ""));
            if (nv.length() > 11)    amka.setText(nv.substring(0, 11));
        });

        // Περιορισμός — μόνο αριθμοί στο τηλέφωνο
        phone.textProperty().addListener((obs, old, nv) -> {
            if (!nv.matches("\\d*")) phone.setText(nv.replaceAll("[^\\d]", ""));
            if (nv.length() > 10)    phone.setText(nv.substring(0, 10));
        });

        VBox form = new VBox(8,
                new Label("Όνομα:"),      firstName,
                new Label("Επώνυμο:"),    lastName,
                new Label("ΑΜΚΑ:"),       amka,
                new Label("Τηλέφωνο:"),   phone);
        form.setStyle("-fx-padding: 16;");
        dialog.getDialogPane().setContent(form);
        dialog.setOnShown(e -> firstName.requestFocus());

        dialog.setResultConverter(btn -> {
            if (btn == saveBtn) {
                return new Patient(0,
                        firstName.getText().trim().toUpperCase(),
                        lastName.getText().trim().toUpperCase(),
                        amka.getText().trim(),
                        phone.getText().trim());
            }
            return null;
        });

        dialog.showAndWait().ifPresent(p -> {
            if (!validatePatientFields(
                    p.getFirstName(), p.getLastName(),
                    p.getAmka(), p.getPhone())) return;
            try {
                service.addPatient(
                        p.getFirstName(), p.getLastName(),
                        p.getAmka(), p.getPhone());
                loadPatients();
                DialogHelper.showInfo("MK Clinic", null,
                        "Ο ασθενής προστέθηκε επιτυχώς.");
            } catch (Exception e) {
                DialogHelper.showError("MK Clinic",
                        "Σφάλμα", e.getMessage());
            }
        });
    }

    // ── Edit patient ──────────────────────────────────────────────────────────

    @FXML
    private void editPatient() {
        if (selectedPatient == null) return;

        Dialog<Patient> dialog = new Dialog<>();
        dialog.setTitle("Επεξεργασία Ασθενή");
        dialog.setHeaderText("Επεξεργασία στοιχείων: " +
                selectedPatient.getFullName());

        Stage stage = (Stage) dialog.getDialogPane().getScene().getWindow();
        IconHelper.applyIcon(stage);

        ButtonType saveBtn = new ButtonType(
                "Αποθήκευση", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes()
                .addAll(saveBtn, ButtonType.CANCEL);

        TextField firstName = new TextField(selectedPatient.getFirstName());
        firstName.setPromptText("π.χ. ΓΙΩΡΓΟΣ");

        TextField lastName = new TextField(selectedPatient.getLastName());
        lastName.setPromptText("π.χ. ΠΑΠΠΑΣ");

        TextField amka = new TextField(selectedPatient.getAmka());
        amka.setPromptText("11 ψηφία π.χ. 01234567890");

        TextField phone = new TextField(selectedPatient.getPhone());
        phone.setPromptText("10 ψηφία π.χ. 6912345678");

        // Περιορισμός — μόνο αριθμοί στο ΑΜΚΑ
        amka.textProperty().addListener((obs, old, nv) -> {
            if (!nv.matches("\\d*")) amka.setText(nv.replaceAll("[^\\d]", ""));
            if (nv.length() > 11)    amka.setText(nv.substring(0, 11));
        });

        // Περιορισμός — μόνο αριθμοί στο τηλέφωνο
        phone.textProperty().addListener((obs, old, nv) -> {
            if (!nv.matches("\\d*")) phone.setText(nv.replaceAll("[^\\d]", ""));
            if (nv.length() > 10)    phone.setText(nv.substring(0, 10));
        });

        VBox form = new VBox(8,
                new Label("Όνομα:"),      firstName,
                new Label("Επώνυμο:"),    lastName,
                new Label("ΑΜΚΑ:"),       amka,
                new Label("Τηλέφωνο:"),   phone);
        form.setStyle("-fx-padding: 16;");
        dialog.getDialogPane().setContent(form);

        dialog.setResultConverter(btn -> {
            if (btn == saveBtn) {
                return new Patient(
                        selectedPatient.getId(),
                        firstName.getText().trim().toUpperCase(),
                        lastName.getText().trim().toUpperCase(),
                        amka.getText().trim(),
                        phone.getText().trim());
            }
            return null;
        });

        dialog.showAndWait().ifPresent(updated -> {
            if (!validatePatientFields(
                    updated.getFirstName(), updated.getLastName(),
                    updated.getAmka(), updated.getPhone())) return;
            try {
                service.updatePatient(updated);
                loadPatients();
                patientList.getItems().stream()
                        .filter(p -> p.getId() == updated.getId())
                        .findFirst()
                        .ifPresent(p -> {
                            patientList.getSelectionModel().select(p);
                            selectedPatient = p;
                            showDetail(p);
                        });
                DialogHelper.showInfo("MK Clinic", null,
                        "Τα στοιχεία ενημερώθηκαν επιτυχώς.");
            } catch (Exception e) {
                DialogHelper.showError("MK Clinic",
                        "Σφάλμα", e.getMessage());
            }
        });
    }

    // ── Delete patient ────────────────────────────────────────────────────────

    @FXML
    private void deletePatient() {
        if (selectedPatient == null) return;

        DialogHelper.showConfirmation(
                "Διαγραφή Ασθενή",
                "Διαγραφή: " + selectedPatient.getFullName(),
                "Θα διαγραφούν επίσης όλα τα ραντεβού του ασθενή.\n" +
                        "Είστε σίγουρος/η;"
        ).ifPresent(r -> {
            if (r == ButtonType.OK) {
                try {
                    service.deletePatient(selectedPatient.getId());
                    selectedPatient = null;
                    detailPane.setVisible(false);
                    detailPane.setManaged(false);
                    emptyDetail.setVisible(true);
                    emptyDetail.setManaged(true);
                    loadPatients();
                    DialogHelper.showInfo("MK Clinic", null,
                            "Ο ασθενής διαγράφηκε επιτυχώς.");
                } catch (Exception e) {
                    DialogHelper.showError("MK Clinic",
                            "Σφάλμα", e.getMessage());
                }
            }
        });
    }
}