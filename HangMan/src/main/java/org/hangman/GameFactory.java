package org.hangman;

public class GameFactory {

    private static final int DEFAULT_MAX_MISTAKES = 6;

    private final WordRepository wordRepository;
    private final int maxMistakes;

    public GameFactory(WordRepository wordRepository) {
        this(wordRepository, DEFAULT_MAX_MISTAKES);
    }

    public GameFactory(WordRepository wordRepository, int maxMistakes) {
        this.wordRepository = wordRepository;
        this.maxMistakes = maxMistakes;
    }

    public HangmanGame createGame() {
        String word = wordRepository.getRandomWord();
        return new HangmanGame(word, maxMistakes);
    }
}