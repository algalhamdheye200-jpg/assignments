package com.banking.utility;

import java.math.BigDecimal;
import java.util.Scanner;
import java.util.function.Function;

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

    /**
     * Reads a line and checks it with the given validator (a lambda that returns an error message,
     * or null when the value is fine). Re-prompts until the value is valid. Returns the trimmed value.
     */
    public static String readValid(String prompt, Function<String, String> validator) {
        while (true) {
            String value = readLine(prompt);
            String error = validator.apply(value);
            if (error == null) {
                return value;
            }
            System.out.println(error);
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

    private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999.99");

    /** Reads a money amount: greater than zero, at most 2 decimal places, at most 9,999,999,999.99. */
    public static BigDecimal readAmount(String prompt) {
        while (true) {
            String value = readLine(prompt);
            try {
                BigDecimal amount = new BigDecimal(value);
                if (amount.signum() <= 0) {
                    System.out.println("Amount must be greater than zero.");
                    continue;
                }
                if (amount.compareTo(MAX_AMOUNT) > 0) {
                    System.out.println("Amount is too large (max 9999999999.99).");
                    continue;
                }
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
