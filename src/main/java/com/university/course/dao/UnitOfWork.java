package com.university.course.dao;

import java.util.function.Function;

public interface UnitOfWork {
    <T> T read(Function<DaoFactory, T> operation);
    <T> T write(Function<DaoFactory, T> operation);
}
