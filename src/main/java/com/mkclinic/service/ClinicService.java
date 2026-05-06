package com.mkclinic.service;

import com.mkclinic.model.Appointment;
import com.mkclinic.model.Appointment.Status;
import com.mkclinic.model.Doctor;
import com.mkclinic.model.Patient;
import com.mkclinic.repository.AppointmentRepository;
import com.mkclinic.repository.DoctorRepository;
import com.mkclinic.repository.PatientRepository;
import com.opencsv.exceptions.CsvException;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class ClinicService {

    private static final Locale GR = new Locale("el", "GR");

    private final DoctorRepository      doctorRepo;
    private final PatientRepository     patientRepo;
    private final AppointmentRepository appointmentRepo;

    public ClinicService(DoctorRepository d, PatientRepository p,
                         AppointmentRepository a) {
        this.doctorRepo      = d;
        this.patientRepo     = p;
        this.appointmentRepo = a;
    }

    public void loadAll() throws IOException, CsvException {
        doctorRepo.load();
        patientRepo.load();
        appointmentRepo.load();
    }

    public void saveAll() throws IOException {
        doctorRepo.save();
        patientRepo.save();
        appointmentRepo.save();
    }

    // ── Doctors ───────────────────────────────────────────────────────────────

    public List<Doctor>     getAllDoctors()       { return doctorRepo.findAll(); }
    public Optional<Doctor> getDoctorById(int id) { return doctorRepo.findById(id); }

    public void addDoctor(String firstName, String lastName,
                          String specialty) throws IOException {
        int id = doctorRepo.nextId();
        doctorRepo.add(new Doctor(
                id,
                firstName.trim().toUpperCase(GR),
                lastName.trim().toUpperCase(GR),
                specialty.trim().toUpperCase(GR)));
        doctorRepo.save();
    }

    // Κράτα και τον παλιό για συμβατότητα
    public void addDoctor(String name, String specialty) throws IOException {
        int id = doctorRepo.nextId();
        doctorRepo.add(new Doctor(id,
                name.trim().toUpperCase(GR),
                specialty.trim().toUpperCase(GR)));
        doctorRepo.save();
    }

    // ── Patients ──────────────────────────────────────────────────────────────

    public List<Patient>     getAllPatients()       { return patientRepo.findAll(); }
    public Optional<Patient> getPatientById(int id) { return patientRepo.findById(id); }

    public void addPatient(String firstName, String lastName,
                           String amka, String phone) throws IOException {
        int id = patientRepo.nextId();
        patientRepo.add(new Patient(
                id,
                firstName.trim().toUpperCase(GR),
                lastName.trim().toUpperCase(GR),
                amka.trim(),
                phone.trim()));
        patientRepo.save();
    }

    public void updatePatient(Patient updated) throws IOException {
        patientRepo.findById(updated.getId()).ifPresent(p -> {
            p.setFirstName(updated.getFirstName());
            p.setLastName(updated.getLastName());
            p.setAmka(updated.getAmka());
            p.setPhone(updated.getPhone());
        });
        patientRepo.save();
    }

    public void deletePatient(int patientId) throws IOException {
        patientRepo.remove(patientId);
        appointmentRepo.removeByPatient(patientId);
        patientRepo.save();
        appointmentRepo.save();
    }

    // ── Appointments ──────────────────────────────────────────────────────────

    public List<Appointment> getAllAppointments() {
        return appointmentRepo.findAll();
    }

    public List<Appointment> getAppointmentsForPatient(int patientId) {
        return appointmentRepo.findByPatient(patientId);
    }

    public List<Appointment> getAppointmentsForDoctor(int doctorId) {
        return appointmentRepo.findByDoctor(doctorId);
    }

    public List<Appointment> getAppointmentsForDate(LocalDate date) {
        return appointmentRepo.findByDate(date);
    }

    public List<Appointment> getAppointmentsForDoctorAndDate(
            int doctorId, LocalDate date) {
        return appointmentRepo.findByDoctor(doctorId).stream()
                .filter(a -> a.getDate().equals(date))
                .filter(a -> a.getStatus() != Status.CANCELLED)
                .sorted((a, b) -> a.getTime().compareTo(b.getTime()))
                .toList();
    }

    // ── Booked times ──────────────────────────────────────────────────────────

    public Set<LocalTime> getBookedTimesForDoctor(int doctorId, LocalDate date) {
        return appointmentRepo.findByDoctor(doctorId).stream()
                .filter(a -> a.getDate().equals(date))
                .filter(a -> a.getStatus() != Status.CANCELLED)
                .map(Appointment::getTime)
                .collect(Collectors.toSet());
    }

    public Set<LocalTime> getBookedTimesForPatient(int patientId, LocalDate date) {
        return appointmentRepo.findByPatient(patientId).stream()
                .filter(a -> a.getDate().equals(date))
                .filter(a -> a.getStatus() != Status.CANCELLED)
                .map(Appointment::getTime)
                .collect(Collectors.toSet());
    }

    // ── Conflict ──────────────────────────────────────────────────────────────

    public boolean hasConflict(int doctorId, LocalDate date, LocalTime time) {
        return appointmentRepo.findByDoctor(doctorId).stream()
                .filter(a -> a.getStatus() == Status.CONFIRMED)
                .filter(a -> a.getDate().equals(date))
                .anyMatch(a -> Math.abs(
                        a.getTime().toSecondOfDay() - time.toSecondOfDay()) < 30 * 60);
    }

    // ── Book ──────────────────────────────────────────────────────────────────

    public Appointment bookAppointment(int patientId, int doctorId,
                                       LocalDate date, LocalTime time)
            throws IOException {
        if (hasConflict(doctorId, date, time)) {
            Doctor doctor = doctorRepo.findById(doctorId)
                    .orElseThrow(() ->
                            new IllegalArgumentException("Doctor not found"));
            throw new IllegalStateException(
                    "Ο/Η " + doctor.getName() +
                            " έχει ήδη ραντεβού κοντά στις " + time +
                            " την " + date + ".");
        }
        int id = appointmentRepo.nextId();
        Appointment appt = new Appointment(
                id, date, time, patientId, doctorId, Status.CONFIRMED, "");
        appointmentRepo.add(appt);
        appointmentRepo.save();
        return appt;
    }

    // ── Cancel / Complete ─────────────────────────────────────────────────────

    public void cancelAppointment(int id) throws IOException {
        appointmentRepo.findById(id)
                .ifPresent(a -> a.setStatus(Status.CANCELLED));
        appointmentRepo.save();
    }

    public void completeAppointment(int id) throws IOException {
        appointmentRepo.findById(id)
                .ifPresent(a -> a.setStatus(Status.COMPLETED));
        appointmentRepo.save();
    }

    // ── Notes ─────────────────────────────────────────────────────────────────

    public void updateAppointmentNotes(int appointmentId, String notes)
            throws IOException {
        appointmentRepo.findById(appointmentId)
                .ifPresent(a -> a.setNotes(notes));
        appointmentRepo.save();
    }

    // ── Search ────────────────────────────────────────────────────────────────

    public List<Patient> searchPatients(String query) {
        return patientRepo.findAll().stream()
                .filter(p -> p.matchesQuery(query))
                .toList();
    }

    public List<Doctor> searchDoctors(String query) {
        if (query == null || query.isBlank()) return doctorRepo.findAll();
        return doctorRepo.findAll().stream()
                .filter(d -> d.matchesQuery(query))
                .toList();
    }
}