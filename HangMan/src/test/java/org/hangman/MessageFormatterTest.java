package org.hangman;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class MessageFormatterTest {
    private final MessageFormatter messageFormatter =
            new MessageFormatter();

    // ===== результаты ходов =====

    // неверная буква
    @Test
    void formatIncorrectLetterResult() {
        String result = messageFormatter.formatGuessResult(
                GuessResult.INCORRECT,
                InputType.LETTER
        );

        assertEquals("Неверная буква.", result);
    }

    // верная буква
    @Test
    void formatCorrectResult() {
        String result = messageFormatter.formatGuessResult(
                GuessResult.CORRECT,
                InputType.LETTER
        );

        assertEquals("Правильная буква!", result);
    }

    // неверное слово
    @Test
    void formatIncorrectWordResult() {
        String result = messageFormatter.formatGuessResult(
                GuessResult.INCORRECT,
                InputType.WORD
        );

        assertEquals("Неверное слово.", result);
    }

    // использованная буква
    @Test
    void formatAlreadyUsedResult() {
        String result = messageFormatter.formatGuessResult(
                GuessResult.ALREADY_USED,
                InputType.LETTER
        );

        assertEquals("Эта буква уже использовалась.", result);
    }

    // победа
    @Test
    void formatWonResult() {
        String result = messageFormatter.formatGuessResult(
                GuessResult.WON,
                InputType.WORD
        );

        assertEquals("Поздравляем! Вы победили!", result);
    }

    // поражение
    @Test
    void formatLostResult() {
        String result = messageFormatter.formatGuessResult(
                GuessResult.LOST,
                InputType.WORD
        );

        assertEquals("Вы проиграли.", result);
    }

    // ===== состояние игры =====

    // продолжающаяся игра
    @Test
    void formatPlayingGameState() {
        String result = messageFormatter.formatGameState(
                GameState.IN_PROGRESS,
                "_ о _",
                "кот",
                2,
                6
        );

        assertEquals(
                "Слово: _ о _\nОшибки: 2/6",
                result
        );
    }

    // поражение с заданным лимитом
    @Test
    void formatLostGameStateWithCustomMaxMistakes() {
        String result = messageFormatter.formatGameState(
                GameState.LOST,
                "_ о _",
                "кот",
                3,
                3
        );

        assertEquals(
                "Загаданное слово: кот\nОшибки: 3/3",
                result
        );
    }

    // ===== отдельные сообщения =====

    @Test
    void formatWelcomeMessage() {
        String result = messageFormatter.formatWelcomeMessage();

        assertEquals(
                "Добро пожаловать в игру «Виселица»!" +
                        "\nВведите \\new, чтобы начать новую игру." +
                        "\nВведите \\help для получения справки.",
                result
        );
    }

    @Test
    void formatHelpMessage() {
        String result = messageFormatter.formatHelpMessage();

        assertEquals(
                "Доступные команды:\n" +
                        "\\help — показать справку.\n" +
                        "\n" +
                        "Введите одну букву, чтобы угадать её,\n" +
                        "или введите слово целиком.\n",
                result
        );
    }

    @Test
    void formatNewGamePrompt() {
        String result = messageFormatter.formatNewGamePrompt();

        assertEquals("Введите букву или слово:\n", result);
    }

    @Test
    void formatNewGameNotAllowedMessage() {
        String result = messageFormatter.formatNewGameNotAllowedMessage();

        assertEquals(
                "Завершите текущую игру, чтобы начать новую.",
                result
        );
    }

    @Test
    void formatConversationPrompt() {
        String result = messageFormatter.formatConversationPrompt();

        assertEquals(
                "Введите \\new, чтобы начать новую игру.",
                result
        );
    }

    @Test
    void formatInvalidInputMessage() {
        String result = messageFormatter.formatInvalidInputMessage();

        assertEquals(
                "Некорректный ввод. Введите букву или слово.",
                result
        );
    }

    @Test
    void formatGameOverMessage() {
        String result = messageFormatter.formatGameOverMessage();

        assertEquals(
                "Игра завершена. Введите \\new, чтобы начать новую игру.",
                result
        );
    }

    // ===== составные сообщения =====

    @Test
    void formatNewGameResponse() {
        String gameState = "Слово: к о т\nОшибки: 0/6";

        String result = messageFormatter.formatNewGameResponse(gameState);

        assertEquals(
                "Слово: к о т\nОшибки: 0/6\nВведите букву или слово:\n",
                result
        );
    }

    @Test
    void formatGameResponse() {
        String response = "Правильная буква!";
        String gameState = "Слово: к о т\nОшибки: 0/6";

        String result = messageFormatter.formatGameResponse(response, gameState);

        assertEquals(
                "Правильная буква!\n" +
                        "Слово: к о т\n" +
                        "Ошибки: 0/6\n" +
                        "Введите букву или слово:\n",
                result
        );
    }
}
