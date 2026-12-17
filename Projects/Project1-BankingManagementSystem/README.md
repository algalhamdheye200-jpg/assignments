# Project 1: Banking Management System

Core Java 8 + JDBC + MySQL console application. No MVC, no Spring, no web layer.

Bank employees use a console menu to create customers and accounts, deposit, withdraw, check balances,
transfer money between accounts and view transaction history.

```
====================================
       BANKING MANAGEMENT SYSTEM
====================================

1. Create Customer
2. Create Bank Account
3. View Customer Details
4. Deposit Money
5. Withdraw Money
6. Check Account Balance
7. Transfer Money
8. View Transaction History
9. Exit

Enter your choice:
```

## Project structure

```
Project1-BankingManagementSystem/
├── src/com/banking/
│   ├── Main.java                     menu loop and console workflow
│   ├── BankOperations.java           interface: every supported operation
│   ├── model/                        Customer, Account (abstract), SavingsAccount, CurrentAccount, Transaction
│   ├── operations/BankingOperations.java   validation, business rules, JDBC
│   ├── database/DBConnection.java    MySQL connections from db.properties
│   ├── exception/                    InvalidAccountException, InsufficientBalanceException
│   └── utility/                      InputUtility (safe console input), AccountNumberGenerator
├── test/com/banking/BankingSystemTest.java   69 edge-case tests
├── resources/db.properties
├── sql/schema.sql
├── run.ps1 / run-tests.ps1 / run-tests.sh
└── pom.xml
```

## Setup

1. Create the database and tables:

       mysql -u root -p < sql/schema.sql

2. Put your MySQL user and password in `resources/db.properties`.

3. Run the application (JDK 8 or newer):

   - Windows: `.\run.ps1` (downloads the MySQL driver into `lib/` on first run, compiles, starts)
   - Maven: `mvn compile exec:java`
   - By hand:

         javac -d out $(find src -name "*.java")
         java -cp "out:resources:mysql-connector-j-8.0.33.jar" com.banking.Main

     On Windows use `;` instead of `:` in the classpath.

MySQL in Docker, if you don't have it installed:

    docker run -d --name banking-mysql -e MYSQL_ROOT_PASSWORD=root -p 3306:3306 -v "<project>/sql:/docker-entrypoint-initdb.d" mysql:8.0

## Tests

    .\run-tests.ps1                       # Windows
    ./run-tests.sh                        # macOS / Linux
    .\run-tests.ps1 -User root -Password secret -Server jdbc:mysql://localhost:3306

The suite is **JUnit 5** (`test/com/banking/BankingSystemTest.java`): 69 `@Test` methods using `assertEquals`,
`assertThrows` and `assertTrue`, each with a `@DisplayName` and a `@Tag` for its area. The scripts download the
JUnit console runner (`junit-platform-console-standalone-1.10.2.jar`) into `lib/` the first time. Other ways to run it:

- **VS Code:** open the project folder; with the Java extension pack installed, the tests appear in the Testing panel (beaker icon).
- **Maven:** `mvn test` (`pom.xml` declares `junit-jupiter` 5.10.2 and the Surefire plugin).

The suite needs MySQL running (root/root on `localhost:3306` by default). It creates its own database,
`banking_test_db`, from `sql/schema.sql`, so data in `banking_db` is never touched.

| Area | Tests | What is covered |
|---|---|---|
| Customers | 17 | duplicate email (also with different case and spaces), names like `123`, `1abc`, `@#$` rejected while `O'Brien`, `Jean-Luc`, `José` are accepted, 25 malformed emails (`123`, `@`, `.com`, `a..b@x.com`, `a@x..com`, ...), bad and good phone formats, SQL-injection text stored as data, search by ID and by email |
| Accounts | 7 | Savings/Current start at 0.00, type case-insensitive, unknown/blank/null type, missing customer (also 0 and negative IDs), 100 numbers all unique |
| Deposit | 8 | zero, negative, null, more than 2 decimals, `100.500` accepted, missing account, amount over DECIMAL(12,2), balance overflow, custom and too-long reference, no row left by a failed deposit |
| Withdrawal | 7 | exact balance, more than balance, empty account, zero/negative, missing account, Savings 50,000 limit vs Current |
| Transfer | 11 | same account, missing sender, missing receiver, insufficient funds, full balance, bad amounts, receiver overflow, reverse lock order, **forced failure mid-transfer rolls everything back**, money conserved across 60 transfers |
| History | 5 | missing account, empty history, newest first, DEBIT/CREDIT on each side, lambda filter and stream totals |
| Concurrency | 3 | 10 parallel withdrawals never overdraw, 40 opposite transfers don't deadlock, 50 parallel deposits lose nothing |
| Models | 2 | `Account.of` factory and limits, Transaction helpers |
| Console (Main) | 9 | full menu session, bad menu input (letters, blank, 0, 10, -1, huge), Create Customer re-prompting each bad field, Create Account re-prompting bad IDs and types, `0` to cancel, bad account numbers and amounts re-prompting, unknown history filter, input ending mid-prompt, database down, missing `db.properties` |

The rollback test adds a MySQL trigger that fails the receiver's credit row, which is the last of the four
writes in a transfer. It then checks that both balances and the sender's debit row were undone.

## Console input: every field is checked as it is typed

A bad value re-prompts only that field, with a message saying what is wrong. Nothing is lost and you are
not sent back to the menu.

```
Customer name: 123
Name must start with a letter and use only letters, spaces, . ' or -
Customer name: Aisha Khan
Email: 123
Email address is not valid. Example: name@example.com
Email: aisha@example.com
A customer with this email already exists. Use a different email.
Email: aisha.khan@example.com
Phone number: 12
Phone must be 7 to 14 digits (optional leading +), no spaces or dashes.
Phone number: 9876543210
Customer created successfully. Customer ID: 7
```

| Prompt | Rejected and re-prompted |
|---|---|
| Menu choice | letters, blank, `4.5`, numbers too big for an int; `0`, `10`, `-1` say "Invalid choice" |
| Customer name | blank, longer than 100, not starting with a letter (`123`, `1abc`, `-Ann`), symbols (`@#$`, `_`) |
| Email | blank, `123`, `@`, `.com`, `a@b`, double dots, leading/trailing dot, bad domain, already registered |
| Phone | fewer than 7 or more than 14 digits, letters, spaces or dashes |
| Customer ID | not a number, customer doesn't exist (`0` cancels) |
| Account type | anything except Savings / Current, any capitalisation |
| Account number | not a number, account doesn't exist, transfer receiver same as sender (`0` cancels) |
| Amount | not a number, zero, negative, more than 2 decimals, above 9,999,999,999.99 |
| History filter | anything except ALL / DEPOSIT / WITHDRAWAL / TRANSFER |

The same rules are checked again inside `BankingOperations`, so code that skips the console still can't
store bad data.

## Business rules and how they are enforced

| Rule | Enforcement |
|---|---|
| Customer email is unique | `UNIQUE` column; email trimmed and lower-cased before saving |
| Account number is unique | Primary key; on a clash a new number is generated (up to 5 tries) |
| Account only for an existing customer | Checked before insert, plus the foreign key |
| Deposit / withdrawal amount above zero | `validateAmount()`: above 0, at most 2 decimals, at most 9,999,999,999.99 |
| Withdrawal within the balance | `InsufficientBalanceException`; balance read under a row lock |
| No transfer to the same account; both must exist | Same-account check, then `InvalidAccountException` |
| Transfer is atomic | One connection, auto-commit off, `commit()` or `rollback()` |
| History for every successful operation | A transaction row is written inside the same database transaction |
| Bad menu choices and malformed input | `InputUtility` re-prompts; the menu loop catches every error and keeps running |

## Design notes

- **Transactions.** Deposit, withdrawal and transfer each use one connection with auto-commit off, `commit()` on success and `rollback()` on any failure. If the rollback itself fails, the original error is kept and the rollback error is attached to it.
- **Locking.** Account rows are read with `SELECT ... FOR UPDATE`. Transfers lock the lower account number first, so two opposite transfers cannot deadlock.
- **Double entry.** A transfer inserts two `transactions` rows with the same `transaction_reference`: the sender row has a negative amount (debit), the receiver row a positive one (credit). History shows them as TRANSFER (DEBIT) and TRANSFER (CREDIT).
- **Money.** `BigDecimal` everywhere, never `double`. Amounts are normalised to 2 decimals, and a deposit or transfer that would push a balance past `DECIMAL(12,2)` is refused with a clear message.
- **Inheritance and polymorphism.** `SavingsAccount` and `CurrentAccount` override `getWithdrawalLimit()` (50,000 and 200,000 per withdrawal); `withdraw()` calls it without checking the type.
- **Overloading.** `deposit(acc, amt)` / `deposit(acc, amt, ref)` and `searchCustomer(int)` / `searchCustomer(String)`. Menu option 3 accepts an ID or an email.
- **Lambdas and streams.** History filter by type, and totals: money in, money out, counts by type.
- **Configuration.** `db.properties` is read from the classpath, `resources/` or the current folder. `-Ddb.url`, `-Ddb.user` and `-Ddb.password` override it; the tests use this to point at `banking_test_db`. A missing file gives a clear message instead of a crash.
- `CallableStatement` is optional in the brief and is not used.
