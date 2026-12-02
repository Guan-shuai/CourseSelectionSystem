package com.university.course.dao;

import com.university.course.model.Account;
import com.university.course.model.Role;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

final class DerbyAccountDAO extends JdbcDAO implements AccountDAO {
    private static final String SELECT = "SELECT ACCOUNT_ID, DISPLAY_NAME, USER_ROLE FROM APP_ACCOUNT";

    DerbyAccountDAO(Connection connection) {
        super(connection);
    }

    @Override
    public Optional<Account> findById(String id) {
        return query(SELECT + " WHERE ACCOUNT_ID = ?", DerbyAccountDAO::toAccount, id).stream().findFirst();
    }

    @Override
    public List<Account> findByRole(Role role) {
        return query(SELECT + " WHERE USER_ROLE = ? ORDER BY ACCOUNT_ID", DerbyAccountDAO::toAccount, role.name());
    }

    private static Account toAccount(ResultSet row) throws SQLException {
        return new Account(row.getString(1), row.getString(2), Role.valueOf(row.getString(3)));
    }
}
