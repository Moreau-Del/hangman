package org.hangman;

public class MessageFormatter {

    public String formatWelcomeMessage() {
        return "Добро пожаловать в игру «Виселица»!" +
                "\nВведите \\new, чтобы начать новую игру." +
                "\nВведите \\help для получения справки.";
    }

    public String formatHelpMessage() {
        return """
                Доступные команды:
                \\help — показать справку.

                Введите одну букву, чтобы угадать её,
                или введите слово целиком.
                """;
    }

    public String formatGuessResult(GuessResult result, InputType type) {
        return switch (result) {
            case CORRECT -> "Правильная буква!";

            case INCORRECT -> type == InputType.LETTER
                    ? "Неверная буква."
                    : "Неверное слово.";

            case ALREADY_USED -> "Эта буква уже использовалась.";

            case WON -> "Поздравляем! Вы победили!";

            case LOST -> "Вы проиграли.";
        };
    }

    public String formatGameState(
            GameState state,
            String maskedWord,
            String secretWord,
            int mistakes,
            int maxMistakes
    ) {
        if (state == GameState.LOST) {
            return "Загаданное слово: " + secretWord +
                    "\nОшибки: " + mistakes + "/" + maxMistakes;
        }

        return "Слово: " + maskedWord +
                "\nОшибки: " + mistakes + "/" + maxMistakes;
    }

    public String formatNewGamePrompt() {
        return "Введите букву или слово:\n";
    }

    public String formatNewGameNotAllowedMessage() {
        return "Завершите текущую игру, чтобы начать новую.";
    }

    public String formatConversationPrompt() {
        return "Введите \\new, чтобы начать новую игру.";
    }

    public String formatInvalidInputMessage() {
        return "Некорректный ввод. Введите букву или слово.";
    }

    public String formatGameOverMessage() {
        return "Игра завершена. Введите \\new, чтобы начать новую игру.";
    }

    public String formatNewGameResponse(String gameState) {
        return gameState + "\n" + formatNewGamePrompt();
    }

    public String formatGameResponse(String response, String gameState) {
        return response + "\n" + gameState + "\n" + formatNewGamePrompt();
    }
}
