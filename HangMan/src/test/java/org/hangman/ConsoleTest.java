package org.hangman;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream; // имитирует ввод пользователя
import java.io.ByteArrayOutputStream; // перехватывает вывод консоли;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

class ConsoleTest {
    private DialogueManager dialogueManager;

    @BeforeEach
    void setUp() {
        GameFactory gameFactory = new GameFactory(new WordRepository());

        dialogueManager = new DialogueManager(
                gameFactory,
                new CommandParser(),
                new MessageFormatter()
        );
    }

    // получение диалога по ID
    @Test
    void consoleGetsDialogueFromManager() {
        WordRepository repository = new WordRepository();
        GameFactory gameFactory = new GameFactory(repository);

        DialogueManager manager = new DialogueManager(
                gameFactory,
                new CommandParser(),
                new MessageFormatter()
        );

        ByteArrayInputStream input =
                new ByteArrayInputStream(new byte[0]);

        ByteArrayOutputStream output = new ByteArrayOutputStream();

        Console console = new Console(
                manager,
                new Scanner(input),
                new PrintStream(output)
        );

        assertDoesNotThrow(console::start);

        assertNotNull(manager.getDialogue("console"));
    }

    // Передача \new и изменение состояния диалога
    @Test
    void consolePassesMessageToDialogue() {
        WordRepository repository = new WordRepository();
        GameFactory gameFactory = new GameFactory(repository);
        CommandParser commandParser = new CommandParser();
        MessageFormatter messageFormatter = new MessageFormatter();

        DialogueManager manager =
                new DialogueManager(gameFactory, commandParser, messageFormatter);

        ByteArrayInputStream input =
                new ByteArrayInputStream("\\new\n".getBytes(StandardCharsets.UTF_8));

        ByteArrayOutputStream output = new ByteArrayOutputStream();

        Console console = new Console(
                manager,
                new Scanner(input),
                new PrintStream(output)
        );

        assertDoesNotThrow(console::start);

        assertEquals(
                DialogueState.PLAYING,
                manager.getDialogue("console").getState()
        );
    }

    // Вывод ответа на \help
    @Test
    void consolePrintsDialogueResponse() {
        WordRepository repository = new WordRepository();
        GameFactory gameFactory = new GameFactory(repository);
        CommandParser commandParser = new CommandParser();
        MessageFormatter messageFormatter = new MessageFormatter();

        DialogueManager manager =
                new DialogueManager(gameFactory, commandParser, messageFormatter);

        ByteArrayInputStream input =
                new ByteArrayInputStream("\\help\n".getBytes(StandardCharsets.UTF_8));

        ByteArrayOutputStream output = new ByteArrayOutputStream();

        Console console = new Console(
                manager,
                new Scanner(input),
                new PrintStream(output)
        );

        assertDoesNotThrow(console::start);

        assertTrue(output.toString().contains("Доступные команды:"));
    }

    @Test
    void exitCommandStopsConsole() {
        Scanner scanner = new Scanner("\\exit\n\\new\n");
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        Console console = new Console(
                dialogueManager,
                scanner,
                new PrintStream(output)
        );

        console.start();

        assertTrue(output.toString().contains("Работа консоли завершена."));
        assertFalse(output.toString().contains("Введите букву или слово:"));
    }

    @Test
    void endOfInputStopsConsole() {
        Scanner scanner = new Scanner("");
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        Console console = new Console(
                dialogueManager,
                scanner,
                new PrintStream(output)
        );

        assertDoesNotThrow(console::start);

        assertTrue(output.toString().contains("Работа консоли завершена."));
    }
}
