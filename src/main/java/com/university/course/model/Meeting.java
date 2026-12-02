package com.university.course.model;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.Locale;

public record Meeting(DayOfWeek day, LocalTime start, LocalTime end) {
    public boolean overlaps(Meeting other) {
        return day == other.day && start.isBefore(other.end) && other.start.isBefore(end);
    }

    @Override
    public String toString() {
        return day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + start + "–" + end;
    }
}
