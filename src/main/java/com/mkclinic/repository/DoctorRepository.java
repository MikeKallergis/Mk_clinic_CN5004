package com.mkclinic.repository;

import com.mkclinic.model.Doctor;
import com.opencsv.CSVReader;
import com.opencsv.CSVWriter;
import com.opencsv.exceptions.CsvException;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DoctorRepository {

    private final String filePath;
    private final List<Doctor> doctors = new ArrayList<>();

    public DoctorRepository(String baseDir) {
        this.filePath = baseDir + File.separator + "data"
                + File.separator + "doctors.csv";
        System.out.println("DoctorRepository path: " + this.filePath);
    }

    public void load() throws IOException, CsvException {
        doctors.clear();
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
                if (r.length < 3) continue;
                doctors.add(new Doctor(
                        Integer.parseInt(r[0].trim()),
                        r[1].trim(),
                        r[2].trim()
                ));
            }
        }
        System.out.println("Loaded " + doctors.size() + " doctors.");
    }

    public void save() throws IOException {
        try (CSVWriter writer = new CSVWriter(
                new OutputStreamWriter(
                        new FileOutputStream(filePath), StandardCharsets.UTF_8))) {
            writer.writeNext(new String[]{"id", "name", "specialty"});
            for (Doctor d : doctors) {
                writer.writeNext(new String[]{
                        String.valueOf(d.getId()),
                        d.getName(),
                        d.getSpecialty()
                });
            }
        }
    }

    public List<Doctor>     findAll()          { return new ArrayList<>(doctors); }
    public Optional<Doctor> findById(int id)   {
        return doctors.stream().filter(d -> d.getId() == id).findFirst();
    }
    public void add(Doctor d)                  { doctors.add(d); }
    public int  nextId()                       {
        return doctors.stream().mapToInt(Doctor::getId).max().orElse(0) + 1;
    }
}