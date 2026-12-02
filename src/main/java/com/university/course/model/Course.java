package com.university.course.model;

public record Course(String code, String title, int capacity, String prerequisite, String lecturerId, Meeting meeting) {
}
