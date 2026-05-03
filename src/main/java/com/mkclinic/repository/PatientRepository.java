package com.mkclinic.repository;

import com.mkclinic.model.Patient;
import com.opencsv.CSVReader;
import com.opencsv.CSVWriter;
import com.opencsv.exceptions.CsvException;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PatientRepository {

    private final String filePath;
    private final List<Patient> patients = new ArrayList<>();

    public PatientRepository(String baseDir) {
        this.filePath = baseDir + File.separator + "data"
                + File.separator + "patients.csv";
        System.out.println("PatientRepository path: " + this.filePath);
    }

    // ── Load ──────────────────────────────────────────────────────────────────

    public void load() throws IOException, CsvException {
        patients.clear();
        File file = new File(filePath);
        if (!file.exists()) {
            System.err.println("File not found: " + filePath);
            return;
        }
        try (CSVReader reader = new CSVReader(
                new InputStreamReader(
                        new FileInputStream(file), StandardCharsets.UTF_8))) {
            List<String[]> rows = reader.readAll();
            for (int i = 1; i < rows.size(); i++) {
                String[] r = rows.get(i);
                if (r.length < 5) continue;
                patients.add(new Patient(
                        Integer.parseInt(r[0].trim()),
                        r[1].trim(),
                        r[2].trim(),
                        r[3].trim(),
                        r[4].trim()
                ));
            }
        }
        System.out.println("Loaded " + patients.size() + " patients.");
    }

    // ── Save ──────────────────────────────────────────────────────────────────

    public void save() throws IOException {
        try (CSVWriter writer = new CSVWriter(
                new OutputStreamWriter(
                        new FileOutputStream(filePath), StandardCharsets.UTF_8))) {
            writer.writeNext(new String[]{
                    "id", "firstName", "lastName", "amka", "phone"});
            for (Patient p : patients) {
                writer.writeNext(new String[]{
                        String.valueOf(p.getId()),
                        p.getFirstName(),
                        p.getLastName(),
                        p.getAmka(),
                        p.getPhone()
                });
            }
        }
    }

    // ── Queries ───────────────────────────────────────────────────────────────

    public List<Patient> findAll() {
        return new ArrayList<>(patients);
    }

    public Optional<Patient> findById(int id) {
        return patients.stream()
                .filter(p -> p.getId() == id)
                .findFirst();
    }

    public void add(Patient patient) {
        patients.add(patient);
    }

    public void remove(int id) {
        patients.removeIf(p -> p.getId() == id);
    }

    public int nextId() {
        return patients.stream()
                .mapToInt(Patient::getId)
                .max().orElse(0) + 1;
    }
}