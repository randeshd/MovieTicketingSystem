package com.movieticketing.dao;

import com.movieticketing.exception.AuthenticationException;
import com.movieticketing.exception.ValidationException;
import com.movieticketing.model.Cashier;
import com.movieticketing.model.Customer;
import com.movieticketing.model.Manager;
import com.movieticketing.model.Role;
import com.movieticketing.model.User;
import com.movieticketing.util.PasswordUtil;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {

    public User login(String email, String password) throws AuthenticationException, SQLException {
        String sql = "SELECT u.user_id, u.name, u.email, u.password_hash, u.role, u.is_active, "
                + "c.customer_id, c.phone, c.nic, c.date_of_birth, ca.cashier_id, m.manager_id "
                + "FROM users u "
                + "LEFT JOIN customers c ON c.user_id = u.user_id "
                + "LEFT JOIN cashiers ca ON ca.user_id = u.user_id "
                + "LEFT JOIN managers m ON m.user_id = u.user_id "
                + "WHERE u.email = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setString(1, email.trim());
            try (ResultSet rs = pst.executeQuery()) {
                if (!rs.next() || !PasswordUtil.matches(password, rs.getString("password_hash"))) {
                    throw new AuthenticationException("Wrong email or password.");
                }
                if (!rs.getBoolean("is_active")) {
                    throw new AuthenticationException("This account has been deactivated. Contact the manager.");
                }

                int userId = rs.getInt("user_id");
                String name = rs.getString("name");
                String mail = rs.getString("email");
                String hash = rs.getString("password_hash");
                Role role = Role.valueOf(rs.getString("role"));

                if (role == Role.CUSTOMER) {
                    return new Customer(userId, name, mail, hash, true, rs.getInt("customer_id"),
                            rs.getString("phone"), rs.getString("nic"),
                            rs.getDate("date_of_birth").toLocalDate());
                } else if (role == Role.CASHIER) {
                    return new Cashier(userId, name, mail, hash, true, rs.getInt("cashier_id"));
                } else {
                    return new Manager(userId, name, mail, hash, true, rs.getInt("manager_id"));
                }
            }
        }
    }

    public void registerCustomer(Customer customer, String password) throws ValidationException, SQLException {
        checkPassword(password);

        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int userId = insertUser(con, customer.getName(), customer.getEmail(), password, Role.CUSTOMER);
                String sql = "INSERT INTO customers (user_id, nic, phone, date_of_birth) VALUES (?, ?, ?, ?)";
                try (PreparedStatement pst = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    pst.setInt(1, userId);
                    pst.setString(2, customer.getNic());
                    pst.setString(3, customer.getPhone());
                    pst.setDate(4, Date.valueOf(customer.getDateOfBirth()));
                    pst.executeUpdate();
                    customer.setCustomerId(getGeneratedId(pst));
                }
                con.commit();
                customer.setUserId(userId);
            } catch (SQLException e) {
                con.rollback();
                if (e.getErrorCode() == 1062) {
                    throw new ValidationException("That email or NIC is already registered.");
                }
                throw e;
            }
        }
    }

    public void addStaff(User user, String password) throws ValidationException, SQLException {
        if (user.getRole() == Role.CUSTOMER) {
            throw new ValidationException("Use customer registration for customers.");
        }
        checkPassword(password);

        String subSql;
        if (user.getRole() == Role.CASHIER) {
            subSql = "INSERT INTO cashiers (user_id) VALUES (?)";
        } else {
            subSql = "INSERT INTO managers (user_id) VALUES (?)";
        }

        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int userId = insertUser(con, user.getName(), user.getEmail(), password, user.getRole());
                try (PreparedStatement pst = con.prepareStatement(subSql, Statement.RETURN_GENERATED_KEYS)) {
                    pst.setInt(1, userId);
                    pst.executeUpdate();
                    int subId = getGeneratedId(pst);
                    if (user instanceof Cashier) {
                        ((Cashier) user).setCashierId(subId);
                    } else if (user instanceof Manager) {
                        ((Manager) user).setManagerId(subId);
                    }
                }
                con.commit();
                user.setUserId(userId);
            } catch (SQLException e) {
                con.rollback();
                if (e.getErrorCode() == 1062) {
                    throw new ValidationException("That email is already registered.");
                }
                throw e;
            }
        }
    }

    public void updateProfile(User user) throws ValidationException, SQLException {
        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                String sql = "UPDATE users SET name = ?, email = ? WHERE user_id = ?";
                try (PreparedStatement pst = con.prepareStatement(sql)) {
                    pst.setString(1, user.getName().trim());
                    pst.setString(2, user.getEmail().trim());
                    pst.setInt(3, user.getUserId());
                    if (pst.executeUpdate() != 1) {
                        con.rollback();
                        throw new ValidationException("This account could not be found.");
                    }
                }

                if (user instanceof Customer) {
                    Customer customer = (Customer) user;
                    String customerSql = "UPDATE customers SET phone = ?, nic = ?, date_of_birth = ? "
                            + "WHERE customer_id = ?";
                    try (PreparedStatement pst = con.prepareStatement(customerSql)) {
                        pst.setString(1, customer.getPhone());
                        pst.setString(2, customer.getNic());
                        pst.setDate(3, Date.valueOf(customer.getDateOfBirth()));
                        pst.setInt(4, customer.getCustomerId());
                        if (pst.executeUpdate() != 1) {
                            con.rollback();
                            throw new ValidationException("This account could not be found.");
                        }
                    }
                }
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                if (e.getErrorCode() == 1062) {
                    throw new ValidationException("That email or NIC is already used by another account.");
                }
                throw e;
            }
        }
    }

    public void changePassword(int userId, String oldPassword, String newPassword)
            throws ValidationException, AuthenticationException, SQLException {
        checkPassword(newPassword);

        String findSql = "SELECT password_hash FROM users WHERE user_id = ?";
        String hash = null;
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(findSql)) {

            pst.setInt(1, userId);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    hash = rs.getString("password_hash");
                }
            }
        }
        if (!PasswordUtil.matches(oldPassword, hash)) {
            throw new AuthenticationException("Your current password is wrong.");
        }

        String sql = "UPDATE users SET password_hash = ? WHERE user_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setString(1, PasswordUtil.hash(newPassword));
            pst.setInt(2, userId);
            pst.executeUpdate();
        }
    }

    public boolean isActive(int userId) throws SQLException {
        String sql = "SELECT is_active FROM users WHERE user_id = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, userId);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return rs.getBoolean("is_active");
                }
                return false;
            }
        }
    }

    public void setActive(int userId, boolean active) throws SQLException {
        String sql = "UPDATE users SET is_active = ? WHERE user_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setBoolean(1, active);
            pst.setInt(2, userId);
            pst.executeUpdate();
        }
    }

    public List<String[]> findStaff() throws SQLException {
        List<String[]> rows = new ArrayList<>();
        String sql = "SELECT user_id, name, email, role, is_active FROM users "
                + "WHERE role IN ('CASHIER', 'MANAGER') ORDER BY role, name";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
                String status = rs.getBoolean("is_active") ? "Active" : "Inactive";
                String[] row = {
                    String.valueOf(rs.getInt("user_id")),
                    rs.getString("name"),
                    rs.getString("email"),
                    rs.getString("role"),
                    status
                };
                rows.add(row);
            }
        }
        return rows;
    }

    private int insertUser(Connection con, String name, String email, String password, Role role) throws SQLException {
        String sql = "INSERT INTO users (name, email, password_hash, role) VALUES (?, ?, ?, ?)";
        try (PreparedStatement pst = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pst.setString(1, name.trim());
            pst.setString(2, email.trim());
            pst.setString(3, PasswordUtil.hash(password));
            pst.setString(4, role.name());
            pst.executeUpdate();
            return getGeneratedId(pst);
        }
    }

    private int getGeneratedId(PreparedStatement pst) throws SQLException {
        try (ResultSet keys = pst.getGeneratedKeys()) {
            keys.next();
            return keys.getInt(1);
        }
    }

    private void checkPassword(String password) throws ValidationException {
        if (password == null || password.length() < 8) {
            throw new ValidationException("Password must be at least 8 characters.");
        }
    }
}
