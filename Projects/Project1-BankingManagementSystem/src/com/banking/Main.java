package com.banking;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

import com.banking.database.DBConnection;
import com.banking.exception.InsufficientBalanceException;
import com.banking.exception.InvalidAccountException;
import com.banking.model.Account;
import com.banking.model.Customer;
import com.banking.model.Transaction;
import com.banking.operations.BankingOperations;
import com.banking.utility.InputUtility;

public class Main {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final BankOperations bank = new BankingOperations();

    public static void main(String[] args) {
        try {
            DBConnection.testConnection();
        } catch (SQLException | RuntimeException e) {
            System.out.println("Cannot connect to the database: " + e.getMessage());
            System.out.println("Check resources/db.properties and make sure MySQL is running and sql/schema.sql was applied.");
            return;
        }

        try {
            boolean running = true;
            while (running) {
                printMenu();
                int choice = InputUtility.readInt("Enter your choice: ");
                running = handle(choice);
            }
        } catch (NoSuchElementException e) {
            System.out.println("\nInput closed. Exiting.");
        }
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("====================================");
        System.out.println("       BANKING MANAGEMENT SYSTEM");
        System.out.println("====================================");
        System.out.println();
        System.out.println("1. Create Customer");
        System.out.println("2. Create Bank Account");
        System.out.println("3. View Customer Details");
        System.out.println("4. Deposit Money");
        System.out.println("5. Withdraw Money");
        System.out.println("6. Check Account Balance");
        System.out.println("7. Transfer Money");
        System.out.println("8. View Transaction History");
        System.out.println("9. Exit");
        System.out.println();
    }

    /** Runs one menu action. Returns false when the user chose Exit. */
    private static boolean handle(int choice) {
        try {
            switch (choice) {
                case 1: createCustomer(); break;
                case 2: createAccount(); break;
                case 3: viewCustomer(); break;
                case 4: deposit(); break;
                case 5: withdraw(); break;
                case 6: checkBalance(); break;
                case 7: transfer(); break;
                case 8: viewHistory(); break;
                case 9:
                    System.out.println("Thank you for using the Banking Management System.");
                    return false;
                default:
                    System.out.println("Invalid choice. Please enter a number from 1 to 9.");
            }
        } catch (Cancelled e) {
            System.out.println("Cancelled. Back to the menu.");
        } catch (InvalidAccountException | InsufficientBalanceException | IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        } catch (NoSuchElementException e) {
            throw e; // console input closed: let main() end the program cleanly
        } catch (RuntimeException e) {
            // Any unexpected problem is reported and the menu keeps running.
            System.out.println("Unexpected error: " + e);
        }
        return true;
    }

    /** Thrown when the user types 0 at a "0 to cancel" prompt. */
    private static final class Cancelled extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    // Each field is checked the moment it is typed; a bad value re-prompts only that field.

    private static void createCustomer() throws SQLException {
        String name = InputUtility.readValid("Customer name: ", BankingOperations::nameError);
        String email;
        while (true) {
            email = InputUtility.readValid("Email: ", BankingOperations::emailError);
            if (!emailTaken(email)) {
                break;
            }
            System.out.println("A customer with this email already exists. Use a different email.");
        }
        String phone = InputUtility.readValid("Phone number: ", BankingOperations::phoneError);
        int id = bank.createCustomer(name, email, phone);
        System.out.println("Customer created successfully. Customer ID: " + id);
    }

    private static boolean emailTaken(String email) throws SQLException {
        try {
            bank.searchCustomer(email);
            return true;
        } catch (InvalidAccountException notFound) {
            return false;
        }
    }

    private static void createAccount() throws SQLException, InvalidAccountException {
        int customerId = readExistingCustomer("Customer ID (0 to cancel): ");
        String type = InputUtility.readValid("Account type (Savings/Current): ",
                t -> BankingOperations.normalizeAccountType(t) == null ? "Please type Savings or Current." : null);
        long accountNumber = bank.createAccount(customerId, type);
        System.out.println("Account created successfully. Account number: " + accountNumber);
    }

    /** Asks until an existing customer ID is typed; 0 cancels. */
    private static int readExistingCustomer(String prompt) throws SQLException {
        while (true) {
            int id = InputUtility.readInt(prompt);
            if (id == 0) {
                throw new Cancelled();
            }
            try {
                bank.searchCustomer(id);
                return id;
            } catch (InvalidAccountException e) {
                System.out.println(e.getMessage() + " Try again.");
            }
        }
    }

    /** Asks until an existing account number is typed; 0 cancels. */
    private static long readExistingAccount(String prompt) throws SQLException {
        while (true) {
            long number = InputUtility.readLong(prompt);
            if (number == 0) {
                throw new Cancelled();
            }
            try {
                bank.searchAccount(number);
                return number;
            } catch (InvalidAccountException e) {
                System.out.println(e.getMessage() + " Try again.");
            }
        }
    }

    private static void viewCustomer() throws SQLException, InvalidAccountException {
        String key = InputUtility.readNonEmpty("Customer ID or email: ");
        Customer customer;
        if (key.matches("\\d+")) {
            if (key.length() > 9) {
                throw new InvalidAccountException("Customer ID " + key + " does not exist.");
            }
            customer = bank.searchCustomer(Integer.parseInt(key));   // overload: search by ID
        } else if (key.contains("@")) {
            customer = bank.searchCustomer(key);                     // overload: search by email
        } else {
            throw new IllegalArgumentException("Enter a numeric customer ID or an email address.");
        }
        System.out.println();
        System.out.println(customer);
        List<Account> accounts = bank.getAccountsOfCustomer(customer.getCustomerId());
        if (accounts.isEmpty()) {
            System.out.println("\nNo accounts yet.");
        } else {
            System.out.println("\nAccounts:");
            for (Account a : accounts) {
                System.out.println("----------------------------");
                System.out.println(a);
            }
        }
    }

    private static void deposit() throws SQLException, InvalidAccountException {
        long account = readExistingAccount("Account number (0 to cancel): ");
        BigDecimal amount = InputUtility.readAmount("Deposit amount: ");
        bank.deposit(account, amount);
        System.out.println("Deposit successful. New balance: " + bank.checkBalance(account));
    }

    private static void withdraw() throws SQLException, InvalidAccountException, InsufficientBalanceException {
        long account = readExistingAccount("Account number (0 to cancel): ");
        BigDecimal amount = InputUtility.readAmount("Withdrawal amount: ");
        bank.withdraw(account, amount);
        System.out.println("Withdrawal successful. New balance: " + bank.checkBalance(account));
    }

    private static void checkBalance() throws SQLException, InvalidAccountException {
        long accountNumber = InputUtility.readLong("Account number: ");
        Account account = bank.searchAccount(accountNumber);
        System.out.println();
        System.out.println(account);
    }

    private static void transfer() throws SQLException, InvalidAccountException, InsufficientBalanceException {
        long from = readExistingAccount("Sender account number (0 to cancel): ");
        long to;
        while (true) {
            to = readExistingAccount("Receiver account number (0 to cancel): ");
            if (to != from) {
                break;
            }
            System.out.println("Sender and receiver accounts must be different. Try again.");
        }
        BigDecimal amount = InputUtility.readAmount("Transfer amount: ");
        bank.transfer(from, to, amount);
        System.out.println("Transfer successful. Sender balance: " + bank.checkBalance(from));
    }

    private static void viewHistory() throws SQLException, InvalidAccountException {
        long accountNumber = InputUtility.readLong("Account number: ");
        List<Transaction> all = bank.getTransactionHistory(accountNumber);
        if (all.isEmpty()) {
            System.out.println("No transactions found for this account.");
            return;
        }

        String filter;
        while (true) {
            filter = InputUtility.readLine("Filter (ALL / DEPOSIT / WITHDRAWAL / TRANSFER) [ALL]: ").toUpperCase();
            if (filter.isEmpty() || filter.equals("ALL") || filter.equals(Transaction.DEPOSIT)
                    || filter.equals(Transaction.WITHDRAWAL) || filter.equals(Transaction.TRANSFER)) {
                break;
            }
            System.out.println("Unknown filter. Choose ALL, DEPOSIT, WITHDRAWAL or TRANSFER.");
        }
        final String type = filter;
        // Lambda: filter transactions by type
        List<Transaction> shown = all.stream()
                .filter(t -> type.isEmpty() || "ALL".equals(type) || t.getTransactionType().equals(type))
                .collect(Collectors.toList());

        if (shown.isEmpty()) {
            System.out.println("No transactions match that filter.");
            return;
        }

        System.out.println();
        System.out.printf("%-20s %-18s %14s  %s%n", "Date", "Type", "Amount", "Reference");
        System.out.println("-------------------------------------------------------------------------");
        for (Transaction t : shown) {
            System.out.printf("%-20s %-18s %14s  %s%n",
                    t.getTransactionDate().format(DATE_FORMAT),
                    t.getDisplayType(),
                    t.getAbsoluteAmount().toPlainString(),
                    t.getTransactionReference() == null ? "-" : t.getTransactionReference());
        }

        printSummary(shown);
    }

    /** Stream API: totals for the transactions currently shown. */
    private static void printSummary(List<Transaction> list) {
        BigDecimal credits = list.stream()
                .filter(t -> !t.isDebit())
                .map(Transaction::getAbsoluteAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal debits = list.stream()
                .filter(Transaction::isDebit)
                .map(Transaction::getAbsoluteAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long deposits = list.stream().filter(t -> Transaction.DEPOSIT.equals(t.getTransactionType())).count();
        long withdrawals = list.stream().filter(t -> Transaction.WITHDRAWAL.equals(t.getTransactionType())).count();
        long transfers = list.stream().filter(t -> Transaction.TRANSFER.equals(t.getTransactionType())).count();

        System.out.println("-------------------------------------------------------------------------");
        System.out.println("Transactions : " + list.size()
                + " (deposits " + deposits + ", withdrawals " + withdrawals + ", transfers " + transfers + ")");
        System.out.println("Total in     : " + credits);
        System.out.println("Total out    : " + debits);
    }
}
