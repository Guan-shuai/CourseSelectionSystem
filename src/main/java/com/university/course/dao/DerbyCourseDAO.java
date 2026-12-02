package com.university.course.dao;

import com.university.course.model.Course;
import com.university.course.model.Meeting;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

final class DerbyCourseDAO extends JdbcDAO implements CourseDAO {
    private static final String SELECT =
            "SELECT CODE, TITLE, CAPACITY, PREREQUISITE, LECTURER_ID, MEETING_DAY, START_MIN, END_MIN FROM COURSES";

    DerbyCourseDAO(Connection connection) {
        super(connection);
    }

    @Override
    public List<Course> findAll() {
        return query(SELECT + " ORDER BY CODE", DerbyCourseDAO::toCourse);
    }

    @Override
    public Optional<Course> findByCode(String code) {
        return query(SELECT + " WHERE CODE = ?", DerbyCourseDAO::toCourse, code).stream().findFirst();
    }

    @Override
    public List<Course> findByLecturer(String lecturerId) {
        return query(SELECT + " WHERE LECTURER_ID = ? ORDER BY CODE", DerbyCourseDAO::toCourse, lecturerId);
    }

    @Override
    public List<Course> findDependingOn(String code) {
        return query(SELECT + " WHERE PREREQUISITE = ? ORDER BY CODE", DerbyCourseDAO::toCourse, code);
    }

    @Override
    public void insert(Course course) {
        execute("""
                INSERT INTO COURSES (TITLE, CAPACITY, PREREQUISITE, LECTURER_ID, MEETING_DAY, START_MIN, END_MIN, CODE)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, values(course));
    }

    @Override
    public void update(Course course) {
        execute("""
                UPDATE COURSES SET TITLE = ?, CAPACITY = ?, PREREQUISITE = ?, LECTURER_ID = ?,
                    MEETING_DAY = ?, START_MIN = ?, END_MIN = ? WHERE CODE = ?
                """, values(course));
    }

    @Override
    public void delete(String code) {
        execute("DELETE FROM COURSES WHERE CODE = ?", code);
    }

    private static Object[] values(Course course) {
        Meeting meeting = course.meeting();
        return new Object[] {course.title(), course.capacity(), course.prerequisite(), course.lecturerId(),
                meeting.day().getValue(), meeting.start().toSecondOfDay() / 60,
                meeting.end().toSecondOfDay() / 60, course.code()};
    }

    private static Course toCourse(ResultSet row) throws SQLException {
        Meeting meeting = new Meeting(DayOfWeek.of(row.getInt("MEETING_DAY")),
                LocalTime.ofSecondOfDay(row.getInt("START_MIN") * 60L),
                LocalTime.ofSecondOfDay(row.getInt("END_MIN") * 60L));
        return new Course(row.getString("CODE"), row.getString("TITLE"), row.getInt("CAPACITY"),
                row.getString("PREREQUISITE"), row.getString("LECTURER_ID"), meeting);
    }
}
