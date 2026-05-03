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

    public Appointment(int id, LocalDate date, LocalTime time,
                       int patientId, int doctorId, Status status) {
        this.id        = id;
        this.date      = date;
        this.time      = time;
        this.patientId = patientId;
        this.doctorId  = doctorId;
        this.status    = status;
    }

    public int       getId()        { return id; }
    public LocalDate getDate()      { return date; }
    public LocalTime getTime()      { return time; }
    public int       getPatientId() { return patientId; }
    public int       getDoctorId()  { return doctorId; }
    public Status    getStatus()    { return status; }

    public void setDate(LocalDate date)    { this.date   = date; }
    public void setTime(LocalTime time)    { this.time   = time; }
    public void setPatientId(int pid)      { this.patientId = pid; }
    public void setDoctorId(int did)       { this.doctorId  = did; }
    public void setStatus(Status status)   { this.status = status; }
}