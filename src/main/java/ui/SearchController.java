package com.mkclinic.ui;

import com.mkclinic.MainApp;
import com.mkclinic.model.Appointment;
import com.mkclinic.model.Doctor;
import com.mkclinic.model.Patient;
import com.mkclinic.service.ClinicService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

public class SearchController implements Initializable {

    @FXML private TextField        searchField;
    @FXML private ToggleButton     togglePatients;
    @FXML private ToggleButton     toggleDoctors;
    @FXML private Label            countLabel;
    @FXML private Label            dropdownLabel;
    @FXML private ComboBox<String> browseCombo;
    @FXML private ListView<String> resultList;

    private ClinicService service;

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // Doctor colors — same as AppointmentController
    private static final String[] DOCTOR_COLORS = {
            "#dbeafe", "#d1fae5", "#fef3c7", "#fce7f3",
            "#ede9fe", "#cffafe", "#ffedd5", "#ccfbf1", "#e0e7ff"
    };
    private static final String[] DOCTOR_TEXT_COLORS = {
            "#1e40af", "#065f46", "#92400e", "#9d174d",
            "#4c1d95", "#164e63", "#9a3412", "#134e4a", "#3730a3"
    };

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        service = MainApp.getService();

        ToggleGroup group = new ToggleGroup();
        togglePatients.setToggleGroup(group);
        toggleDoctors.setToggleGroup(group);
        togglePatients.setSelected(true);

        group.selectedToggleProperty().addListener((obs, old, nv) -> {
            if (nv == null) old.setSelected(true);
        });

        loadPatientDropdown();

        togglePatients.selectedProperty().addListener((obs, old, nv) -> {
            if (nv) {
                loadPatientDropdown();
                clearResults();
                performSearch(searchField.getText());
            }
        });

        toggleDoctors.selectedProperty().addListener((obs, old, nv) -> {
            if (nv) {
                loadDoctorDropdown();
                clearResults();
                performSearch(searchField.getText());
            }
        });

        searchField.textProperty().addListener((obs, old, query) -> {
            browseCombo.setValue(null);
            performSearch(query);
        });

        browseCombo.valueProperty().addListener((obs, old, selected) -> {
            if (selected != null && !selected.isEmpty()) {
                searchField.clear();
                showDetailForSelected(selected);
            }
        });

        // Custom cell factory για card-style rows
        resultList.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    setStyle("-fx-background-color: transparent;");
                    return;
                }
                // Separator lines
                if (item.startsWith("══") || item.startsWith("──")) {
                    Separator sep = new Separator();
                    sep.setStyle("-fx-opacity: 0.3;");
                    setGraphic(sep);
                    setText(null);
                    setStyle("-fx-background-color: transparent; -fx-padding: 2 0 2 0;");
                    return;
                }
                // Section headers
                if (item.startsWith("ΑΣΘΕΝΗΣ:") || item.startsWith("ΙΑΤΡΟΣ:") ||
                        item.startsWith("ΙΣΤΟΡΙΚΟ") || item.startsWith("ΕΠΟΜΕΝΑ") ||
                        item.startsWith("Συνολικά") || item.startsWith("Επιβεβαι")) {
                    Label lbl = new Label(item);
                    lbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
                    lbl.setStyle("-fx-text-fill: #0f172a;");
                    setGraphic(lbl);
                    setText(null);
                    setStyle("-fx-background-color: transparent; -fx-padding: 4 8 2 8;");
                    return;
                }
                // Appointment rows (start with spaces)
                if (item.startsWith("  ")) {
                    Label lbl = new Label(item.trim());
                    lbl.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
                    HBox box = new HBox(lbl);
                    box.setPadding(new Insets(4, 8, 4, 16));
                    box.setStyle(
                            "-fx-background-color: #f8fafc;" +
                                    "-fx-background-radius: 6;" +
                                    "-fx-border-color: #e2e8f0;" +
                                    "-fx-border-width: 0.5;" +
                                    "-fx-border-radius: 6;");
                    setGraphic(box);
                    setText(null);
                    setStyle("-fx-background-color: transparent; -fx-padding: 2 8 2 8;");
                    return;
                }
                // Default
                Label lbl = new Label(item);
                lbl.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
                setGraphic(lbl);
                setText(null);
                setStyle("-fx-background-color: transparent; -fx-padding: 2 8 2 8;");
            }
        });
    }

    // ── Dropdown loaders ──────────────────────────────────────────────────────

    private void loadPatientDropdown() {
        dropdownLabel.setText("Ή επιλέξτε ασθενή από τη λίστα:");
        ObservableList<String> items = FXCollections.observableArrayList();
        service.getAllPatients().forEach(p -> items.add(p.getFullName()));
        browseCombo.setItems(items);
        browseCombo.setPromptText("Επιλέξτε ασθενή...");
    }

    private void loadDoctorDropdown() {
        dropdownLabel.setText("Ή επιλέξτε ιατρό από τη λίστα:");
        ObservableList<String> items = FXCollections.observableArrayList();
        service.getAllDoctors().forEach(d ->
                items.add(d.getName() + " — " + d.getSpecialty()));
        browseCombo.setItems(items);
        browseCombo.setPromptText("Επιλέξτε ιατρό...");
    }

    // ── Detail view ───────────────────────────────────────────────────────────

    private void showDetailForSelected(String selected) {
        List<String> results = new java.util.ArrayList<>();

        if (togglePatients.isSelected()) {
            service.getAllPatients().stream()
                    .filter(p -> p.getFullName().equals(selected))
                    .findFirst()
                    .ifPresent(p -> {
                        results.add("══════════════════════════════");
                        results.add("ΑΣΘΕΝΗΣ: " + p.getFullName());
                        results.add("ΑΜΚΑ:    " + p.getAmka());
                        results.add("ΤΗΛ:     " + p.getPhone());
                        results.add("──────────────────────────────");

                        List<Appointment> history =
                                service.getAppointmentsForPatient(p.getId());

                        if (history.isEmpty()) {
                            results.add("ΙΣΤΟΡΙΚΟ ΡΑΝΤΕΒΟΥ:");
                            results.add("  Δεν υπάρχουν ραντεβού.");
                        } else {
                            results.add("ΙΣΤΟΡΙΚΟ ΡΑΝΤΕΒΟΥ (" + history.size() + "):");
                            history.forEach(a -> {
                                String doctorName = service
                                        .getDoctorById(a.getDoctorId())
                                        .map(Doctor::getName).orElse("—");
                                String statusTxt = switch (a.getStatus()) {
                                    case CONFIRMED -> "✓ Επιβεβαιωμένο";
                                    case COMPLETED -> "★ Ολοκληρώθηκε";
                                    case CANCELLED -> "✗ Ακυρωμένο";
                                    case PENDING   -> "● Εκκρεμεί";
                                };
                                results.add(
                                        "  " + a.getDate().format(DATE_FMT) +
                                                "  " + a.getTime() +
                                                "  " + doctorName +
                                                "  [" + statusTxt + "]");
                            });
                        }
                        results.add("══════════════════════════════");
                        countLabel.setText("1 ασθενής");
                    });

        } else {
            String name = selected.contains(" — ")
                    ? selected.split(" — ")[0] : selected;

            service.getAllDoctors().stream()
                    .filter(d -> d.getName().equals(name))
                    .findFirst()
                    .ifPresent(d -> {
                        results.add("══════════════════════════════");
                        results.add("ΙΑΤΡΟΣ:      " + d.getName());
                        results.add("ΕΙΔΙΚΟΤΗΤΑ:  " + d.getSpecialty());
                        results.add("──────────────────────────────");

                        List<Appointment> appts =
                                service.getAppointmentsForDoctor(d.getId());
                        long confirmed = appts.stream()
                                .filter(a -> a.getStatus() ==
                                        Appointment.Status.CONFIRMED).count();

                        results.add("Συνολικά ραντεβού: " + appts.size());
                        results.add("Επιβεβαιωμένα:     " + confirmed);
                        results.add("──────────────────────────────");

                        List<Appointment> upcoming = appts.stream()
                                .filter(a -> a.getStatus() ==
                                        Appointment.Status.CONFIRMED)
                                .toList();

                        if (upcoming.isEmpty()) {
                            results.add("ΕΠΟΜΕΝΑ ΡΑΝΤΕΒΟΥ:");
                            results.add("  Δεν υπάρχουν επερχόμενα ραντεβού.");
                        } else {
                            results.add("ΕΠΟΜΕΝΑ ΡΑΝΤΕΒΟΥ (" +
                                    upcoming.size() + "):");
                            upcoming.forEach(a -> {
                                String patientName = service
                                        .getPatientById(a.getPatientId())
                                        .map(Patient::getFullName).orElse("—");
                                results.add(
                                        "  " + a.getDate().format(DATE_FMT) +
                                                "  " + a.getTime() +
                                                "  " + patientName);
                            });
                        }
                        results.add("══════════════════════════════");
                        countLabel.setText("1 ιατρός");
                    });
        }

        resultList.setItems(FXCollections.observableArrayList(results));
    }

    // ── Text search ───────────────────────────────────────────────────────────

    private void performSearch(String query) {
        if (query == null || query.isBlank()) {
            clearResults();
            return;
        }

        List<String> results = new java.util.ArrayList<>();

        if (togglePatients.isSelected()) {
            List<Patient> patients = service.searchPatients(query.trim());
            countLabel.setText("Ασθενείς: " + patients.size());
            if (patients.isEmpty()) {
                results.add("Δεν βρέθηκαν ασθενείς για: \"" + query + "\"");
            } else {
                patients.forEach(p -> {
                    results.add("ΑΣΘΕΝΗΣ: " + p.getFullName());
                    results.add("ΑΜΚΑ:    " + p.getAmka() +
                            "   ΤΗΛ: " + p.getPhone());
                    results.add("──────────────────────────────");
                });
            }
        } else {
            List<Doctor> doctors = service.searchDoctors(query.trim());
            countLabel.setText("Ιατροί: " + doctors.size());
            if (doctors.isEmpty()) {
                results.add("Δεν βρέθηκαν ιατροί για: \"" + query + "\"");
            } else {
                doctors.forEach(d -> {
                    int appCount = service
                            .getAppointmentsForDoctor(d.getId()).size();
                    results.add("ΙΑΤΡΟΣ:      " + d.getName());
                    results.add("ΕΙΔΙΚΟΤΗΤΑ:  " + d.getSpecialty() +
                            "   Ραντεβού: " + appCount);
                    results.add("──────────────────────────────");
                });
            }
        }

        resultList.setItems(FXCollections.observableArrayList(results));
    }

    private void clearResults() {
        resultList.setItems(FXCollections.emptyObservableList());
        countLabel.setText("");
    }
}