package com.mkclinic.repository;

import com.mkclinic.model.Appointment;
import com.mkclinic.model.Appointment.Status;
import com.opencsv.CSVReader;
import com.opencsv.CSVWriter;
import com.opencsv.exceptions.CsvException;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AppointmentRepository {

    private final String filePath;
    private final List<Appointment> appointments = new ArrayList<>();

    public AppointmentRepository(String baseDir) {
        this.filePath = baseDir + File.separator + "data"
                + File.separator + "appointments.csv";
        System.out.println("AppointmentRepository path: " + this.filePath);
    }

    public void load() throws IOException, CsvException {
        appointments.clear();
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
                if (r.length < 6) continue;
                try {
                    String notes = r.length > 6 ? r[6].trim() : "";
                    appointments.add(new Appointment(
                            Integer.parseInt(r[0].trim()),
                            LocalDate.parse(r[1].trim()),
                            LocalTime.parse(r[2].trim()),
                            Integer.parseInt(r[3].trim()),
                            Integer.parseInt(r[4].trim()),
                            Status.valueOf(r[5].trim()),
                            notes
                    ));
                } catch (Exception e) {
                    System.err.println(
                            "Skipping bad row " + i + ": " + e.getMessage());
                }
            }
        }
        System.out.println("Loaded " + appointments.size() + " appointments.");
    }

    public void save() throws IOException {
        try (CSVWriter writer = new CSVWriter(
                new OutputStreamWriter(
                        new FileOutputStream(filePath), StandardCharsets.UTF_8))) {
            writer.writeNext(new String[]{
                    "id","date","time","patientId","doctorId","status","notes"});
            for (Appointment a : appointments) {
                writer.writeNext(new String[]{
                        String.valueOf(a.getId()),
                        a.getDate().toString(),
                        a.getTime().toString(),
                        String.valueOf(a.getPatientId()),
                        String.valueOf(a.getDoctorId()),
                        a.getStatus().name(),
                        a.getNotes()
                });
            }
        }
    }

    public List<Appointment>     findAll()        { return new ArrayList<>(appointments); }
    public Optional<Appointment> findById(int id) {
        return appointments.stream()
                .filter(a -> a.getId() == id).findFirst();
    }
    public List<Appointment> findByPatient(int pid) {
        return appointments.stream()
                .filter(a -> a.getPatientId() == pid)
                .sorted((a, b) -> b.getDate().compareTo(a.getDate()))
                .toList();
    }
    public List<Appointment> findByDoctor(int did) {
        return appointments.stream()
                .filter(a -> a.getDoctorId() == did)
                .sorted((a, b) -> a.getDate().compareTo(b.getDate()))
                .toList();
    }
    public List<Appointment> findByDate(LocalDate date) {
        return appointments.stream()
                .filter(a -> a.getDate().equals(date)).toList();
    }
    public void add(Appointment a)       { appointments.add(a); }
    public void remove(int id)           { appointments.removeIf(a -> a.getId() == id); }
    public void removeByPatient(int pid) { appointments.removeIf(a -> a.getPatientId() == pid); }
    public int nextId() {
        return appointments.stream()
                .mapToInt(Appointment::getId).max().orElse(0) + 1;
    }
}