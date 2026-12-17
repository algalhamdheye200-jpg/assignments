package com.banking.operations;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import com.banking.BankOperations;
import com.banking.database.DBConnection;
import com.banking.exception.InsufficientBalanceException;
import com.banking.exception.InvalidAccountException;
import com.banking.model.Account;
import com.banking.model.Customer;
import com.banking.model.Transaction;
import com.banking.utility.AccountNumberGenerator;

/**
 * Implements banking operations directly with JDBC.
 * Invalid user input is reported with IllegalArgumentException; Main prints its message.
 */
public class BankingOperations implements BankOperations {

    /** local part: dot-separated words; domain: labels that don't start or end with '-', then a 2+ letter ending. */
    private static final Pattern EMAIL = Pattern.compile(
            "^[A-Za-z0-9_%+-]+(\\.[A-Za-z0-9_%+-]+)*@([A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?\\.)+[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9]{7,14}$");
    /** Starts with a letter; then letters, spaces, apostrophes, dots or hyphens (O'Brien, Jean-Luc, Dr. Rao). */
    private static final Pattern NAME = Pattern.compile("^\\p{L}[\\p{L} .'-]*$");
    private static final int MAX_ACCOUNT_NUMBER_ATTEMPTS = 5;
    /** Largest value a DECIMAL(12,2) column can hold. */
    public static final BigDecimal MAX_BALANCE = new BigDecimal("9999999999.99");
    private static final int MAX_REFERENCE_LENGTH = 50;

    private static final String ACCOUNT_COLUMNS =
            "SELECT account_number, customer_id, account_type, balance, created_date FROM accounts ";

    // ------------------------------------------------------------------ customers

    // Field validators. Each returns an error message, or null when the value is fine.
    // Main uses them to re-prompt one field at a time; createCustomer/createAccount use them again as a safety net.

    public static String nameError(String name) {
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) {
            return "Name is required.";
        }
        if (n.length() > 100) {
            return "Name can be at most 100 characters.";
        }
        if (!NAME.matcher(n).matches()) {
            return "Name must start with a letter and use only letters, spaces, . ' or -";
        }
        return null;
    }

    public static String emailError(String email) {
        String e = email == null ? "" : email.trim();
        if (e.isEmpty()) {
            return "Email is required.";
        }
        if (e.length() > 100 || !EMAIL.matcher(e).matches()) {
            return "Email address is not valid. Example: name@example.com";
        }
        return null;
    }

    public static String phoneError(String phone) {
        String p = phone == null ? "" : phone.trim();
        if (!PHONE.matcher(p).matches()) {
            return "Phone must be 7 to 14 digits (optional leading +), no spaces or dashes.";
        }
        return null;
    }

    /** Returns "Savings" or "Current" for any capitalisation, or null for anything else. */
    public static String normalizeAccountType(String type) {
        String t = type == null ? "" : type.trim();
        if ("savings".equalsIgnoreCase(t)) {
            return "Savings";
        }
        if ("current".equalsIgnoreCase(t)) {
            return "Current";
        }
        return null;
    }

    private static void require(String error) {
        if (error != null) {
            throw new IllegalArgumentException(error);
        }
    }

    @Override
    public int createCustomer(String name, String email, String phone) throws SQLException {
        require(nameError(name));
        require(emailError(email));
        require(phoneError(phone));
        name = name.trim();
        email = email.trim().toLowerCase();
        phone = phone.trim();

        String sql = "INSERT INTO customers (customer_name, email, phone) VALUES (?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, phone);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            if (isConstraintViolation(e)) {
                throw new IllegalArgumentException("A customer with this email already exists.");
            }
            throw e;
        }
    }

    @Override
    public Customer searchCustomer(int customerId) throws SQLException, InvalidAccountException {
        return findCustomer("SELECT customer_id, customer_name, email, phone FROM customers WHERE customer_id = ?",
                ps -> ps.setInt(1, customerId), "Customer ID " + customerId + " does not exist.");
    }

    @Override
    public Customer searchCustomer(String email) throws SQLException, InvalidAccountException {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email is required.");
        }
        return findCustomer("SELECT customer_id, customer_name, email, phone FROM customers WHERE email = ?",
                ps -> ps.setString(1, email.trim().toLowerCase()), "No customer found with email " + email + ".");
    }

    private interface ParamSetter {
        void set(PreparedStatement ps) throws SQLException;
    }

    private Customer findCustomer(String sql, ParamSetter setter, String notFoundMessage)
            throws SQLException, InvalidAccountException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            setter.set(ps);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new InvalidAccountException(notFoundMessage);
                }
                return new Customer(rs.getInt("customer_id"), rs.getString("customer_name"),
                        rs.getString("email"), rs.getString("phone"));
            }
        }
    }

    // ------------------------------------------------------------------ accounts

    @Override
    public long createAccount(int customerId, String accountType) throws SQLException, InvalidAccountException {
        String type = normalizeAccountType(accountType);
        if (type == null) {
            throw new IllegalArgumentException("Account type must be Savings or Current.");
        }

        String sql = "INSERT INTO accounts (account_number, customer_id, account_type, balance, created_date) "
                + "VALUES (?, ?, ?, 0.00, ?)";
        try (Connection con = DBConnection.getConnection()) {
            if (!customerExists(con, customerId)) {
                throw new InvalidAccountException("Customer ID " + customerId + " does not exist.");
            }
            for (int attempt = 1; attempt <= MAX_ACCOUNT_NUMBER_ATTEMPTS; attempt++) {
                long accountNumber = AccountNumberGenerator.generate();
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setLong(1, accountNumber);
                    ps.setInt(2, customerId);
                    ps.setString(3, type);
                    ps.setDate(4, Date.valueOf(LocalDate.now()));
                    ps.executeUpdate();
                    return accountNumber;
                } catch (SQLException e) {
                    // Duplicate account number: generate another one. Anything else is a real error.
                    if (!isConstraintViolation(e) || attempt == MAX_ACCOUNT_NUMBER_ATTEMPTS) {
                        throw e;
                    }
                }
            }
            throw new SQLException("Could not generate a unique account number.");
        }
    }

    @Override
    public Account searchAccount(long accountNumber) throws SQLException, InvalidAccountException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(ACCOUNT_COLUMNS + "WHERE account_number = ?")) {
            ps.setLong(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new InvalidAccountException("Account " + accountNumber + " does not exist.");
                }
                return mapAccount(rs);
            }
        }
    }

    @Override
    public List<Account> getAccountsOfCustomer(int customerId) throws SQLException {
        List<Account> accounts = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(ACCOUNT_COLUMNS + "WHERE customer_id = ? ORDER BY account_number")) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    accounts.add(mapAccount(rs));
                }
            }
        }
        return accounts;
    }

    @Override
    public BigDecimal checkBalance(long accountNumber) throws SQLException, InvalidAccountException {
        return searchAccount(accountNumber).getBalance();
    }

    // ------------------------------------------------------------------ deposit / withdraw

    @Override
    public void deposit(long accountNumber, BigDecimal amount) throws SQLException, InvalidAccountException {
        deposit(accountNumber, amount, "DEP-" + shortId());
    }

    @Override
    public void deposit(long accountNumber, BigDecimal amount, String reference)
            throws SQLException, InvalidAccountException {
        BigDecimal value = validateAmount(amount);
        String ref = validateReference(reference);
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                Account acc = lockAccount(con, accountNumber);
                BigDecimal newBalance = acc.getBalance().add(value);
                checkBalanceLimit(accountNumber, newBalance);
                updateBalance(con, accountNumber, newBalance);
                insertTransaction(con, accountNumber, Transaction.DEPOSIT, value, ref, LocalDateTime.now());
                con.commit();
            } catch (SQLException | InvalidAccountException | RuntimeException e) {
                rollbackQuietly(con, e);
                throw e;
            }
        }
    }

    @Override
    public void withdraw(long accountNumber, BigDecimal amount)
            throws SQLException, InvalidAccountException, InsufficientBalanceException {
        BigDecimal value = validateAmount(amount);
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                Account acc = lockAccount(con, accountNumber);
                // Polymorphism: each account type defines its own per-withdrawal limit.
                if (value.compareTo(acc.getWithdrawalLimit()) > 0) {
                    throw new IllegalArgumentException(acc.getAccountType() + " accounts allow at most "
                            + acc.getWithdrawalLimit() + " per withdrawal.");
                }
                if (acc.getBalance().compareTo(value) < 0) {
                    throw new InsufficientBalanceException(accountNumber, acc.getBalance(), value);
                }
                updateBalance(con, accountNumber, acc.getBalance().subtract(value));
                insertTransaction(con, accountNumber, Transaction.WITHDRAWAL, value,
                        "WDR-" + shortId(), LocalDateTime.now());
                con.commit();
            } catch (SQLException | InvalidAccountException | InsufficientBalanceException | RuntimeException e) {
                rollbackQuietly(con, e);
                throw e;
            }
        }
    }

    // ------------------------------------------------------------------ transfer

    @Override
    public void transfer(long fromAccount, long toAccount, BigDecimal amount)
            throws SQLException, InvalidAccountException, InsufficientBalanceException {
        BigDecimal value = validateAmount(amount);
        if (fromAccount == toAccount) {
            throw new IllegalArgumentException("Sender and receiver accounts must be different.");
        }

        // One connection, one transaction for the whole transfer.
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                // Lock in a fixed order (lowest number first) so two opposite transfers cannot deadlock.
                Account sender;
                Account receiver;
                if (fromAccount < toAccount) {
                    sender = lockAccount(con, fromAccount);
                    receiver = lockAccount(con, toAccount);
                } else {
                    receiver = lockAccount(con, toAccount);
                    sender = lockAccount(con, fromAccount);
                }

                if (sender.getBalance().compareTo(value) < 0) {
                    throw new InsufficientBalanceException(fromAccount, sender.getBalance(), value);
                }
                BigDecimal receiverBalance = receiver.getBalance().add(value);
                checkBalanceLimit(toAccount, receiverBalance);

                LocalDateTime now = LocalDateTime.now();
                String reference = "TRF-" + shortId();

                updateBalance(con, fromAccount, sender.getBalance().subtract(value));
                updateBalance(con, toAccount, receiverBalance);
                insertTransaction(con, fromAccount, Transaction.TRANSFER, value.negate(), reference, now);
                insertTransaction(con, toAccount, Transaction.TRANSFER, value, reference, now);

                con.commit();
            } catch (SQLException | InvalidAccountException | InsufficientBalanceException | RuntimeException e) {
                rollbackQuietly(con, e);
                throw e;
            }
        }
    }

    // ------------------------------------------------------------------ history

    @Override
    public List<Transaction> getTransactionHistory(long accountNumber) throws SQLException, InvalidAccountException {
        searchAccount(accountNumber); // validates the account

        String sql = "SELECT t.transaction_id, t.account_number, t.transaction_type, t.amount, "
                + "t.transaction_reference, t.transaction_date "
                + "FROM transactions t "
                + "JOIN accounts a ON a.account_number = t.account_number "
                + "JOIN customers c ON c.customer_id = a.customer_id "
                + "WHERE t.account_number = ? "
                + "ORDER BY t.transaction_date DESC, t.transaction_id DESC";

        List<Transaction> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Transaction(
                            rs.getInt("transaction_id"),
                            rs.getLong("account_number"),
                            rs.getString("transaction_type"),
                            rs.getBigDecimal("amount"),
                            rs.getString("transaction_reference"),
                            rs.getTimestamp("transaction_date").toLocalDateTime()));
                }
            }
        }
        return list;
    }

    // ------------------------------------------------------------------ helpers

    /**
     * Checks an amount and returns it with exactly 2 decimal places.
     * 100.500 is accepted (same value as 100.50); 100.005 is rejected.
     */
    private BigDecimal validateAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        if (amount.compareTo(MAX_BALANCE) > 0) {
            throw new IllegalArgumentException("Amount is too large (max " + MAX_BALANCE.toPlainString() + ").");
        }
        BigDecimal stripped = amount.stripTrailingZeros();
        if (stripped.scale() > 2) {
            throw new IllegalArgumentException("Amount can have at most 2 decimal places.");
        }
        return stripped.setScale(2);
    }

    private String validateReference(String reference) {
        if (reference == null || reference.trim().isEmpty()) {
            return "DEP-" + shortId();
        }
        String ref = reference.trim();
        if (ref.length() > MAX_REFERENCE_LENGTH) {
            throw new IllegalArgumentException("Reference can be at most " + MAX_REFERENCE_LENGTH + " characters.");
        }
        return ref;
    }

    /** A balance above DECIMAL(12,2) would be rejected by MySQL; report it as a business rule instead. */
    private void checkBalanceLimit(long accountNumber, BigDecimal newBalance) {
        if (newBalance.compareTo(MAX_BALANCE) > 0) {
            throw new IllegalArgumentException("Account " + accountNumber
                    + " cannot hold more than " + MAX_BALANCE.toPlainString() + ".");
        }
    }

    /** Rolls back; if the rollback itself fails, keeps the original error and attaches the rollback error to it. */
    private void rollbackQuietly(Connection con, Exception original) {
        try {
            con.rollback();
        } catch (SQLException rollbackError) {
            original.addSuppressed(rollbackError);
        }
    }

    private boolean customerExists(Connection con, int customerId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM customers WHERE customer_id = ?")) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Reads the account and locks its row until the surrounding transaction ends. */
    private Account lockAccount(Connection con, long accountNumber) throws SQLException, InvalidAccountException {
        try (PreparedStatement ps = con.prepareStatement(ACCOUNT_COLUMNS + "WHERE account_number = ? FOR UPDATE")) {
            ps.setLong(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new InvalidAccountException("Account " + accountNumber + " does not exist.");
                }
                return mapAccount(rs);
            }
        }
    }

    private void updateBalance(Connection con, long accountNumber, BigDecimal newBalance) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE accounts SET balance = ? WHERE account_number = ?")) {
            ps.setBigDecimal(1, newBalance);
            ps.setLong(2, accountNumber);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Balance update failed for account " + accountNumber);
            }
        }
    }

    private void insertTransaction(Connection con, long accountNumber, String type, BigDecimal amount,
                                   String reference, LocalDateTime when) throws SQLException {
        String sql = "INSERT INTO transactions (account_number, transaction_type, amount, "
                + "transaction_reference, transaction_date) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, accountNumber);
            ps.setString(2, type);
            ps.setBigDecimal(3, amount);
            ps.setString(4, reference);
            ps.setTimestamp(5, Timestamp.valueOf(when));
            ps.executeUpdate();
        }
    }

    private Account mapAccount(ResultSet rs) throws SQLException {
        return Account.of(rs.getString("account_type"), rs.getLong("account_number"),
                rs.getInt("customer_id"), rs.getBigDecimal("balance"),
                rs.getDate("created_date").toLocalDate());
    }

    /** SQLState class 23 = integrity constraint violation (duplicate key, foreign key, ...). */
    private boolean isConstraintViolation(SQLException e) {
        return e.getSQLState() != null && e.getSQLState().startsWith("23");
    }

    private String shortId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }
}
