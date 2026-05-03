package com.mkclinic.model;

import java.util.Locale;

public class Doctor {

    private static final Locale GR = new Locale("el", "GR");

    private final int id;
    private String name;
    private String specialty;

    public Doctor(int id, String name, String specialty) {
        this.id        = id;
        this.name      = name;
        this.specialty = specialty;
    }

    public int    getId()        { return id; }
    public String getName()      { return name; }
    public String getSpecialty() { return specialty; }

    public void setName(String name)           { this.name      = name; }
    public void setSpecialty(String specialty) { this.specialty = specialty; }

    @Override
    public String toString() { return name; }

    public boolean matchesQuery(String query) {
        if (query == null || query.isBlank()) return true;
        String q = query.toLowerCase(GR);
        return name.toLowerCase(GR).contains(q)
                || specialty.toLowerCase(GR).contains(q);
    }
}