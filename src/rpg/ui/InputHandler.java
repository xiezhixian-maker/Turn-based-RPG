package rpg.ui;

import java.io.InputStream;
import java.util.Scanner;

/**
 * Reads console input with validation. Every read returns {@code null} when standard
 * input is closed, which lets the game shut down cleanly when input is piped.
 */
public class InputHandler {

    private final Scanner scanner;

    public InputHandler(InputStream in) {
        this.scanner = new Scanner(in, "UTF-8");
    }

    /** @return the trimmed line, or null at end of input */
    public String readLine(String prompt) {
        if (!scanner.hasNextLine()) {
            System.out.println();
            return null;
        }
        System.out.print(prompt);
        System.out.flush();
        return scanner.nextLine().trim();
    }

    /**
     * Reads an integer in [min, max]. Gives the user three attempts, then returns
     * null so the caller can abandon the menu instead of looping forever.
     */
    public Integer readInt(String prompt, int min, int max) {
        for (int attempt = 0; attempt < 3; attempt++) {
            String line = readLine(prompt);
            if (line == null) {
                return null;
            }
            if (line.isEmpty()) {
                continue;
            }
            try {
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // fall through to the hint below
            }
            System.out.println("Please enter a number from " + min + " to " + max + ".");
        }
        return null;
    }

    public void close() {
        scanner.close();
    }
}
