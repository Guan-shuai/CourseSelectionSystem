package com.university.course.service;

import com.university.course.dao.AccountDAO;
import com.university.course.dao.UnitOfWork;
import com.university.course.model.Account;
import com.university.course.model.Role;
import java.util.List;

public final class AccountService {
    private final UnitOfWork database;

    public AccountService(UnitOfWork database) {
        this.database = database;
    }

    public List<Account> listAccounts(Role role) {
        return database.read(dao -> dao.accounts().findByRole(role));
    }

    static void requireRole(AccountDAO accounts, String id, Role role) {
        if (id == null || accounts.findById(id).filter(account -> account.role() == role).isEmpty()) {
            throw new RuleViolation("This action requires a " + role.toString().toLowerCase(java.util.Locale.ROOT) + " account.");
        }
    }
}
