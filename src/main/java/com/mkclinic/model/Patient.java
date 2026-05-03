package com.mkclinic.model;

import java.util.Locale;

public class Patient {

    private static final Locale GR = new Locale("el", "GR");

    private final int id;
    private String firstName;
    private String lastName;
    private String amka;
    private String phone;

    public Patient(int id, String firstName, String lastName,
                   String amka, String phone) {
        this.id        = id;
        this.firstName = firstName;
        this.lastName  = lastName;
        this.amka      = amka;
        this.phone     = phone;
    }

    public int    getId()        { return id; }
    public String getFirstName() { return firstName; }
    public String getLastName()  { return lastName; }
    public String getAmka()      { return amka; }
    public String getPhone()     { return phone; }
    public String getFullName()  { return firstName + " " + lastName; }

    public void setFirstName(String v) { this.firstName = v; }
    public void setLastName(String v)  { this.lastName  = v; }
    public void setAmka(String v)      { this.amka      = v; }
    public void setPhone(String v)     { this.phone     = v; }

    @Override
    public String toString() { return getFullName(); }

    public boolean matchesQuery(String query) {
        if (query == null || query.isBlank()) return true;
        String q = query.toLowerCase(GR);
        return getFullName().toLowerCase(GR).contains(q)
                || amka.contains(q)
                || phone.contains(q);
    }
}