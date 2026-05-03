package com.mkclinic.ui;

import com.mkclinic.MainApp;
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
                    if (selected != null) showDetail(selected);
                });
    }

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

    private void setupHistoryTable() {
        // Column resize policy — set in Java not FXML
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
                    setGraphic(null);
                    return;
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

    @FXML
    private void addPatient() {
        Dialog<Patient> dialog = new Dialog<>();
        dialog.setTitle("Νέος Ασθενής");
        dialog.setHeaderText("Εισαγωγή στοιχείων νέου ασθενή");

        ButtonType saveBtn = new ButtonType(
                "Αποθήκευση", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes()
                .addAll(saveBtn, ButtonType.CANCEL);

        TextField firstName = new TextField();
        firstName.setPromptText("Όνομα");
        TextField lastName  = new TextField();
        lastName.setPromptText("Επώνυμο");
        TextField amka  = new TextField();
        amka.setPromptText("ΑΜΚΑ");
        TextField phone = new TextField();
        phone.setPromptText("Τηλέφωνο");

        VBox form = new VBox(8, firstName, lastName, amka, phone);
        form.setStyle("-fx-padding: 16;");
        dialog.getDialogPane().setContent(form);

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
            try {
                service.addPatient(
                        p.getFirstName(), p.getLastName(),
                        p.getAmka(), p.getPhone());
                loadPatients();
            } catch (Exception e) {
                new Alert(Alert.AlertType.ERROR,
                        "Σφάλμα: " + e.getMessage()).showAndWait();
            }
        });
    }
}