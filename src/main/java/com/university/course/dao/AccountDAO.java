package com.university.course.dao;

import com.university.course.model.Account;
import com.university.course.model.Role;
import java.util.List;
import java.util.Optional;

public interface AccountDAO {
    Optional<Account> findById(String id);
    List<Account> findByRole(Role role);
}
