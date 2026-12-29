package com.pubquiz.backend.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.UUID;
import java.util.List;
import jakarta.persistence.Column;

@Entity
public class Player {

    // Gebruik van autoincremnt
    // Bewust geen getter: dit id gebruiken we alleen intern.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private int score = 0;
    private Long totalAnswerTimeMs = 0L;
    private String token = UUID.randomUUID().toString();

    // Totale antwoordtijd van alle goede antwoorden, voor de volgorde bij gelijke score.
    // Long (niet long): bestaande rijen in de database hebben hier nog NULL.
    public long getTotalAnswerTimeMs() {
        return totalAnswerTimeMs == null ? 0 : totalAnswerTimeMs;
    }

    public void addAnswerTime(long millis) {
        this.totalAnswerTimeMs = getTotalAnswerTimeMs() + millis;
    }

    // Verplicht voor JPA, wij gebruiken hem zelf niet
    protected Player() {
    }

    public Player(String name) {
        this.name = name;
    }

    // Naam van het plaatje in de frontend, bijv. "het-brein"
    private String avatar;

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public String getName() {
        return name;
    }

    public int getScore() {
        return score;
    }

    // Punten van de laatste vraag (Integer: oude rijen zijn leeg)
    private Integer lastPoints;

    public int getLastPoints() {
        return lastPoints == null ? 0 : lastPoints;
    }

    public void addScore(int points) {
        this.score += points;
        this.lastPoints = getLastPoints() + points;
    }

    @JsonIgnore
    public String getToken() {
        return token;
    }

    // Vraagnummer waarop de joker is ingezet; null = nog niet gebruikt
    private Integer jokerIndex;

    @JsonIgnore
    public Integer getJokerIndex() {
        return jokerIndex;
    }

    public static final int MAX_JOKERS = 2;

    // Integer: oude rijen zijn leeg
    private Integer jokersUsed;

    @JsonIgnore
    public int getJokersLeft() {
        return MAX_JOKERS - (jokersUsed == null ? 0 : jokersUsed);
    }

    // Alleen de laatste ronde bewaren is genoeg: een eerdere ronde is dan al voorbij
    public void useJoker(int questionIndex) {
        jokerIndex = questionIndex;
        jokersUsed = MAX_JOKERS - getJokersLeft() + 1;
    }

    // Een antwoord per regel
    @Column(length = 2000)
    private String submittedAnswers;

    @JsonIgnore
    public List<String> getSubmittedAnswers() {
        return submittedAnswers == null ? List.of() : List.of(submittedAnswers.split("\n"));
    }

    public void recordAnswers(List<String> answers) {
        this.submittedAnswers = String.join("\n", answers);
    }

    public void clearSubmittedAnswers() {
        this.submittedAnswers = null;
        this.lastPoints = null;
    }
}