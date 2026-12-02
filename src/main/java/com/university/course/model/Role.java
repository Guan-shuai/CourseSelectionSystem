package com.university.course.model;

public enum Role {
    STUDENT("Student"), LECTURER("Lecturer"), ADMIN("Administrator");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
