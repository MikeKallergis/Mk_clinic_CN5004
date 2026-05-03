package com.mkclinic.model;

public class Doctor {

    private final int id;
    private String name;
    private String specialty;

    public Doctor(int id, String name, String specialty) {
        this.id        = id;
        this.name      = name;
        this.specialty = specialty;
    }

    // ── Getters ──────────────────────────────────────────────────────────────

    public int    getId()        { return id; }
    public String getName()      { return name; }
    public String getSpecialty() { return specialty; }

    // ── Setters (id is immutable) ─────────────────────────────────────────────

    public void setName(String name)           { this.name      = name; }
    public void setSpecialty(String specialty) { this.specialty = specialty; }

    // ── Utility ───────────────────────────────────────────────────────────────

    /** Used by ComboBox to display the doctor's name automatically. */
    @Override
    public String toString() { return name; }
}