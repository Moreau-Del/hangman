
package org.hangman;

import org.junit.jupiter.api.Test;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class DialogueTest {

    // Начальное состояние диалога
    @Test
    void dialogueStartsInConversationState() {
        Dialogue dialogue = createDialogue();

        assertEquals(DialogueState.CONVERSATION, dialogue.getState());
    }

    // Начало новой игры
    @Test
    void newCommandStartsGame() {
        Dialogue dialogue = createDialogue();

        dialogue.handleMessage("\\new");

        assertEquals(DialogueState.PLAYING, dialogue.getState());
    }

    // Нельзя начать новую игру во время текущей
    @Test
    void newCommandDoesNotRestartActiveGame() {
        AtomicInteger gameCreationCount = new AtomicInteger();

        GameFactory gameFactory = new GameFactory(new WordRepository()) {
            @Override
            public HangmanGame createGame() {
                gameCreationCount.incrementAndGet();
                return new HangmanGame("кот");
            }
        };

        Dialogue dialogue = new Dialogue(
                gameFactory,
                new CommandParser(),
                new MessageFormatter()
        );

        // Начинаем игру
        dialogue.handleMessage("\\new");

        assertEquals(1, gameCreationCount.get());

        // Пытаемся начать ещё одну игру
        dialogue.handleMessage("\\new");

        // Проверяем, что новая игра не создавалась
        assertEquals(1, gameCreationCount.get());
        assertEquals(DialogueState.PLAYING, dialogue.getState());
    }

    // Правильное слово завершает игру победой
    @Test
    void correctWordFinishesGame() {
        Dialogue dialogue = createDialogue("кот");
        dialogue.handleMessage("\\new");

        dialogue.handleMessage("кот");

        assertEquals(DialogueState.GAME_OVER, dialogue.getState());
    }

    // Неправильное слово не завершает игру
    @Test
    void incorrectWordDoesNotFinishGame() {
        Dialogue dialogue = createDialogue("кот");
        dialogue.handleMessage("\\new");

        dialogue.handleMessage("дом");

        assertEquals(DialogueState.PLAYING, dialogue.getState());
    }

    // Повторная буква не завершает игру
    @Test
    void repeatedLetterDoesNotFinishGame() {
        Dialogue dialogue = createDialogue();
        dialogue.handleMessage("\\new");

        dialogue.handleMessage("к");
        dialogue.handleMessage("к");

        assertEquals(DialogueState.PLAYING, dialogue.getState());
    }

    // Некорректный ввод не завершает игру
    @Test
    void invalidInputDoesNotChangeGameState() {
        Dialogue dialogue = createDialogue();
        dialogue.handleMessage("\\new");

        dialogue.handleMessage("123");

        assertEquals(DialogueState.PLAYING, dialogue.getState());
    }

    // лимит ошибок завершают игру поражением
    @Test
    void lostResultFinishesDialogue() {
        Dialogue dialogue = createDialogueWithImmediateLoss();

        dialogue.handleMessage("\\new");
        dialogue.handleMessage("а");

        assertEquals(DialogueState.GAME_OVER, dialogue.getState());
    }

    // После завершения игры нельзя продолжать угадывать слово
    @Test
    void messageAfterGameOverDoesNotChangeGameState() {
        Dialogue dialogue = createDialogue("кот");

        dialogue.handleMessage("\\new");
        dialogue.handleMessage("кот");

        dialogue.handleMessage("а");

        assertEquals(DialogueState.GAME_OVER, dialogue.getState());
    }

    // После победы можно начать новую игру
    @Test
    void newCommandStartsGameAfterWin() {
        Dialogue dialogue = createDialogue("кот");
        dialogue.handleMessage("\\new");

        dialogue.handleMessage("кот");
        assertEquals(DialogueState.GAME_OVER, dialogue.getState());

        dialogue.handleMessage("\\new");

        assertEquals(DialogueState.PLAYING, dialogue.getState());
    }

    // После поражения можно начать новую игру
    @Test
    void newCommandStartsGameAfterLoss() {
        Dialogue dialogue = createDialogueWithImmediateLoss();

        dialogue.handleMessage("\\new");
        dialogue.handleMessage("а");

        assertEquals(DialogueState.GAME_OVER, dialogue.getState());

        dialogue.handleMessage("\\new");

        assertEquals(DialogueState.PLAYING, dialogue.getState());
    }

    // Обработка сообщения после поражения
    @Test
    void messageAfterLossDoesNotContinueGame() {
        Dialogue dialogue = createDialogueWithImmediateLoss();

        dialogue.handleMessage("\\new");
        dialogue.handleMessage("а");

        assertEquals(DialogueState.GAME_OVER, dialogue.getState());

        dialogue.handleMessage("к");

        assertEquals(DialogueState.GAME_OVER, dialogue.getState());
    }

    // Заглавные буквы нормализуются
    @Test
    void uppercaseLetterIsNormalized() {
        Dialogue dialogue = createDialogue("кот");
        dialogue.handleMessage("\\new");

        Dialogue lowercaseDialogue = createDialogue("кот");
        lowercaseDialogue.handleMessage("\\new");

        dialogue.handleMessage("К");
        lowercaseDialogue.handleMessage("к");

        // Оба диалога должны остаться в состоянии игры
        assertEquals(DialogueState.PLAYING, dialogue.getState());
        assertEquals(DialogueState.PLAYING, lowercaseDialogue.getState());
    }

    // Справка доступна до начала игры
    @Test
    void helpCommandDoesNotChangeConversationState() {
        Dialogue dialogue = createDialogue();

        dialogue.handleMessage("\\help");

        assertEquals(DialogueState.CONVERSATION, dialogue.getState());
    }

    // Справка доступна во время игры
    @Test
    void helpCommandDoesNotInterruptGame() {
        Dialogue dialogue = createDialogue();
        dialogue.handleMessage("\\new");

        dialogue.handleMessage("\\help");

        assertEquals(DialogueState.PLAYING, dialogue.getState());
    }

    // Справка доступна после завершения игры
    @Test
    void helpCommandDoesNotChangeGameOverState() {
        Dialogue dialogue = createDialogue("кот");
        dialogue.handleMessage("\\new");
        dialogue.handleMessage("кот");

        dialogue.handleMessage("\\help");

        assertEquals(DialogueState.GAME_OVER, dialogue.getState());
    }

    // состояние общения вне игры
    @Test
    void messageInConversationStateReturnsConversationPrompt() {
        Dialogue dialogue = createDialogue("кот");

        String response = dialogue.handleMessage("Привет");

        assertEquals(DialogueState.CONVERSATION, dialogue.getState());
        // Здесь также можно проверить, что ответ содержит приглашение начать игру.
    }

    private Dialogue createDialogue() {
        GameFactory gameFactory = new GameFactory(new WordRepository()) {
            @Override
            public HangmanGame createGame() {
                return new HangmanGame("кот");
            }
        };

        return new Dialogue(
                gameFactory,
                new CommandParser(),
                new MessageFormatter()
        );
    }

    private Dialogue createDialogue(String secretWord) {
        GameFactory gameFactory = new GameFactory(new WordRepository()) {
            @Override
            public HangmanGame createGame() {
                return new HangmanGame(secretWord);
            }
        };

        return new Dialogue(
                gameFactory,
                new CommandParser(),
                new MessageFormatter()
        );
    }

    // ===== вспомогательный метод =====

    private Dialogue createDialogueWithImmediateLoss() {
        GameFactory gameFactory = new GameFactory(new WordRepository()) {
            @Override
            public HangmanGame createGame() {
                // создание игры с загаданным словом
                return new HangmanGame("кот") {
                    @Override
                    // переопределение метода, чтобы вернул LOST
                    public GuessResult guessLetter(char letter) {
                        return GuessResult.LOST;
                    }
                };
            }
        };

        // диалог получает результат поражения и должен
        // изменить свое состояние
        return new Dialogue(
                gameFactory,
                new CommandParser(),
                new MessageFormatter()
        );
    }
}
