package com.banking;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import com.banking.exception.InsufficientBalanceException;
import com.banking.exception.InvalidAccountException;
import com.banking.model.Account;
import com.banking.model.CurrentAccount;
import com.banking.model.Customer;
import com.banking.model.SavingsAccount;
import com.banking.model.Transaction;
import com.banking.operations.BankingOperations;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * JUnit 5 edge-case test suite: 69 tests across customers, accounts, deposits, withdrawals,
 * transfers, history, concurrency, the model classes and the console app.
 *
 * It creates and uses a separate database, banking_test_db, so real data in banking_db is never touched.
 * Server settings come from -Dtest.server.url / -Dtest.user / -Dtest.password
 * (default jdbc:mysql://localhost:3306, root / root).
 *
 * Run: see run-tests.ps1 / run-tests.sh in the project root.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Banking Management System")
public class BankingSystemTest {

    private static final String TEST_DB = "banking_test_db";
    private static final String SERVER = System.getProperty("test.server.url", "jdbc:mysql://localhost:3306");
    private static final String USER = System.getProperty("test.user", "root");
    private static final String PASSWORD = System.getProperty("test.password", "root");
    private static final String OPTIONS = "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String TEST_URL = SERVER + "/" + TEST_DB + OPTIONS;

    private static BankOperations bank;
    private static int emailCounter;

    // ================================================================== runner

    // ================================================================== JUnit setup

    /** Runs once before all tests: builds banking_test_db from sql/schema.sql and points the app at it. */
    @BeforeAll
    static void setUpAll() throws Exception {
        setUpDatabase();
        System.setProperty("db.url", TEST_URL);
        System.setProperty("db.user", USER);
        System.setProperty("db.password", PASSWORD);
        bank = new BankingOperations();
    }

    @FunctionalInterface
    private interface TestBody {
        void run() throws Exception;
    }

    // ================================================================== assertions (JUnit 5)

    private static void check(boolean condition, String message) {
        assertTrue(condition, message);
    }

    /** assertEquals, except BigDecimals are compared by value (100.0 equals 100.00). */
    private static void eq(Object expected, Object actual) {
        if (expected instanceof BigDecimal && actual instanceof BigDecimal) {
            assertEquals(0, ((BigDecimal) expected).compareTo((BigDecimal) actual),
                    "expected <" + expected + "> but was <" + actual + ">");
        } else {
            assertEquals(expected, actual);
        }
    }

    private static <T extends Throwable> T expect(Class<T> type, TestBody body) {
        return assertThrows(type, body::run);
    }

    /**
     * Classpath for starting Main as its own process: the app's classes, the MySQL driver and resources/.
     * Built from where those classes were really loaded, so it works under the JUnit console runner,
     * Maven and VS Code alike (each starts the tests with a different java.class.path).
     */
    private static String appClasspath() {
        try {
            List<String> parts = new ArrayList<>();
            parts.add(Paths.get(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString());
            parts.add(Paths.get(Class.forName("com.mysql.cj.jdbc.Driver").getProtectionDomain().getCodeSource().getLocation().toURI()).toString());
            File resources = new File("resources");
            if (resources.isDirectory()) {
                parts.add(resources.getAbsolutePath());
            }
            return String.join(File.pathSeparator, parts);
        } catch (Exception e) {
            throw new IllegalStateException("could not build the app classpath", e);
        }
    }

    /**
     * Maven and VS Code copy db.properties into the compiled classes folder. For the missing-config test,
     * such a folder is copied to a temp folder without that file; anything else is returned as is.
     */
    private static String withoutDbProperties(String entry) {
        File dir = new File(entry).getAbsoluteFile();
        if (!dir.isDirectory() || !new File(dir, "db.properties").exists()) {
            return dir.getPath();
        }
        try {
            java.nio.file.Path from = dir.toPath();
            java.nio.file.Path to = Files.createTempDirectory("bms-classes");
            try (java.util.stream.Stream<java.nio.file.Path> walk = Files.walk(from)) {
                for (java.nio.file.Path src : (Iterable<java.nio.file.Path>) walk::iterator) {
                    java.nio.file.Path rel = from.relativize(src);
                    if (rel.toString().equals("db.properties")) {
                        continue;
                    }
                    java.nio.file.Path dst = to.resolve(rel.toString());
                    if (Files.isDirectory(src)) {
                        Files.createDirectories(dst);
                    } else {
                        Files.copy(src, dst);
                    }
                }
            }
            return to.toString();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static BigDecimal money(String s) {
        return new BigDecimal(s);
    }

    // ================================================================== helpers

    private static void setUpDatabase() throws Exception {
        String schema = new String(Files.readAllBytes(Paths.get("sql", "schema.sql")), StandardCharsets.UTF_8)
                .replace("banking_db", TEST_DB)
                .replaceAll("(?m)^\\s*--.*$", "");
        try (Connection con = DriverManager.getConnection(SERVER + "/" + OPTIONS, USER, PASSWORD);
             Statement st = con.createStatement()) {
            st.executeUpdate("DROP DATABASE IF EXISTS " + TEST_DB);
            for (String sql : schema.split(";")) {
                if (!sql.trim().isEmpty()) {
                    st.execute(sql);
                }
            }
        }
        System.out.println("Test database " + TEST_DB + " created from sql/schema.sql");
    }

    private static Connection raw() throws SQLException {
        return DriverManager.getConnection(TEST_URL, USER, PASSWORD);
    }

    private static int count(String sql) throws SQLException {
        try (Connection con = raw(); Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static int txnCount(long account) throws SQLException {
        return count("SELECT COUNT(*) FROM transactions WHERE account_number = " + account);
    }

    private static String email() {
        return "user" + (++emailCounter) + "_" + System.nanoTime() + "@test.com";
    }

    private static int newCustomer() throws SQLException {
        return bank.createCustomer("Test User", email(), "9876543210");
    }

    private static long newAccount(String type) throws Exception {
        return bank.createAccount(newCustomer(), type);
    }

    private static long fundedAccount(String type, String amount) throws Exception {
        long acc = newAccount(type);
        bank.deposit(acc, money(amount));
        return acc;
    }

    private static String repeat(char c, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            sb.append(c);
        }
        return sb.toString();
    }

    // ================================================================== customers

    @Test
    @Order(1)
    @Tag("customer")
    @DisplayName("Customer: create customer returns a generated ID and stores trimmed, lower-case email")
    void createCustomerHappyPath() throws Exception {
        int id = bank.createCustomer("  Aisha Khan  ", "  Aisha.Khan@Example.COM ", "+919876543210");
        check(id > 0, "id should be positive");
        Customer c = bank.searchCustomer(id);
        eq("Aisha Khan", c.getCustomerName());
        eq("aisha.khan@example.com", c.getEmail());
        eq("+919876543210", c.getPhone());
    }

    @Test
    @Order(2)
    @Tag("customer")
    @DisplayName("Customer: customer IDs are unique and increasing")
    void customerIdsUnique() throws Exception {
        int a = newCustomer();
        int b = newCustomer();
        check(b > a, "second id " + b + " should be greater than " + a);
    }

    @Test
    @Order(3)
    @Tag("customer")
    @DisplayName("Customer: duplicate email is rejected")
    void duplicateEmail() throws Exception {
        String e = email();
        bank.createCustomer("First", e, "1234567");
        IllegalArgumentException ex = expect(IllegalArgumentException.class,
                () -> bank.createCustomer("Second", e, "1234567"));
        check(ex.getMessage().contains("already exists"), ex.getMessage());
        eq(1, count("SELECT COUNT(*) FROM customers WHERE email = '" + e + "'"));
    }

    @Test
    @Order(4)
    @Tag("customer")
    @DisplayName("Customer: duplicate email with different case/spaces is rejected")
    void duplicateEmailDifferentCase() throws Exception {
        bank.createCustomer("First", "case.test@example.com", "1234567");
        expect(IllegalArgumentException.class,
                () -> bank.createCustomer("Second", "  CASE.Test@Example.com ", "1234567"));
    }

    @Test
    @Order(5)
    @Tag("customer")
    @DisplayName("Customer: empty / blank / null name is rejected")
    void blankName() throws Exception {
        expect(IllegalArgumentException.class, () -> bank.createCustomer("", email(), "1234567"));
        expect(IllegalArgumentException.class, () -> bank.createCustomer("    ", email(), "1234567"));
        expect(IllegalArgumentException.class, () -> bank.createCustomer(null, email(), "1234567"));
    }

    @Test
    @Order(6)
    @Tag("customer")
    @DisplayName("Customer: name of 100 chars accepted, 101 rejected (checked after trimming)")
    void nameLength() throws Exception {
        bank.createCustomer(repeat('a', 100), email(), "1234567");
        bank.createCustomer("  " + repeat('b', 100) + "  ", email(), "1234567");   // 100 after trim
        expect(IllegalArgumentException.class, () -> bank.createCustomer(repeat('c', 101), email(), "1234567"));
    }

    @Test
    @Order(7)
    @Tag("customer")
    @DisplayName("Customer: names like 123, 1abc, @#$ are rejected; O'Brien, Jean-Luc, José are accepted")
    void nameRules() throws Exception {
        String[] bad = {"123", "1", "1abc", "John3", "@#$", "-Ann", "'Ann", ".", "Robert'); DROP TABLE customers;--", "Ann_Lee"};
        for (String n : bad) {
            expect(IllegalArgumentException.class, () -> bank.createCustomer(n, email(), "1234567"));
        }
        String[] good = {"O'Brien", "Jean-Luc Picard", "Dr. Rao", "José Núñez", "A"};
        for (String n : good) {
            int id = bank.createCustomer(n, email(), "1234567");
            eq(n, bank.searchCustomer(id).getCustomerName());
        }
    }

    @Test
    @Order(9)
    @Tag("customer")
    @DisplayName("Customer: valid email shapes are accepted")
    void goodEmails() throws Exception {
        String[] good = {"a@b.co", "first.last@example.com", "user+tag@mail.example.org", "x_y-z@sub-domain.example.in",
                "UPPER@EXAMPLE.COM", "a1@b2.io"};
        for (String e : good) {
            bank.createCustomer("Name", "n" + (++emailCounter) + e, "1234567");
        }
    }

    @Test
    @Order(10)
    @Tag("customer")
    @DisplayName("Customer: field validators used by the console return the right messages")
    void fieldValidators() throws Exception {
        check(BankingOperations.nameError("123") != null, "name 123");
        check(BankingOperations.nameError("  Aisha Khan ") == null, "good name");
        check(BankingOperations.emailError("123").contains("not valid"), "email 123");
        check(BankingOperations.emailError("").contains("required"), "blank email");
        check(BankingOperations.emailError(" a@b.co ") == null, "good email");
        check(BankingOperations.phoneError("12") != null, "phone 12");
        check(BankingOperations.phoneError("+919876543210") == null, "good phone");
        eq("Savings", BankingOperations.normalizeAccountType(" sAvInGs "));
        eq("Current", BankingOperations.normalizeAccountType("CURRENT"));
        eq(null, BankingOperations.normalizeAccountType("sav"));
        eq(null, BankingOperations.normalizeAccountType(null));
    }

    @Test
    @Order(8)
    @Tag("customer")
    @DisplayName("Customer: malformed emails are rejected (123, @, .com, a..b@x.com, a@x..com, ...)")
    void badEmails() throws Exception {
        String[] bad = {"", "   ", "123", "1", "@", ".com", "abc@123", "plainaddress", "a@b", "@example.com", "user@",
                "user@@example.com", "user name@example.com", "user@example", "user@example.c", "a..b@x.com",
                ".a@x.com", "a.@x.com", "a@x..com", "a@.com", "a@-x.com", "a@x-.com", "a@x.c0m", "a@x.com.", null};
        for (String e : bad) {
            expect(IllegalArgumentException.class, () -> bank.createCustomer("Name", e, "1234567"));
        }
    }

    @Test
    @Order(11)
    @Tag("customer")
    @DisplayName("Customer: email longer than 100 chars is rejected")
    void longEmail() throws Exception {
        String e = repeat('x', 92) + "@test.com";   // 101 chars
        expect(IllegalArgumentException.class, () -> bank.createCustomer("Name", e, "1234567"));
    }

    @Test
    @Order(12)
    @Tag("customer")
    @DisplayName("Customer: bad phone numbers are rejected")
    void badPhones() throws Exception {
        String[] bad = {"", "123456", "123456789012345", "12345abc", "98765-43210", "+", "++1234567", "phone", null};
        for (String p : bad) {
            expect(IllegalArgumentException.class, () -> bank.createCustomer("Name", email(), p));
        }
    }

    @Test
    @Order(13)
    @Tag("customer")
    @DisplayName("Customer: valid phone formats are accepted (7..14 digits, optional +)")
    void goodPhones() throws Exception {
        bank.createCustomer("Name", email(), "1234567");
        bank.createCustomer("Name", email(), "12345678901234");
        bank.createCustomer("Name", email(), "+12345678901234");   // 15 chars fits VARCHAR(15)
        bank.createCustomer("Name", email(), " 9876543210 ");
    }

    @Test
    @Order(14)
    @Tag("customer")
    @DisplayName("Customer: SQL-injection text is stored as plain data")
    void sqlInjectionIsData() throws Exception {
        // An apostrophe is what breaks string-built SQL; with PreparedStatement it is just a character.
        String apostrophe = "O'Brien' OR 'x";
        int id = bank.createCustomer(apostrophe, email(), "1234567");
        eq(apostrophe, bank.searchCustomer(id).getCustomerName());
        check(count("SELECT COUNT(*) FROM customers") > 0, "customers table must still exist");
        expect(InvalidAccountException.class, () -> bank.searchCustomer("x' OR '1'='1@a.com"));
    }

    @Test
    @Order(15)
    @Tag("customer")
    @DisplayName("Customer: search customer by ID and by email (overloads)")
    void searchCustomerOverloads() throws Exception {
        String e = email();
        int id = bank.createCustomer("Search Me", e, "1234567");
        eq(id, bank.searchCustomer(id).getCustomerId());
        eq(id, bank.searchCustomer(e.toUpperCase()).getCustomerId());
        eq(id, bank.searchCustomer("  " + e + "  ").getCustomerId());
    }

    @Test
    @Order(16)
    @Tag("customer")
    @DisplayName("Customer: search for a missing customer ID / email throws InvalidAccountException")
    void searchMissingCustomer() throws Exception {
        expect(InvalidAccountException.class, () -> bank.searchCustomer(999999));
        expect(InvalidAccountException.class, () -> bank.searchCustomer(0));
        expect(InvalidAccountException.class, () -> bank.searchCustomer(-5));
        expect(InvalidAccountException.class, () -> bank.searchCustomer("nobody@nowhere.com"));
    }

    @Test
    @Order(17)
    @Tag("customer")
    @DisplayName("Customer: search by blank email is rejected")
    void searchBlankEmail() throws Exception {
        expect(IllegalArgumentException.class, () -> bank.searchCustomer("   "));
        expect(IllegalArgumentException.class, () -> bank.searchCustomer((String) null));
    }

    // ================================================================== accounts

    @Test
    @Order(18)
    @Tag("account")
    @DisplayName("Account: Savings and Current accounts start at 0.00, dated today, 10-digit number")
    void createAccounts() throws Exception {
        int cust = newCustomer();
        long s = bank.createAccount(cust, "Savings");
        long c = bank.createAccount(cust, "Current");
        Account sa = bank.searchAccount(s);
        Account ca = bank.searchAccount(c);
        check(sa instanceof SavingsAccount, "should be SavingsAccount");
        check(ca instanceof CurrentAccount, "should be CurrentAccount");
        eq(money("0.00"), sa.getBalance());
        eq(money("0.00"), ca.getBalance());
        eq(LocalDate.now(), sa.getCreatedDate());
        eq(10, String.valueOf(s).length());
        eq(cust, sa.getCustomerId());
    }

    @Test
    @Order(19)
    @Tag("account")
    @DisplayName("Account: account type is case-insensitive and trimmed")
    void accountTypeCaseInsensitive() throws Exception {
        int cust = newCustomer();
        eq("Savings", bank.searchAccount(bank.createAccount(cust, "  SAVINGS ")).getAccountType());
        eq("Current", bank.searchAccount(bank.createAccount(cust, "current")).getAccountType());
    }

    @Test
    @Order(20)
    @Tag("account")
    @DisplayName("Account: unknown / blank / null account type is rejected")
    void badAccountType() throws Exception {
        int cust = newCustomer();
        for (String t : new String[] {"Fixed", "", "   ", "Saving", "Savings Account", null}) {
            expect(IllegalArgumentException.class, () -> bank.createAccount(cust, t));
        }
        eq(0, bank.getAccountsOfCustomer(cust).size());
    }

    @Test
    @Order(21)
    @Tag("account")
    @DisplayName("Account: account for a non-existent customer (incl. 0 and negative IDs) is rejected")
    void accountForMissingCustomer() throws Exception {
        expect(InvalidAccountException.class, () -> bank.createAccount(999999, "Savings"));
        expect(InvalidAccountException.class, () -> bank.createAccount(0, "Savings"));
        expect(InvalidAccountException.class, () -> bank.createAccount(-1, "Current"));
    }

    @Test
    @Order(22)
    @Tag("account")
    @DisplayName("Account: 100 generated account numbers are all unique")
    void accountNumbersUnique() throws Exception {
        int cust = newCustomer();
        List<Long> numbers = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            numbers.add(bank.createAccount(cust, i % 2 == 0 ? "Savings" : "Current"));
        }
        eq(100L, numbers.stream().distinct().count());
        eq(100, bank.getAccountsOfCustomer(cust).size());
    }

    @Test
    @Order(23)
    @Tag("account")
    @DisplayName("Account: customer with several accounts lists all of them; customer with none lists empty")
    void accountsOfCustomer() throws Exception {
        int cust = newCustomer();
        bank.createAccount(cust, "Savings");
        bank.createAccount(cust, "Current");
        bank.createAccount(cust, "Savings");
        eq(3, bank.getAccountsOfCustomer(cust).size());
        eq(0, bank.getAccountsOfCustomer(newCustomer()).size());
        eq(0, bank.getAccountsOfCustomer(999999).size());
    }

    @Test
    @Order(24)
    @Tag("account")
    @DisplayName("Account: search for a missing account throws InvalidAccountException")
    void searchMissingAccount() throws Exception {
        expect(InvalidAccountException.class, () -> bank.searchAccount(1L));
        expect(InvalidAccountException.class, () -> bank.checkBalance(-1L));
        expect(InvalidAccountException.class, () -> bank.checkBalance(Long.MAX_VALUE));
    }

    // ================================================================== deposit

    @Test
    @Order(25)
    @Tag("deposit")
    @DisplayName("Deposit: deposit adds to balance and records a DEPOSIT row")
    void depositHappyPath() throws Exception {
        long acc = newAccount("Savings");
        bank.deposit(acc, money("1000"));
        bank.deposit(acc, money("250.75"));
        eq(money("1250.75"), bank.checkBalance(acc));
        List<Transaction> h = bank.getTransactionHistory(acc);
        eq(2, h.size());
        check(h.stream().allMatch(t -> Transaction.DEPOSIT.equals(t.getTransactionType())), "all deposits");
        check(h.stream().allMatch(t -> t.getTransactionReference().startsWith("DEP-")), "DEP- reference");
    }

    @Test
    @Order(26)
    @Tag("deposit")
    @DisplayName("Deposit: zero, negative and null deposits are rejected")
    void depositNonPositive() throws Exception {
        long acc = newAccount("Savings");
        expect(IllegalArgumentException.class, () -> bank.deposit(acc, money("0")));
        expect(IllegalArgumentException.class, () -> bank.deposit(acc, money("0.00")));
        expect(IllegalArgumentException.class, () -> bank.deposit(acc, money("-1")));
        expect(IllegalArgumentException.class, () -> bank.deposit(acc, money("-0.01")));
        expect(IllegalArgumentException.class, () -> bank.deposit(acc, null));
        eq(money("0"), bank.checkBalance(acc));
        eq(0, txnCount(acc));
    }

    @Test
    @Order(27)
    @Tag("deposit")
    @DisplayName("Deposit: more than 2 decimal places rejected; 0.01 and trailing zeros (100.500) accepted")
    void depositDecimals() throws Exception {
        long acc = newAccount("Savings");
        expect(IllegalArgumentException.class, () -> bank.deposit(acc, money("10.555")));
        expect(IllegalArgumentException.class, () -> bank.deposit(acc, money("0.001")));
        bank.deposit(acc, money("0.01"));
        bank.deposit(acc, money("100.500"));
        bank.deposit(acc, money("1E+3"));
        eq(money("1100.51"), bank.checkBalance(acc));
    }

    @Test
    @Order(28)
    @Tag("deposit")
    @DisplayName("Deposit: deposit to a missing account is rejected")
    void depositMissingAccount() throws Exception {
        expect(InvalidAccountException.class, () -> bank.deposit(1L, money("100")));
        expect(InvalidAccountException.class, () -> bank.deposit(0L, money("100")));
        eq(0, count("SELECT COUNT(*) FROM transactions WHERE account_number IN (0, 1)"));
    }

    @Test
    @Order(29)
    @Tag("deposit")
    @DisplayName("Deposit: deposit above the DECIMAL(12,2) maximum is rejected")
    void depositTooLarge() throws Exception {
        long acc = newAccount("Current");
        expect(IllegalArgumentException.class, () -> bank.deposit(acc, money("10000000000")));
        expect(IllegalArgumentException.class, () -> bank.deposit(acc, money("1E+20")));
        bank.deposit(acc, BankingOperations.MAX_BALANCE);
        eq(BankingOperations.MAX_BALANCE, bank.checkBalance(acc));
    }

    @Test
    @Order(30)
    @Tag("deposit")
    @DisplayName("Deposit: deposit that would push balance past the maximum is rejected, balance unchanged")
    void depositOverflowsBalance() throws Exception {
        long acc = fundedAccount("Current", "9999999999.00");
        IllegalArgumentException ex = expect(IllegalArgumentException.class, () -> bank.deposit(acc, money("1.00")));
        check(ex.getMessage().contains("cannot hold more"), ex.getMessage());
        eq(money("9999999999.00"), bank.checkBalance(acc));
        eq(1, txnCount(acc));
        bank.deposit(acc, money("0.99"));   // exactly the maximum is fine
        eq(BankingOperations.MAX_BALANCE, bank.checkBalance(acc));
    }

    @Test
    @Order(31)
    @Tag("deposit")
    @DisplayName("Deposit: overloaded deposit stores the given reference; too-long reference rejected")
    void depositWithReference() throws Exception {
        long acc = newAccount("Savings");
        bank.deposit(acc, money("50"), "CHQ-000123");
        eq("CHQ-000123", bank.getTransactionHistory(acc).get(0).getTransactionReference());
        bank.deposit(acc, money("50"), "   ");   // blank -> generated reference
        check(bank.getTransactionHistory(acc).get(0).getTransactionReference().startsWith("DEP-"), "generated ref");
        expect(IllegalArgumentException.class, () -> bank.deposit(acc, money("50"), repeat('R', 51)));
        eq(money("100"), bank.checkBalance(acc));
    }

    @Test
    @Order(32)
    @Tag("deposit")
    @DisplayName("Deposit: failed deposit leaves no transaction row")
    void failedDepositNoRow() throws Exception {
        long acc = newAccount("Savings");
        int before = count("SELECT COUNT(*) FROM transactions");
        try {
            bank.deposit(acc, money("-5"));
        } catch (IllegalArgumentException expected) {
            // expected
        }
        try {
            bank.deposit(42L, money("5"));
        } catch (InvalidAccountException expected) {
            // expected
        }
        eq(before, count("SELECT COUNT(*) FROM transactions"));
    }

    // ================================================================== withdraw

    @Test
    @Order(33)
    @Tag("withdrawal")
    @DisplayName("Withdrawal: withdrawal subtracts and records a WITHDRAWAL row")
    void withdrawHappyPath() throws Exception {
        long acc = fundedAccount("Savings", "1000");
        bank.withdraw(acc, money("300.25"));
        eq(money("699.75"), bank.checkBalance(acc));
        Transaction t = bank.getTransactionHistory(acc).get(0);
        eq(Transaction.WITHDRAWAL, t.getTransactionType());
        eq(money("300.25"), t.getAmount());
        check(t.getTransactionReference().startsWith("WDR-"), "WDR- reference");
    }

    @Test
    @Order(34)
    @Tag("withdrawal")
    @DisplayName("Withdrawal: withdrawing the exact balance leaves 0.00")
    void withdrawExactBalance() throws Exception {
        long acc = fundedAccount("Savings", "500.50");
        bank.withdraw(acc, money("500.50"));
        eq(money("0.00"), bank.checkBalance(acc));
    }

    @Test
    @Order(35)
    @Tag("withdrawal")
    @DisplayName("Withdrawal: withdrawing more than the balance throws InsufficientBalanceException, nothing changes")
    void withdrawInsufficient() throws Exception {
        long acc = fundedAccount("Savings", "100");
        InsufficientBalanceException ex = expect(InsufficientBalanceException.class,
                () -> bank.withdraw(acc, money("100.01")));
        check(ex.getMessage().contains("Available: 100.00"), ex.getMessage());
        eq(money("100"), bank.checkBalance(acc));
        eq(1, txnCount(acc));
    }

    @Test
    @Order(36)
    @Tag("withdrawal")
    @DisplayName("Withdrawal: withdrawal from an empty account fails")
    void withdrawFromEmpty() throws Exception {
        long acc = newAccount("Current");
        expect(InsufficientBalanceException.class, () -> bank.withdraw(acc, money("0.01")));
        eq(0, txnCount(acc));
    }

    @Test
    @Order(37)
    @Tag("withdrawal")
    @DisplayName("Withdrawal: zero / negative withdrawal is rejected")
    void withdrawNonPositive() throws Exception {
        long acc = fundedAccount("Savings", "100");
        expect(IllegalArgumentException.class, () -> bank.withdraw(acc, money("0")));
        expect(IllegalArgumentException.class, () -> bank.withdraw(acc, money("-50")));
        expect(IllegalArgumentException.class, () -> bank.withdraw(acc, money("1.001")));
        eq(money("100"), bank.checkBalance(acc));
    }

    @Test
    @Order(38)
    @Tag("withdrawal")
    @DisplayName("Withdrawal: withdrawal from a missing account is rejected")
    void withdrawMissingAccount() throws Exception {
        expect(InvalidAccountException.class, () -> bank.withdraw(123L, money("1")));
    }

    @Test
    @Order(39)
    @Tag("withdrawal")
    @DisplayName("Withdrawal: Savings limit 50,000 per withdrawal; Current allows more (polymorphism)")
    void withdrawalLimits() throws Exception {
        long savings = fundedAccount("Savings", "100000");
        IllegalArgumentException ex = expect(IllegalArgumentException.class,
                () -> bank.withdraw(savings, money("50000.01")));
        check(ex.getMessage().contains("Savings"), ex.getMessage());
        bank.withdraw(savings, money("50000.00"));
        eq(money("50000"), bank.checkBalance(savings));

        long current = fundedAccount("Current", "300000");
        bank.withdraw(current, money("150000"));
        expect(IllegalArgumentException.class, () -> bank.withdraw(current, money("200000.01")));
        eq(money("150000"), bank.checkBalance(current));
    }

    // ================================================================== transfer

    @Test
    @Order(40)
    @Tag("transfer")
    @DisplayName("Transfer: transfer moves money and writes debit + credit rows with the same reference")
    void transferHappyPath() throws Exception {
        long a = fundedAccount("Savings", "1000");
        long b = newAccount("Current");
        bank.transfer(a, b, money("400"));
        eq(money("600"), bank.checkBalance(a));
        eq(money("400"), bank.checkBalance(b));

        Transaction debit = bank.getTransactionHistory(a).get(0);
        Transaction credit = bank.getTransactionHistory(b).get(0);
        eq(Transaction.TRANSFER, debit.getTransactionType());
        eq(money("-400"), debit.getAmount());
        eq(money("400"), credit.getAmount());
        eq(debit.getTransactionReference(), credit.getTransactionReference());
        check(debit.getTransactionReference().startsWith("TRF-"), "TRF- reference");
        eq(2, count("SELECT COUNT(*) FROM transactions WHERE transaction_reference = '"
                + debit.getTransactionReference() + "'"));
    }

    @Test
    @Order(41)
    @Tag("transfer")
    @DisplayName("Transfer: transfer works when sender number is higher than receiver (lock order)")
    void transferReverseLockOrder() throws Exception {
        long x = fundedAccount("Savings", "500");
        long y = fundedAccount("Savings", "500");
        long high = Math.max(x, y);
        long low = Math.min(x, y);
        bank.transfer(high, low, money("200"));
        eq(money("300"), bank.checkBalance(high));
        eq(money("700"), bank.checkBalance(low));
    }

    @Test
    @Order(42)
    @Tag("transfer")
    @DisplayName("Transfer: transfer to the same account is rejected")
    void transferSameAccount() throws Exception {
        long a = fundedAccount("Savings", "100");
        expect(IllegalArgumentException.class, () -> bank.transfer(a, a, money("10")));
        eq(money("100"), bank.checkBalance(a));
        eq(1, txnCount(a));
    }

    @Test
    @Order(43)
    @Tag("transfer")
    @DisplayName("Transfer: transfer from a missing sender is rejected")
    void transferMissingSender() throws Exception {
        long b = newAccount("Savings");
        expect(InvalidAccountException.class, () -> bank.transfer(7L, b, money("10")));
        eq(0, txnCount(b));
    }

    @Test
    @Order(44)
    @Tag("transfer")
    @DisplayName("Transfer: transfer to a missing receiver is rejected and sender is untouched")
    void transferMissingReceiver() throws Exception {
        long a = fundedAccount("Savings", "100");
        expect(InvalidAccountException.class, () -> bank.transfer(a, 7L, money("10")));
        expect(InvalidAccountException.class, () -> bank.transfer(a, 99999999999L, money("10")));
        eq(money("100"), bank.checkBalance(a));
        eq(1, txnCount(a));
    }

    @Test
    @Order(45)
    @Tag("transfer")
    @DisplayName("Transfer: transfer above the sender's balance is rejected and nothing changes")
    void transferInsufficient() throws Exception {
        long a = fundedAccount("Savings", "100");
        long b = fundedAccount("Savings", "50");
        expect(InsufficientBalanceException.class, () -> bank.transfer(a, b, money("100.01")));
        eq(money("100"), bank.checkBalance(a));
        eq(money("50"), bank.checkBalance(b));
        eq(1, txnCount(a));
        eq(1, txnCount(b));
    }

    @Test
    @Order(46)
    @Tag("transfer")
    @DisplayName("Transfer: transfer of the full balance works")
    void transferFullBalance() throws Exception {
        long a = fundedAccount("Savings", "123.45");
        long b = newAccount("Savings");
        bank.transfer(a, b, money("123.45"));
        eq(money("0"), bank.checkBalance(a));
        eq(money("123.45"), bank.checkBalance(b));
    }

    @Test
    @Order(47)
    @Tag("transfer")
    @DisplayName("Transfer: zero / negative / 3-decimal transfer is rejected")
    void transferBadAmounts() throws Exception {
        long a = fundedAccount("Savings", "100");
        long b = newAccount("Savings");
        expect(IllegalArgumentException.class, () -> bank.transfer(a, b, money("0")));
        expect(IllegalArgumentException.class, () -> bank.transfer(a, b, money("-10")));
        expect(IllegalArgumentException.class, () -> bank.transfer(a, b, money("1.234")));
        expect(IllegalArgumentException.class, () -> bank.transfer(a, b, null));
        eq(money("100"), bank.checkBalance(a));
        eq(0, txnCount(b));
    }

    @Test
    @Order(48)
    @Tag("transfer")
    @DisplayName("Transfer: transfer that would overflow the receiver is rejected atomically")
    void transferReceiverOverflow() throws Exception {
        long a = fundedAccount("Current", "100");
        long b = fundedAccount("Current", "9999999999.00");
        expect(IllegalArgumentException.class, () -> bank.transfer(a, b, money("5")));
        eq(money("100"), bank.checkBalance(a));
        eq(money("9999999999.00"), bank.checkBalance(b));
        eq(1, txnCount(a));
    }

    /**
     * Forces the fourth step of a transfer (the receiver's credit row) to fail with a database trigger.
     * By then both balances have been updated and the debit row inserted, so this proves rollback() undoes them.
     */
    @Test
    @Order(49)
    @Tag("transfer")
    @DisplayName("Transfer: ATOMICITY: failure on the last insert rolls back both balances and the debit row")
    void transferRollbackOnFailure() throws Exception {
        long a = fundedAccount("Savings", "1000");
        long b = fundedAccount("Savings", "200");
        try (Connection con = raw(); Statement st = con.createStatement()) {
            st.execute("DROP TRIGGER IF EXISTS fail_credit");
            st.execute("CREATE TRIGGER fail_credit BEFORE INSERT ON transactions FOR EACH ROW "
                    + "BEGIN IF NEW.account_number = " + b + " AND NEW.transaction_type = 'TRANSFER' THEN "
                    + "SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Simulated failure while recording credit'; "
                    + "END IF; END");
        }
        try {
            SQLException ex = expect(SQLException.class, () -> bank.transfer(a, b, money("300")));
            check(ex.getMessage().contains("Simulated failure"), ex.getMessage());
            eq(money("1000"), bank.checkBalance(a));
            eq(money("200"), bank.checkBalance(b));
            eq(1, txnCount(a));   // only the original deposit: the debit row was rolled back
            eq(1, txnCount(b));
        } finally {
            try (Connection con = raw(); Statement st = con.createStatement()) {
                st.execute("DROP TRIGGER IF EXISTS fail_credit");
            }
        }
        bank.transfer(a, b, money("300"));   // works again once the fault is removed
        eq(money("700"), bank.checkBalance(a));
        eq(money("500"), bank.checkBalance(b));
    }

    @Test
    @Order(50)
    @Tag("transfer")
    @DisplayName("Transfer: money is conserved across many transfers between accounts")
    void transferConservesMoney() throws Exception {
        long[] acc = {fundedAccount("Savings", "1000"), fundedAccount("Current", "1000"), fundedAccount("Savings", "1000")};
        int ok = 0;
        for (int i = 0; i < 60; i++) {
            long from = acc[i % 3];
            long to = acc[(i + 1 + i / 3) % 3];
            if (from == to) {
                continue;
            }
            try {
                bank.transfer(from, to, money(String.valueOf(37 + i * 13)));
                ok++;
            } catch (InsufficientBalanceException ignored) {
                // some transfers are expected to bounce
            }
        }
        BigDecimal total = BigDecimal.ZERO;
        for (long a : acc) {
            total = total.add(bank.checkBalance(a));
            check(bank.checkBalance(a).signum() >= 0, "balance never negative");
        }
        eq(money("3000"), total);
        check(ok > 0, "some transfers should succeed");
    }

    // ================================================================== history

    @Test
    @Order(51)
    @Tag("history")
    @DisplayName("History: history of a missing account is rejected")
    void historyMissingAccount() throws Exception {
        expect(InvalidAccountException.class, () -> bank.getTransactionHistory(5L));
    }

    @Test
    @Order(52)
    @Tag("history")
    @DisplayName("History: history of a new account is empty")
    void historyEmpty() throws Exception {
        eq(0, bank.getTransactionHistory(newAccount("Savings")).size());
    }

    @Test
    @Order(53)
    @Tag("history")
    @DisplayName("History: history is newest first and has date, type, amount, reference")
    void historyOrderAndFields() throws Exception {
        long a = newAccount("Savings");
        bank.deposit(a, money("100"), "FIRST");
        bank.deposit(a, money("200"), "SECOND");
        bank.withdraw(a, money("50"));
        List<Transaction> h = bank.getTransactionHistory(a);
        eq(3, h.size());
        eq(Transaction.WITHDRAWAL, h.get(0).getTransactionType());
        eq("SECOND", h.get(1).getTransactionReference());
        eq("FIRST", h.get(2).getTransactionReference());
        for (Transaction t : h) {
            check(t.getTransactionDate() != null, "date present");
            check(t.getTransactionReference() != null, "reference present");
            check(t.getTransactionId() > 0, "id present");
        }
        check(!h.get(0).getTransactionDate().isBefore(h.get(2).getTransactionDate()), "newest first");
    }

    @Test
    @Order(54)
    @Tag("history")
    @DisplayName("History: history shows TRANSFER (DEBIT) / TRANSFER (CREDIT) on each side")
    void historyTransferSides() throws Exception {
        long a = fundedAccount("Savings", "500");
        long b = newAccount("Savings");
        bank.transfer(a, b, money("125"));
        eq("TRANSFER (DEBIT)", bank.getTransactionHistory(a).get(0).getDisplayType());
        eq("TRANSFER (CREDIT)", bank.getTransactionHistory(b).get(0).getDisplayType());
    }

    @Test
    @Order(55)
    @Tag("history")
    @DisplayName("History: lambda filter + stream totals give the right summary")
    void historyStreamsSummary() throws Exception {
        long a = newAccount("Savings");
        long b = fundedAccount("Savings", "1000");
        bank.deposit(a, money("500"));
        bank.deposit(a, money("250"));
        bank.withdraw(a, money("100"));
        bank.transfer(a, b, money("150"));
        bank.transfer(b, a, money("40"));
        List<Transaction> h = bank.getTransactionHistory(a);

        List<Transaction> deposits = h.stream()
                .filter(t -> Transaction.DEPOSIT.equals(t.getTransactionType()))
                .collect(Collectors.toList());
        eq(2, deposits.size());

        BigDecimal in = h.stream().filter(t -> !t.isDebit())
                .map(Transaction::getAbsoluteAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal out = h.stream().filter(Transaction::isDebit)
                .map(Transaction::getAbsoluteAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        eq(money("790"), in);    // 500 + 250 + 40
        eq(money("250"), out);   // 100 + 150
        eq(bank.checkBalance(a), in.subtract(out));
    }

    // ================================================================== concurrency

    private static int runParallel(int threads, TestBody body) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger ok = new AtomicInteger();
        List<Throwable> unexpected = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    body.run();
                    ok.incrementAndGet();
                } catch (InsufficientBalanceException expected) {
                    // a bounced operation is a valid outcome
                } catch (Throwable t) {
                    synchronized (unexpected) {
                        unexpected.add(t);
                    }
                }
                return null;
            });
        }
        start.countDown();
        pool.shutdown();
        check(pool.awaitTermination(60, TimeUnit.SECONDS), "threads did not finish (deadlock?)");
        check(unexpected.isEmpty(), "unexpected errors: " + unexpected);
        return ok.get();
    }

    @Test
    @Order(56)
    @Tag("concurrency")
    @DisplayName("Concurrency: 10 parallel withdrawals of 100 from 500: exactly 5 succeed, balance 0.00")
    void concurrentWithdrawals() throws Exception {
        long acc = fundedAccount("Savings", "500");
        int ok = runParallel(10, () -> bank.withdraw(acc, money("100")));
        eq(5, ok);
        eq(money("0"), bank.checkBalance(acc));
        eq(5, count("SELECT COUNT(*) FROM transactions WHERE transaction_type = 'WITHDRAWAL' AND account_number = " + acc));
    }

    @Test
    @Order(57)
    @Tag("concurrency")
    @DisplayName("Concurrency: 40 parallel opposite transfers A<->B: no deadlock, no lost money")
    void concurrentOppositeTransfers() throws Exception {
        long a = fundedAccount("Savings", "10000");
        long b = fundedAccount("Savings", "10000");
        AtomicInteger n = new AtomicInteger();
        runParallel(40, () -> {
            if (n.getAndIncrement() % 2 == 0) {
                bank.transfer(a, b, money("10"));
            } else {
                bank.transfer(b, a, money("10"));
            }
        });
        eq(money("20000"), bank.checkBalance(a).add(bank.checkBalance(b)));
        eq(money("10000"), bank.checkBalance(a));
    }

    @Test
    @Order(58)
    @Tag("concurrency")
    @DisplayName("Concurrency: 50 parallel deposits of 10: no lost updates")
    void concurrentDeposits() throws Exception {
        long acc = newAccount("Current");
        int ok = runParallel(50, () -> bank.deposit(acc, money("10")));
        eq(50, ok);
        eq(money("500"), bank.checkBalance(acc));
    }

    // ================================================================== models

    @Test
    @Order(59)
    @Tag("model")
    @DisplayName("Model: Account.of builds the right subclass with the right limit")
    void accountFactory() throws Exception {
        Account s = Account.of("Savings", 1L, 1, BigDecimal.ZERO, LocalDate.now());
        Account c = Account.of("current", 2L, 1, BigDecimal.ZERO, LocalDate.now());
        check(s instanceof SavingsAccount, "savings subclass");
        check(c instanceof CurrentAccount, "current subclass");
        eq(money("50000"), s.getWithdrawalLimit());
        eq(money("200000"), c.getWithdrawalLimit());
        check(s.toString().contains("Savings"), "toString shows type");
    }

    @Test
    @Order(60)
    @Tag("model")
    @DisplayName("Model: Transaction display type / debit flag / absolute amount")
    void transactionHelpers() throws Exception {
        Transaction debit = new Transaction(1, 1L, Transaction.TRANSFER, money("-5"), "R", java.time.LocalDateTime.now());
        Transaction credit = new Transaction(2, 1L, Transaction.TRANSFER, money("5"), "R", java.time.LocalDateTime.now());
        Transaction wd = new Transaction(3, 1L, Transaction.WITHDRAWAL, money("5"), "W", java.time.LocalDateTime.now());
        Transaction dep = new Transaction(4, 1L, Transaction.DEPOSIT, money("5"), "D", java.time.LocalDateTime.now());
        check(debit.isDebit() && wd.isDebit(), "debit flags");
        check(!credit.isDebit() && !dep.isDebit(), "credit flags");
        eq(money("5"), debit.getAbsoluteAmount());
        eq("TRANSFER (DEBIT)", debit.getDisplayType());
        eq("DEPOSIT", dep.getDisplayType());
    }

    // ================================================================== console (Main) end to end

    /** Runs Main in a separate JVM with the given keyboard input and returns everything it printed. */
    private static String runApp(String input, String classpath, String dbUrl, File workDir) throws Exception {
        List<String> cmd = new ArrayList<>();
        cmd.add(Paths.get(System.getProperty("java.home"), "bin", "java").toString());
        cmd.add("-cp");
        cmd.add(classpath);
        cmd.add("-Ddb.url=" + dbUrl);
        cmd.add("-Ddb.user=" + USER);
        cmd.add("-Ddb.password=" + PASSWORD);
        cmd.add("com.banking.Main");
        ProcessBuilder pb = new ProcessBuilder(cmd).redirectErrorStream(true);
        if (workDir != null) {
            pb.directory(workDir);
        }
        Process p = pb.start();
        try (OutputStream os = p.getOutputStream()) {
            os.write(input.getBytes(StandardCharsets.UTF_8));
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (InputStream is = p.getInputStream()) {
            byte[] buf = new byte[8192];
            int r;
            while ((r = is.read(buf)) != -1) {
                out.write(buf, 0, r);
            }
        }
        check(p.waitFor(60, TimeUnit.SECONDS), "app did not exit");
        String text = new String(out.toByteArray(), StandardCharsets.UTF_8);
        check(!text.contains("Exception in thread"), "app crashed:\n" + text);
        check(!text.contains("\tat com.banking"), "stack trace printed:\n" + text);
        return text;
    }

    private static String runApp(String input) throws Exception {
        return runApp(input, appClasspath(), TEST_URL, null);
    }

    private static String lines(String... l) {
        return String.join(System.lineSeparator(), l) + System.lineSeparator();
    }

    private static void contains(String out, String expected) {
        check(out.contains(expected), "output should contain [" + expected + "]\n----- output -----\n" + out);
    }

    private static long accountFrom(String out, int index) {
        String marker = "Account number: ";
        int pos = -1;
        for (int i = 0; i <= index; i++) {
            pos = out.indexOf(marker, pos + 1);
        }
        int start = pos + marker.length();
        int end = start;
        while (end < out.length() && Character.isDigit(out.charAt(end))) {
            end++;
        }
        return Long.parseLong(out.substring(start, end));
    }

    @Test
    @Order(61)
    @Tag("console")
    @DisplayName("Console: full happy-path session through the menu")
    void consoleHappyPath() throws Exception {
        String e1 = email();
        String e2 = email();
        String out = runApp(lines("1", "Console One", e1, "9876543210", "9"));
        contains(out, "BANKING MANAGEMENT SYSTEM");
        contains(out, "Customer created successfully. Customer ID: ");
        int id1 = bank.searchCustomer(e1).getCustomerId();
        int id2 = bank.createCustomer("Console Two", e2, "9876543211");

        out = runApp(lines("2", String.valueOf(id1), "Savings", "2", String.valueOf(id2), "current", "9"));
        long a = accountFrom(out, 0);
        long b = accountFrom(out, 1);

        out = runApp(lines(
                "4", String.valueOf(a), "1000",
                "5", String.valueOf(a), "250.50",
                "6", String.valueOf(a),
                "7", String.valueOf(a), String.valueOf(b), "300",
                "3", String.valueOf(id1),
                "3", e2.toUpperCase(),
                "8", String.valueOf(a), "",
                "8", String.valueOf(b), "transfer",
                "9"));
        contains(out, "Deposit successful. New balance: 1000.00");
        contains(out, "Withdrawal successful. New balance: 749.50");
        contains(out, "Balance     : 749.50");
        contains(out, "Transfer successful. Sender balance: 449.50");
        contains(out, "Name        : Console One");
        contains(out, "Name        : Console Two");
        contains(out, "TRANSFER (DEBIT)");
        contains(out, "TRANSFER (CREDIT)");
        contains(out, "Total in     : 1000.00");
        contains(out, "Total out    : 550.50");
        contains(out, "Thank you for using the Banking Management System.");
    }

    @Test
    @Order(62)
    @Tag("console")
    @DisplayName("Console: bad menu input (letters, blank, 0, 10, -1, huge) never crashes the app")
    void consoleBadMenuInput() throws Exception {
        String out = runApp(lines("abc", "", "   ", "0", "10", "-1", "99999999999", "4.5", "9"));
        int invalidNumber = out.split("Invalid number", -1).length - 1;
        int invalidChoice = out.split("Invalid choice", -1).length - 1;
        eq(5, invalidNumber);   // abc, blank, spaces, 99999999999 (too big for int), 4.5
        eq(3, invalidChoice);   // 0, 10, -1
        contains(out, "Thank you for using");
    }

    private static int occurrences(String out, String text) {
        return out.split(java.util.regex.Pattern.quote(text), -1).length - 1;
    }

    @Test
    @Order(63)
    @Tag("console")
    @DisplayName("Console: Create Customer re-prompts each bad field (name 123, email 123, duplicate email, phone 12)")
    void consoleCustomerReprompt() throws Exception {
        String taken = email();
        bank.createCustomer("Existing", taken, "1234567");
        String fresh = email();
        String out = runApp(lines("1",
                "", "123", "Aisha Khan",                                 // name: blank, digits, then good
                "123", "abc", "a@b", "a..b@x.com", taken.toUpperCase(),  // email: 4 invalid, 1 duplicate
                fresh,
                "12", "abc1234567", "98765-43210", "9876543210",         // phone: 3 invalid, then good
                "9"));
        contains(out, "Name is required.");
        contains(out, "Name must start with a letter");
        eq(4, occurrences(out, "Email address is not valid. Example: name@example.com"));
        contains(out, "A customer with this email already exists. Use a different email.");
        eq(3, occurrences(out, "Phone must be 7 to 14 digits"));
        contains(out, "Customer created successfully. Customer ID: ");
        Customer c = bank.searchCustomer(fresh);
        eq("Aisha Khan", c.getCustomerName());
        eq("9876543210", c.getPhone());
        eq(1, count("SELECT COUNT(*) FROM customers WHERE email = '" + taken + "'"));
    }

    @Test
    @Order(64)
    @Tag("console")
    @DisplayName("Console: Create Account re-prompts bad/missing customer ID and bad account type; 0 cancels")
    void consoleAccountReprompt() throws Exception {
        int cust = newCustomer();
        String out = runApp(lines("2",
                "abc", "999999", String.valueOf(cust),                  // id: not a number, missing, then good
                "Fixed", "", "sav", "SAVINGS",                           // type: 3 bad, then good
                "2", "0",                                                // cancel
                "9"));
        contains(out, "Invalid number. Please enter a whole number.");
        contains(out, "Customer ID 999999 does not exist. Try again.");
        eq(3, occurrences(out, "Please type Savings or Current."));
        contains(out, "Account created successfully. Account number: ");
        contains(out, "Cancelled. Back to the menu.");
        eq(1, bank.getAccountsOfCustomer(cust).size());
        eq("Savings", bank.getAccountsOfCustomer(cust).get(0).getAccountType());
    }

    @Test
    @Order(65)
    @Tag("console")
    @DisplayName("Console: money prompts re-prompt bad account numbers and amounts; business errors return to menu")
    void consoleMoneyReprompt() throws Exception {
        long acc = fundedAccount("Savings", "100");
        long other = newAccount("Current");
        String out = runApp(lines(
                "4", "not-a-number", "1", String.valueOf(acc),           // account: text, missing, then good
                "abc", "12.345", "-5", "0", "99999999999", "50",         // amount: 5 bad, then 50
                "5", String.valueOf(acc), "1000",                         // insufficient -> back to menu
                "7", String.valueOf(acc), String.valueOf(acc), "0",       // same account re-prompts, 0 cancels
                "7", String.valueOf(acc), String.valueOf(other), "25",    // good transfer
                "6", "1",                                                 // missing account on balance enquiry
                "9"));
        contains(out, "Invalid number. Please enter digits only.");
        contains(out, "Account 1 does not exist. Try again.");
        contains(out, "Invalid amount. Example: 2500.50");
        contains(out, "Amount can have at most 2 decimal places.");
        eq(2, occurrences(out, "Amount must be greater than zero."));
        contains(out, "Amount is too large");
        contains(out, "Deposit successful. New balance: 150.00");
        contains(out, "Error: Insufficient balance in account " + acc);
        contains(out, "Sender and receiver accounts must be different. Try again.");
        contains(out, "Cancelled. Back to the menu.");
        contains(out, "Transfer successful. Sender balance: 125.00");
        contains(out, "Error: Account 1 does not exist.");
        contains(out, "Thank you for using");
        eq(money("125"), bank.checkBalance(acc));
        eq(money("25"), bank.checkBalance(other));
    }

    @Test
    @Order(66)
    @Tag("console")
    @DisplayName("Console: unknown history filter re-prompts")
    void consoleHistoryFilter() throws Exception {
        long acc = fundedAccount("Savings", "100");
        String out = runApp(lines("8", String.valueOf(acc), "LOANS", "withdrawal", "8", String.valueOf(acc), "deposit", "9"));
        contains(out, "Unknown filter. Choose ALL, DEPOSIT, WITHDRAWAL or TRANSFER.");
        contains(out, "No transactions match that filter.");
        contains(out, "Transactions : 1 (deposits 1, withdrawals 0, transfers 0)");
    }

    @Test
    @Order(67)
    @Tag("console")
    @DisplayName("Console: input ending mid-prompt (EOF) exits cleanly")
    void consoleEof() throws Exception {
        String out = runApp("1" + System.lineSeparator() + "Half Typed");
        contains(out, "Input closed. Exiting.");
        out = runApp("");
        contains(out, "Input closed. Exiting.");
    }

    @Test
    @Order(68)
    @Tag("console")
    @DisplayName("Console: database down at start: clear message, no stack trace")
    void consoleDatabaseDown() throws Exception {
        String badUrl = "jdbc:mysql://localhost:1/" + TEST_DB + OPTIONS + "&connectTimeout=2000";
        String out = runApp(lines("9"), appClasspath(), badUrl, null);
        contains(out, "Cannot connect to the database:");
        contains(out, "make sure MySQL is running");
    }

    @Test
    @Order(69)
    @Tag("console")
    @DisplayName("Console: missing db.properties: clear message, no crash")
    void consoleMissingConfig() throws Exception {
        // Classpath without the resources folder, started in an empty folder, and no -D overrides.
        String cp = java.util.Arrays.stream(appClasspath().split(File.pathSeparator))
                .filter(e -> !e.replace('\\', '/').endsWith("resources"))
                .map(BankingSystemTest::withoutDbProperties)
                .collect(Collectors.joining(File.pathSeparator));
        File empty = Files.createTempDirectory("bms-noconfig").toFile();
        List<String> cmd = new ArrayList<>();
        cmd.add(Paths.get(System.getProperty("java.home"), "bin", "java").toString());
        cmd.add("-cp");
        cmd.add(cp);
        cmd.add("com.banking.Main");
        Process p = new ProcessBuilder(cmd).directory(empty).redirectErrorStream(true).start();
        p.getOutputStream().close();
        String out = new String(readAll(p.getInputStream()), StandardCharsets.UTF_8);
        check(p.waitFor(30, TimeUnit.SECONDS), "app did not exit");
        contains(out, "Cannot connect to the database: Could not find db.properties");
        check(!out.contains("Exception in thread"), "crashed:\n" + out);
    }

    private static byte[] readAll(InputStream is) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int r;
        while ((r = is.read(buf)) != -1) {
            out.write(buf, 0, r);
        }
        return out.toByteArray();
    }
}
