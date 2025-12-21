package com.gdx.game.battle;

public class SpellingQuestion {
    private final String question;
    private final String correctAnswer;
    private final String wrongAnswer;

    public SpellingQuestion(String question, String correctAnswer, String wrongAnswer) {
        this.question = question;
        this.correctAnswer = correctAnswer;
        this.wrongAnswer = wrongAnswer;
    }

    public String getQuestion() { return question; }
    public String getCorrectAnswer() { return correctAnswer; }
    public String getWrongAnswer() { return wrongAnswer; }
}
