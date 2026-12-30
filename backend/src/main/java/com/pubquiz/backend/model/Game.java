package com.pubquiz.backend.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
public class Game {

    @Id
    private String gameCode;

    // game_code in de player-tabel is de foreign key; position bewaart de joinvolgorde
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "game_code")
    @OrderColumn(name = "position")
    private List<Player> players = new ArrayList<>();

    private String gameState = "LOBBY";
    private int currentQuestionIndex = -1;
    private long questionDeadline = 0;
    private long questionStartTime = 0;
    private String quizId;
    private String ownerId;
    // Vraagnummer waarvan het categoriescherm al getoond is (Integer: oude rijen zijn leeg)
    private Integer introIndex;
    // Is de huidige vraag de eerste van een ronde? Alleen dan mag de joker
    private Boolean roundStart;

    // Bijhouden wie er al geantwoord heeft op de huidige vraag,
    // zodat niemand twee keer kan antwoorden
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "game_answered_players", joinColumns = @JoinColumn(name = "game_code"))
    @Column(name = "player_name")
    private Set<String> playersWhoAnswered = new HashSet<>();

    // Verplicht voor JPA, wij gebruiken hem zelf niet
    protected Game() {
    }

    public Game(String gameCode, String ownerId) {
        this.gameCode = gameCode;
        this.ownerId = ownerId;
    }

    @JsonIgnore
    public String getOwnerId() {
        return ownerId;
    }

    public boolean isOwnedBy(String hostId) {
        return ownerId != null && ownerId.equals(hostId);
    }

    public String getGameCode() {
        return gameCode;
    }

    public List<Player> getPlayers() {
        return players;
    }

    public String getGameState() {
        return gameState;
    }

    public int getCurrentQuestionIndex() {
        return currentQuestionIndex;
    }

    public long getQuestionDeadline() {
        return questionDeadline;
    }

    public long getQuestionStartTime() {
        return questionStartTime;
    }

    public String getQuizId() {
        return quizId;
    }

    public void setQuizId(String quizId) {
        this.quizId = quizId;
    }

    public void addPlayer(Player player) {
        players.add(player);
    }

    public void startNextQuestion(int durationSeconds) {
        currentQuestionIndex++;
        gameState = "QUESTION_ACTIVE";
        playersWhoAnswered.clear();
        players.forEach(Player::clearSubmittedAnswers);
        questionStartTime = System.currentTimeMillis();
        questionDeadline = questionStartTime + (durationSeconds * 1000L);
    }

    public boolean isRoundStart() {
        return Boolean.TRUE.equals(roundStart);
    }

    public void setRoundStart(boolean value) {
        roundStart = value;
    }

    public boolean isIntroShown(int index) {
        return introIndex != null && introIndex == index;
    }

    public void showIntro(int index) {
        introIndex = index;
    }

    public void removePlayer(Player player) {
        players.remove(player);
        playersWhoAnswered.remove(player.getToken());
    }

    public void endQuestion() {
        gameState = "QUESTION_ENDED";
    }

    public void showResults() {
        gameState = "RESULTS_SHOWN";
    }
    
    public void finish() {
        gameState = "GAME_FINISHED";
    }

    // Is de deadline al verstreken?
    public boolean isDeadlinePassed() {
        return System.currentTimeMillis() > questionDeadline;
    }

    public boolean hasPlayerAnswered(String playerName) {
        return playersWhoAnswered.contains(playerName);
    }

    public void markPlayerAnswered(String playerName) {
        playersWhoAnswered.add(playerName);
    }

    public Player findPlayer(String playerName) {
        for (Player player : players) {
            if (player.getName().equals(playerName)) {
                return player;
            }
        }
        return null;
    }

    public Player findPlayerByToken(String token) {
    if (token == null) {
        return null;
    }

    for (Player player : players) {
        if (token.equals(player.getToken())) {
            return player;
        }
    }
    return null;
}

    // Hebben alle spelers in dit spel al geantwoord op de huidige vraag?
    public boolean allPlayersAnswered() {
        return players.stream().allMatch(p -> playersWhoAnswered.contains(p.getToken()));
    }

    // Namen zijn uniek binnen een spel, zonder onderscheid tussen hoofd- en kleine letters
    public boolean hasPlayerNamed(String name) {
        return players.stream().anyMatch(p -> p.getName().equalsIgnoreCase(name));
    }

    // Aantal stemmen per antwoord, alleen bij meerkeuze (zonder namen)
    public java.util.Map<String, Integer> getAnswerCounts(Question question) {
        java.util.Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        if (question.isOpen() || question.isEstimate() || question.isOrder()) {
            return counts;
        }
        question.getAnswers().forEach(answer -> counts.put(answer, 0));
        getPlayers().stream()
                .filter(player -> hasPlayerAnswered(player.getToken()))
                .flatMap(player -> player.getSubmittedAnswers().stream())
                .forEach(answer -> counts.computeIfPresent(answer, (key, count) -> count + 1));
        return counts;
    }
}