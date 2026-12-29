package com.pubquiz.backend.model;

import jakarta.persistence.Column;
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
    private String type;
    private String category;
    private String categoryImage;

    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn(name = "position")
    private List<String> answers;

    private String correctAnswer;

    protected Question() {
    }

    // Schattingsvraag: zoveel mag je ernaast zitten; null = geen grens
    private String margin;

    public String getMargin() {
        return margin;
    }

    public void setMargin(String margin) {
        this.margin = margin;
    }

    // Schattingsvraag: het ene "antwoord" is het juiste getal
    public boolean isEstimate() {
        return "ESTIMATE".equals(type);
    }

    // Open vraag: speler typt zelf; answers bevat alle goede schrijfwijzen, de eerste wordt getoond
    public boolean isOpen() {
        return "OPEN".equals(type);
    }

    // Hoofdletters, accenten, spaties en leestekens tellen niet mee
    public static String normalize(String text) {
        return java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)
                .toLowerCase(java.util.Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]", "");
    }

    public boolean matches(String answer) {
        String given = normalize(answer);
        return answers.stream().anyMatch(a -> normalize(a).equals(given));
    }

    public boolean isOrder() {
        return "ORDER".equals(type);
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
        if (isOrder()) return answers;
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

    // Pas zichtbaar na het tonen van de resultaten
    @Column(length = 1000)
    private String explanation;
    private String explanationMediaType;
    private String explanationMediaUrl;

    public String getExplanation() {
        return explanation;
    }

    public String getExplanationMediaType() {
        return explanationMediaType;
    }

    public String getExplanationMediaUrl() {
        return explanationMediaUrl;
    }

    public void setExplanation(String explanation, String mediaType, String mediaUrl) {
        this.explanation = explanation;
        this.explanationMediaType = mediaType;
        this.explanationMediaUrl = mediaUrl;
    }

    public String getCategory() {
        return category;
    }

    public String getCategoryImage() {
        return categoryImage;
    }

    public void setCategory(String category, String categoryImage) {
        this.category = category;
        this.categoryImage = categoryImage;
    }

    public void setType(String type) {
        this.type = type;
    }

    public List<String> getDisplayAnswers(String gameCode) {
        if (isEstimate() || isOpen()) return List.of(); // anders verraadt de knop het antwoord
        if (!isOrder()) return answers;
        List<String> mixed = new java.util.ArrayList<>(answers);
        java.util.Collections.shuffle(mixed, new java.util.Random((gameCode + id).hashCode()));
        // Husselen kan toevallig de juiste volgorde geven
        if (mixed.equals(answers)) java.util.Collections.rotate(mixed, 1);
        return mixed;
    }
}