package com.mkclinic.ui;

import com.mkclinic.MainApp;
import com.mkclinic.model.Doctor;
import com.mkclinic.model.Patient;
import com.mkclinic.service.ClinicService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

public class SearchController implements Initializable {

    @FXML private TextField        searchField;
    @FXML private ToggleButton     togglePatients;
    @FXML private ToggleButton     toggleDoctors;
    @FXML private Label            countLabel;
    @FXML private ListView<String> resultList;

    private ClinicService service;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        service = MainApp.getService();

        // Create ToggleGroup in Java — not in FXML
        ToggleGroup group = new ToggleGroup();
        togglePatients.setToggleGroup(group);
        toggleDoctors.setToggleGroup(group);
        togglePatients.setSelected(true);

        // Ensure one is always selected
        group.selectedToggleProperty().addListener((obs, old, nv) -> {
            if (nv == null) old.setSelected(true);
        });

        // Search on keystroke
        searchField.textProperty().addListener(
                (obs, old, query) -> performSearch(query));

        // Search when toggle changes
        togglePatients.selectedProperty().addListener(
                (obs, old, nv) -> performSearch(searchField.getText()));
        toggleDoctors.selectedProperty().addListener(
                (obs, old, nv) -> performSearch(searchField.getText()));
    }

    private void performSearch(String query) {
        if (query == null || query.isBlank()) {
            resultList.setItems(FXCollections.emptyObservableList());
            countLabel.setText("");
            return;
        }

        List<String> results = new ArrayList<>();

        if (togglePatients.isSelected()) {
            List<Patient> patients = service.searchPatients(query.trim());
            countLabel.setText("Ασθενείς: " + patients.size());
            if (patients.isEmpty()) {
                results.add("Δεν βρέθηκαν ασθενείς για: \"" + query + "\"");
            } else {
                for (Patient p : patients) {
                    results.add(
                            p.getFullName() +
                                    "   |   ΑΜΚΑ: " + p.getAmka() +
                                    "   |   Τηλ: "  + p.getPhone());
                }
            }
        } else {
            List<Doctor> doctors = service.searchDoctors(query.trim());
            countLabel.setText("Ιατροί: " + doctors.size());
            if (doctors.isEmpty()) {
                results.add("Δεν βρέθηκαν ιατροί για: \"" + query + "\"");
            } else {
                for (Doctor d : doctors) {
                    results.add(
                            d.getName() +
                                    "   |   " + d.getSpecialty() +
                                    "   |   Ραντεβού: " +
                                    service.getAppointmentsForDoctor(
                                            d.getId()).size());
                }
            }
        }

        resultList.setItems(
                FXCollections.observableArrayList(results));
    }
}