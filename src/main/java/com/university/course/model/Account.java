package com.university.course.model;

public record Account(String id, String name, Role role) {
    @Override
    public String toString() {
        return name + " (" + id + ")";
    }
}
