package com.residencecare.model;

/** A simple id + label pair for combo boxes. */
public record Option(int id, String label) {
    @Override
    public String toString() {
        return label;
    }
}
