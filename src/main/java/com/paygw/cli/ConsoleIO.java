package com.paygw.cli;

import java.io.PrintStream;
import java.util.Scanner;

/** Small helper for reading user input safely. Invalid input never crashes the program. */
final class ConsoleIO {

    private final Scanner in;
    private final PrintStream out;

    ConsoleIO(Scanner in, PrintStream out) {
        this.in = in;
        this.out = out;
    }

    PrintStream out() {
        return out;
    }

    /** Returns the trimmed line, or null if the input stream is closed. */
    String ask(String prompt) {
        out.print(prompt);
        out.flush();
        if (!in.hasNextLine()) {
            return null;
        }
        return in.nextLine().trim();
    }

    /** Asks until the user enters a number between min and max. Returns -1 if input is closed. */
    int askInt(String prompt, int min, int max) {
        while (true) {
            String line = ask(prompt);
            if (line == null) {
                return -1;
            }
            try {
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // fall through to the error message
            }
            out.println("Please enter a number between " + min + " and " + max + ".");
        }
    }
}
