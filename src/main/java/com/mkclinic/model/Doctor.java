package com.mkclinic.model;

import java.util.Locale;

public class Doctor {

    private static final Locale GR = new Locale("el", "GR");

    private final int id;
    private String firstName;
    private String lastName;
    private String specialty;

    public Doctor(int id, String firstName, String lastName, String specialty) {
        this.id        = id;
        this.firstName = firstName;
        this.lastName  = lastName;
        this.specialty = specialty;
    }

    // Constructor για συμβατότητα με παλιό κώδικα (name = firstName + lastName)
    public Doctor(int id, String fullName, String specialty) {
        this.id        = id;
        this.specialty = specialty;
        // Αν έχει κενό, χώρισε σε firstName/lastName
        if (fullName.contains(" ")) {
            String[] parts = fullName.trim().split("\\s+", 2);
            this.firstName = parts[0];
            this.lastName  = parts[1];
        } else {
            this.firstName = fullName;
            this.lastName  = "";
        }
    }

    public int    getId()        { return id; }
    public String getFirstName() { return firstName; }
    public String getLastName()  { return lastName; }
    public String getSpecialty() { return specialty; }
    public String getFullName()  { return firstName + " " + lastName; }

    // Για συμβατότητα με υπάρχοντα κώδικα που καλεί getName()
    public String getName()      { return getFullName().trim(); }

    public void setFirstName(String v) { this.firstName = v; }
    public void setLastName(String v)  { this.lastName  = v; }
    public void setSpecialty(String v) { this.specialty = v; }

    @Override
    public String toString() { return getName(); }

    public boolean matchesQuery(String query) {
        if (query == null || query.isBlank()) return true;
        String q = query.toLowerCase(GR);
        return firstName.toLowerCase(GR).contains(q)
                || lastName.toLowerCase(GR).contains(q)
                || specialty.toLowerCase(GR).contains(q);
    }
}