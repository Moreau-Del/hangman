package org.hangman;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

public class DialogueManager {

    // ID диалогов
    private final Map<String, Dialogue> dialogues = new ConcurrentHashMap<>();

    private final GameFactory gameFactory;
    private final CommandParser commandParser;
    private final MessageFormatter messageFormatter;

    // конструктор получает зависимости для создания и обработки диалогов
    public DialogueManager(
            GameFactory gameFactory,
            CommandParser commandParser,
            MessageFormatter messageFormatter
    ) {
        this.gameFactory = gameFactory;
        this.commandParser = commandParser;
        this.messageFormatter = messageFormatter;
    }

    // Возвращает существующий диалог или создаёт новый,
    // если для указанного идентификатора его ещё нет
    public Dialogue getDialogue(String conversationId) {
        if (conversationId == null || conversationId.isBlank()) {
            throw new IllegalArgumentException(
                    "Идентификатор диалога не может быть пустым"
            );
        }

        return dialogues.computeIfAbsent(
                conversationId,
                id -> new Dialogue(
                        gameFactory,
                        commandParser,
                        messageFormatter
                )
        );
    }
}