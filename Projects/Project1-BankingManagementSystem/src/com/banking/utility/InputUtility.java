package com.banking.utility;

import java.math.BigDecimal;
import java.util.Scanner;

/** Console input helpers. Every method re-prompts on malformed input instead of throwing. */
public final class InputUtility {

    private static final Scanner SCANNER = new Scanner(System.in);

    private InputUtility() {
    }

    public static String readLine(String prompt) {
        System.out.print(prompt);
        return SCANNER.nextLine().trim();
    }

    public static String readNonEmpty(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println("Input cannot be empty. Try again.");
        }
    }

    public static int readInt(String prompt) {
        while (true) {
            String value = readLine(prompt);
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                System.out.println("Invalid number. Please enter a whole number.");
            }
        }
    }

    public static long readLong(String prompt) {
        while (true) {
            String value = readLine(prompt);
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException e) {
                System.out.println("Invalid number. Please enter digits only.");
            }
        }
    }

    /** Reads a money amount with at most 2 decimal places. Sign checks are left to the business layer. */
    public static BigDecimal readAmount(String prompt) {
        while (true) {
            String value = readLine(prompt);
            try {
                BigDecimal amount = new BigDecimal(value);
                if (amount.stripTrailingZeros().scale() > 2) {
                    System.out.println("Amount can have at most 2 decimal places.");
                    continue;
                }
                return amount;
            } catch (NumberFormatException e) {
                System.out.println("Invalid amount. Example: 2500.50");
            }
        }
    }
}
