package com.mkclinic.model;

import java.time.LocalDate;
import java.time.LocalTime;

public class Appointment {

    public enum Status { CONFIRMED, PENDING, CANCELLED, COMPLETED }

    private final int id;
    private LocalDate date;
    private LocalTime time;
    private int patientId;
    private int doctorId;
    private Status status;
    private String notes;

    public Appointment(int id, LocalDate date, LocalTime time,
                       int patientId, int doctorId, Status status,
                       String notes) {
        this.id        = id;
        this.date      = date;
        this.time      = time;
        this.patientId = patientId;
        this.doctorId  = doctorId;
        this.status    = status;
        this.notes     = notes == null ? "" : notes;
    }

    public Appointment(int id, LocalDate date, LocalTime time,
                       int patientId, int doctorId, Status status) {
        this(id, date, time, patientId, doctorId, status, "");
    }

    public int       getId()        { return id; }
    public LocalDate getDate()      { return date; }
    public LocalTime getTime()      { return time; }
    public int       getPatientId() { return patientId; }
    public int       getDoctorId()  { return doctorId; }
    public Status    getStatus()    { return status; }
    public String    getNotes()     { return notes; }

    public void setDate(LocalDate d)   { this.date   = d; }
    public void setTime(LocalTime t)   { this.time   = t; }
    public void setPatientId(int pid)  { this.patientId = pid; }
    public void setDoctorId(int did)   { this.doctorId  = did; }
    public void setStatus(Status s)    { this.status = s; }
    public void setNotes(String n)     { this.notes  = n == null ? "" : n; }
}