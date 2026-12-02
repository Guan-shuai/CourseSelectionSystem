package com.university.course.service;

public final class RuleViolation extends IllegalArgumentException {
    public RuleViolation(String message) {
        super(message);
    }
}
