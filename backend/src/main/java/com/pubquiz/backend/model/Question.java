package com.pubquiz.backend.model;

import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OrderColumn;

import java.util.List;

@Entity
public class Question {

    @Id
    private String id;
    private String text;
    private String mediaType;
    private String mediaUrl;

    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn(name = "position")
    private List<String> answers;

    private String correctAnswer;

    protected Question() {
    }

    public Question(String id, String text, List<String> answers, String correctAnswer) {
        this.id = id;
        this.text = text;
        this.answers = answers;
        this.correctAnswer = correctAnswer;
    }

    public String getId() {
        return id;
    }

    public String getText() {
        return text;
    }

    public List<String> getAnswers() {
        return answers;
    }

    // Extra juiste antwoorden naast het eerste; bestaande vragen hebben er geen
    @ElementCollection(fetch = FetchType.EAGER)
    private java.util.Set<String> extraCorrectAnswers = new java.util.LinkedHashSet<>();

    public List<String> getCorrectAnswers() {
        List<String> all = new java.util.ArrayList<>();
        all.add(correctAnswer);
        all.addAll(extraCorrectAnswers);
        return all;
    }

    public void setCorrectAnswers(List<String> correct) {
        correctAnswer = correct.get(0);
        extraCorrectAnswers.clear();
        extraCorrectAnswers.addAll(correct.subList(1, correct.size()));
    }

    public String getCorrectAnswer() {
        return correctAnswer;
    }

    public String getMediaType() {
        return mediaType;
    }

    public String getMediaUrl() {
        return mediaUrl;
    }

    public void setMedia(String mediaType, String mediaUrl) {
        this.mediaType = mediaType;
        this.mediaUrl = mediaUrl;
    }
}