package org.hangman;

public class Dialogue {

    private final GameFactory gameFactory;
    private HangmanGame currentGame;
    private DialogueState state;
    private final CommandParser commandParser;
    private final MessageFormatter messageFormatter;

    public Dialogue(
            GameFactory gameFactory,
            CommandParser commandParser,
            MessageFormatter messageFormatter
    ) {
        this.gameFactory = gameFactory;
        this.commandParser = commandParser;
        this.messageFormatter = messageFormatter;
        this.state = DialogueState.CONVERSATION;
    }

    public String start() {
        return messageFormatter.formatWelcomeMessage();
    }

    public synchronized DialogueState getState() {
        return state;
    }

    public synchronized String handleMessage(String message) {
        Command command = commandParser.parse(message);

        if (command == Command.HELP) {
            return messageFormatter.formatHelpMessage();
        }

        if (command == Command.NEW) {
            if (state == DialogueState.CONVERSATION ||
                    state == DialogueState.GAME_OVER) {

                startNewGame();
                return messageFormatter.formatNewGameResponse(createGameState());
            }

            if (state == DialogueState.PLAYING) {
                return messageFormatter.formatNewGameNotAllowedMessage();
            }
        }

        switch (state) {
            case CONVERSATION:
                return handleConversationMessage();

            case PLAYING:
                return handleGameMessage(message);

            case GAME_OVER:
                return handleGameOverMessage();
        }

        throw new IllegalStateException(
                "Неизвестное состояние диалога: " + state
        );
    }

    private UserInput processInput(String input) {
        input = normalizeInput(input);
        InputType type = validateInput(input);

        return new UserInput(input, type);
    }

    private String normalizeInput(String input) {
        return input.toLowerCase();
    }

    private InputType validateInput(String input) {
        if (input.length() == 1 && Character.isLetter(input.charAt(0))) {
            return InputType.LETTER;
        }

        if (input.length() > 1 && input.chars().allMatch(Character::isLetter)) {
            return InputType.WORD;
        }

        return InputType.INVALID;
    }

    private String createGameState() {
        return messageFormatter.formatGameState(
                currentGame.getState(),
                currentGame.getMaskedWord(),
                currentGame.getSecretWord(),
                currentGame.getMistakes(),
                currentGame.getMaxMistakes()
        );
    }

    private void startNewGame() {
        currentGame = gameFactory.createGame();
        state = DialogueState.PLAYING;
    }

    private String handleConversationMessage() {
        return messageFormatter.formatConversationPrompt();
    }

    private String handleGameMessage(String message) {
        UserInput input = processInput(message);

        String response;

        if (input.type() == InputType.INVALID) {
            response = messageFormatter.formatInvalidInputMessage();
        } else {
            GuessResult result;

            if (input.type() == InputType.LETTER) {
                result = currentGame.guessLetter(input.value().charAt(0));
            } else {
                result = currentGame.guessWord(input.value());
            }

            response = messageFormatter.formatGuessResult(result, input.type());

            if (result == GuessResult.WON || result == GuessResult.LOST) {
                state = DialogueState.GAME_OVER;
            }
        }

        return messageFormatter.formatGameResponse(response, createGameState());
    }

    private String handleGameOverMessage() {
        return messageFormatter.formatGameOverMessage();
    }
}
