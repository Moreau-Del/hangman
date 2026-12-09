package org.hangman;

import java.util.Scanner;
import java.io.PrintStream;

public class Console {
    private final Scanner scanner;
    private final PrintStream output;
    private final DialogueManager dialogueManager;

    public Console(DialogueManager dialogueManager) {
        this(dialogueManager, new Scanner(System.in), System.out);
    }

    public Console(DialogueManager dialogueManager,
                   Scanner scanner,
                   PrintStream output) {
        this.dialogueManager = dialogueManager;
        this.scanner = scanner;
        this.output = output;
    }

    private String readInput() {
        if (!scanner.hasNextLine()) {
            return null;
        }

        return scanner.nextLine();
    }

    public void start() {
        Dialogue dialogue = dialogueManager.getDialogue("console");

        output.println(dialogue.start());

        while (true) {
            String input = readInput();

            if (input == null || input.equalsIgnoreCase("\\exit")) {
                output.println("Работа консоли завершена.");
                break;
            }

            String response = dialogue.handleMessage(input);
            output.println(response);
        }
    }
}