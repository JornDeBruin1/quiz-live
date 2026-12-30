package com.pubquiz.backend.service;

import com.pubquiz.backend.exception.AvatarTakenException;
import java.math.BigDecimal;
import java.util.Comparator;
import com.pubquiz.backend.exception.ForbiddenException;
import com.pubquiz.backend.exception.GameFinishedException;
import com.pubquiz.backend.exception.InvalidGameStateException;
import com.pubquiz.backend.exception.PlayerNameTakenException;
import com.pubquiz.backend.exception.QuizNotFoundException;
import com.pubquiz.backend.model.Game;
import com.pubquiz.backend.model.GameEvent;
import com.pubquiz.backend.model.Player;
import com.pubquiz.backend.model.Question;
import com.pubquiz.backend.model.Quiz;
import com.pubquiz.backend.repository.GameRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Random;

@Service
public class GameService {

    private static final int QUESTION_DURATION_SECONDS = 20;
    private static final int MAX_POINTS = 1000;

    private final GameRepository gameRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final QuestionBank questionBank;
    private final QuizService quizService;

    public GameService(GameRepository gameRepository, SimpMessagingTemplate messagingTemplate,
                       QuestionBank questionBank, QuizService quizService) {
        this.gameRepository = gameRepository;
        this.messagingTemplate = messagingTemplate;
        this.questionBank = questionBank;
        this.quizService = quizService;
    }

    // quizId mag null zijn - dan gebruiken we de demo-vragen uit QuestionBank
    public Game createGame(String quizId, String hostId) {
        if (quizId != null) {
            Quiz quiz = quizService.getOwnedQuiz(quizId, hostId);
            if (quiz == null) {
                throw new QuizNotFoundException();        
            }
        }
        Game game = new Game(generateGameCode(), hostId);
        game.setQuizId(quizId);
        return gameRepository.save(game);
    }

    @Transactional(readOnly = true)
    public GameSnapshot getGameSnapshot(String gameCode) {
        Game game = gameRepository.findById(gameCode).orElse(null);
        if (game == null) {
            return null;
        }

        Question currentQuestion = game.getCurrentQuestionIndex() < 0
                ? null
                : getQuestionAt(game, game.getCurrentQuestionIndex());

        return new GameSnapshot(game, currentQuestion);
    }

    public record GameSnapshot(Game game, Question currentQuestion) {
    }

    // Vanaf hier: eerst vergrendelen (findForUpdate), dan wijzigen. De wijzigingen worden
    // aan het einde van de transactie vanzelf opgeslagen, een aparte save() is niet nodig.
    @Transactional
    public Player addPlayer(String gameCode, String playerName) {
        return addPlayer(gameCode, playerName, null);
    }

    @Transactional
    public Player addPlayer(String gameCode, String playerName, String avatar) {
        Game game = gameRepository.findForUpdate(gameCode).orElse(null);
        
        if (game == null) {
            return null;
        }

        if (game.getGameState().equals("GAME_FINISHED")) {
            throw new GameFinishedException();
        }

        String cleanName = playerName.trim();
        if (game.hasPlayerNamed(cleanName)) {
            throw new PlayerNameTakenException();
        }

        // "gast" is het reserve-icoon en mag vaker
        if (avatar != null && !avatar.equals("gast") && takenAvatars(game).contains(avatar)) {
            throw new AvatarTakenException();
        }

        Player player = new Player(cleanName);
        player.setAvatar(avatar);
        game.addPlayer(player);

        broadcast(gameCode, "PLAYER_JOINED", game);

        return player;
    }

    @Transactional
    public boolean startNextQuestion(String gameCode, String hostId) {
        Game game = gameRepository.findForUpdate(gameCode).orElse(null);

        if (game == null) {
            return false;
        }
        if (!game.isOwnedBy(hostId)) {
            throw new ForbiddenException();
        }
        String state = game.getGameState();
        if (!state.equals("LOBBY") && !state.equals("RESULTS_SHOWN")) {
            throw new InvalidGameStateException();
        }

        int nextIndex = game.getCurrentQuestionIndex() + 1;
        Question question = getQuestionAt(game, nextIndex);

        if (question == null) {
            game.finish();
            broadcast(gameCode, "GAME_FINISHED", game.getPlayers());
            return true;
        }

        // Nieuwe categorie: eerst een tussenscherm, de volgende klik start de vraag
        String category = question.getCategory();
        if (category != null && !game.isIntroShown(nextIndex)
                && (nextIndex == 0 || !category.equals(getQuestionAt(game, nextIndex - 1).getCategory()))) {
            game.showIntro(nextIndex);
            broadcast(gameCode, "CATEGORY_STARTED", new CategoryIntro(category, question.getCategoryImage()));
            return true;
        }

        boolean roundStart = nextIndex == 0 || category == null
                || !category.equals(getQuestionAt(game, nextIndex - 1).getCategory());
        game.startNextQuestion(QUESTION_DURATION_SECONDS);
        game.setRoundStart(roundStart);

        QuestionForClient safeQuestion = new QuestionForClient(
                question.getText(),
                question.getDisplayAnswers(gameCode),
                game.getQuestionDeadline(),
                question.getMediaType(),
                question.getMediaUrl(),
                question.getCorrectAnswers().size() > 1,
                question.isOrder(),
                question.isEstimate(),
                question.isOpen(),
                roundStart
        );
        broadcast(gameCode, "QUESTION_STARTED", safeQuestion);

        return true;
    }

    // null als het spel niet bestaat
    @Transactional
    public Avatars getAvatars(String gameCode, String name) {
        Game game = gameRepository.findForUpdate(gameCode).orElse(null);
        if (game == null) {
            return null;
        }
        if (game.getGameState().equals("GAME_FINISHED")) {
            throw new GameFinishedException();
        }
        return new Avatars(takenAvatars(game), game.hasPlayerNamed(name.trim()));
    }

    private List<String> takenAvatars(Game game) {
        return game.getPlayers().stream()
                .map(Player::getAvatar)
                .filter(avatar -> avatar != null && !avatar.equals("gast"))
                .toList();
    }

    public record Avatars(List<String> taken, boolean nameTaken) {
    }

    // false als het spel of de speler niet bestaat
    @Transactional
    public boolean removePlayer(String gameCode, String name, String hostId) {
        Game game = gameRepository.findForUpdate(gameCode).orElse(null);

        if (game == null) {
            return false;
        }
        if (!game.isOwnedBy(hostId)) {
            throw new ForbiddenException();
        }
        if (!game.getGameState().equals("LOBBY") && !game.getGameState().equals("RESULTS_SHOWN")) {
            throw new InvalidGameStateException();
        }
        Player player = game.findPlayer(name);
        if (player == null) {
            return false;
        }

        game.removePlayer(player);
        broadcast(gameCode, "PLAYER_REMOVED", game);
        return true;
    }

    // Zonder timer sluit de host de vraag als niet iedereen antwoordt
    @Transactional
    public boolean closeAnswers(String gameCode, String hostId) {
        Game game = gameRepository.findForUpdate(gameCode).orElse(null);

        if (game == null) {
            return false;
        }
        if (!game.isOwnedBy(hostId)) {
            throw new ForbiddenException();
        }
        if (!game.getGameState().equals("QUESTION_ACTIVE")) {
            throw new InvalidGameStateException();
        }

        endQuestion(gameCode, game);
        return true;
    }

    @Transactional
    public boolean showResults(String gameCode, String hostId) {
        Game game = gameRepository.findForUpdate(gameCode).orElse(null);

        if (game == null) {
            return false;
        }
        if (!game.isOwnedBy(hostId)) {
            throw new ForbiddenException();
        }
        if (!game.getGameState().equals("QUESTION_ENDED")) {
            throw new InvalidGameStateException();
        }

        game.showResults();

        Question question = getQuestionAt(game, game.getCurrentQuestionIndex());
        QuestionResult result = new QuestionResult(
                question.getCorrectAnswers(),
                game.getPlayers(),
                question.isEstimate()
                        ? answeredPlayers(game).stream()
                                .sorted(Comparator.comparing(p -> distance(p, toNumber(question.getCorrectAnswer()))))
                                .map(p -> new Guess(p.getName(), p.getSubmittedAnswers().get(0)
                                        + (withinMargin(question, distance(p, toNumber(question.getCorrectAnswer())))
                                                ? "" : " ✗")))
                                .toList()
                        : question.isOpen()
                        ? answeredPlayers(game).stream()
                                .map(p -> new Guess(p.getName(), p.getSubmittedAnswers().get(0)
                                        + (question.matches(p.getSubmittedAnswers().get(0)) ? " ✓" : " ✗")))
                                .toList()
                        : List.of(),
                question.getExplanation(),
                question.getExplanationMediaType(),
                question.getExplanationMediaUrl(),
                game.getAnswerCounts(question)
        );
        broadcast(gameCode, "QUESTION_ENDED", result);

        return true;
    }

    @Transactional
    public boolean submitAnswer(String gameCode, String playerToken, String answer) {
        return submitAnswer(gameCode, playerToken, List.of(answer));
    }

    @Transactional
    public boolean submitAnswer(String gameCode, String playerToken, List<String> answers) {
        return submitAnswer(gameCode, playerToken, answers, false);
    }

    @Transactional
    public boolean submitAnswer(String gameCode, String playerToken, List<String> answers, boolean joker) {
        Game game = gameRepository.findForUpdate(gameCode).orElse(null);

        if (game == null || !game.getGameState().equals("QUESTION_ACTIVE")) {
            return false;
        }

        if (game.hasPlayerAnswered(playerToken)) {
            return false;
        }

        Player player = game.findPlayerByToken(playerToken);
        if (player == null) {
            return false;
        }

        Question currentQuestion = getQuestionAt(game, game.getCurrentQuestionIndex());
        if (currentQuestion == null
                || answers == null
                || answers.isEmpty()
                || answers.stream().distinct().count() != answers.size()
                || (currentQuestion.isOpen()
                        ? answers.size() != 1 || answers.get(0).isBlank() || answers.get(0).length() > 100
                        : currentQuestion.isEstimate()
                        ? answers.size() != 1 || toNumber(answers.get(0)) == null
                        : !currentQuestion.getAnswers().containsAll(answers)
                                || (currentQuestion.getCorrectAnswers().size() == 1 && answers.size() > 1))) {
            return false;
        }

        if (currentQuestion.isOrder() && answers.size() != currentQuestion.getAnswers().size()) {
            return false;
        }

        game.markPlayerAnswered(playerToken);
        player.recordAnswers(answers);
        if (joker && game.isRoundStart() && player.getJokersLeft() > 0) {
            player.useJoker(game.getCurrentQuestionIndex());
        }

        // Punten: (goed aangevinkt - fout aangevinkt) / aantal juiste, nooit onder 0
        List<String> correct = currentQuestion.getCorrectAnswers();
        long right = answers.stream().filter(correct::contains).count();
        long wrong = answers.size() - right;
        int points = (int) (MAX_POINTS * Math.max(0, 2 * right - wrong) / (2 * correct.size()));

        if (currentQuestion.isOrder()) {
            long inPlace = java.util.stream.IntStream.range(0, correct.size())
                    .filter(i -> correct.get(i).equals(answers.get(i)))
                    .count();
            points = (int) (MAX_POINTS * inPlace / correct.size());
        }

        if (currentQuestion.isOpen()) {
            points = currentQuestion.matches(answers.get(0)) ? MAX_POINTS : 0;
        }

        // Schattingen worden pas bij het sluiten vergeleken
        if (currentQuestion.isEstimate()) {
            points = 0;
        } else if (jokerActive(game, player)) {
            points *= 2;
        }

        if (points > 0) {
            long elapsedMs = System.currentTimeMillis() - game.getQuestionStartTime();
            player.addScore(points);
            player.addAnswerTime(elapsedMs);
        }

        broadcast(gameCode, "ANSWER_SUBMITTED", game);

        // Iedereen heeft geantwoord: vraag sluiten
        if (game.allPlayersAnswered()) {
            endQuestion(gameCode, game);
        }

        return true;
    }

    @Transactional(readOnly = true)
    public PlayerSessionSnapshot getPlayerSession(String gameCode, String playerToken) {
        Game game = gameRepository.findById(gameCode).orElse(null);
        if (game == null) {
            return null;
        }

        Player player = game.findPlayerByToken(playerToken);
        if (player == null) {
            return null;
        }

        Question currentQuestion = game.getCurrentQuestionIndex() < 0
                ? null
                : getQuestionAt(game, game.getCurrentQuestionIndex());

        return new PlayerSessionSnapshot(game, player, currentQuestion);
    }
    
    public record PlayerSessionSnapshot(Game game, Player player, Question currentQuestion) {
    }

    // Alleen een seintje voor het grote scherm; aan het spel verandert niets
    @Transactional
    public boolean showStandings(String gameCode, String hostId) {
        Game game = gameRepository.findForUpdate(gameCode).orElse(null);

        if (game == null) {
            return false;
        }
        if (!game.isOwnedBy(hostId)) {
            throw new ForbiddenException();
        }
        if (!game.getGameState().equals("RESULTS_SHOWN")) {
            throw new InvalidGameStateException();
        }

        broadcast(gameCode, "STANDINGS_SHOWN", "");
        return true;
    }

    private void endQuestion(String gameCode, Game game) {
        scoreEstimates(game);
        game.endQuestion();
        broadcast(gameCode, "ANSWERING_CLOSED", game);
    }

    // Dichtstbij 1000 punten, daarna 750, 500, 250; gelijke afstand telt gelijk
    private void scoreEstimates(Game game) {
        Question question = getQuestionAt(game, game.getCurrentQuestionIndex());
        if (question == null || !question.isEstimate()) {
            return;
        }
        BigDecimal correct = toNumber(question.getCorrectAnswer());
        List<Player> answered = answeredPlayers(game);
        for (Player player : answered) {
            BigDecimal distance = distance(player, correct);
            long closer = answered.stream().filter(p -> distance(p, correct).compareTo(distance) < 0).count();
            int points = withinMargin(question, distance) ? (int) Math.max(0, MAX_POINTS - 250 * closer) : 0;
            player.addScore(jokerActive(game, player) ? points * 2 : points);
        }
    }

    private static boolean withinMargin(Question question, BigDecimal distance) {
        return question.getMargin() == null || distance.compareTo(toNumber(question.getMargin())) <= 0;
    }

    private List<Player> answeredPlayers(Game game) {
        return game.getPlayers().stream().filter(p -> game.hasPlayerAnswered(p.getToken())).toList();
    }

    private static BigDecimal distance(Player player, BigDecimal correct) {
        return toNumber(player.getSubmittedAnswers().get(0)).subtract(correct).abs();
    }

    // Komma mag ook; null als het geen getal is
    static BigDecimal toNumber(String text) {
        try {
            return new BigDecimal(text.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // De joker geldt zolang de categorie sinds het inzetten niet is gewisseld
    private boolean jokerActive(Game game, Player player) {
        Integer from = player.getJokerIndex();
        int current = game.getCurrentQuestionIndex();
        if (from == null || from > current) {
            return false;
        }
        String category = from == current ? null : getQuestionAt(game, from).getCategory();
        for (int i = from + 1; i <= current; i++) {
            if (category == null || !category.equals(getQuestionAt(game, i).getCategory())) {
                return false;
            }
        }
        return true;
    }

    // Haalt een vraag op uit de gekoppelde quiz, of uit de demo-QuestionBank
    // als het spel geen specifieke quiz heeft.
    private Question getQuestionAt(Game game, int index) {
        if (game.getQuizId() == null) {
            return questionBank.getQuestion(index);
        }

        Quiz quiz = quizService.getQuiz(game.getQuizId());
        if (quiz == null || index < 0 || index >= quiz.getQuestions().size()) {
            return null;
        }
        return quiz.getQuestions().get(index);
    }

    private void broadcast(String gameCode, String eventType, Object payload) {
        GameEvent event = new GameEvent(eventType, payload);
        messagingTemplate.convertAndSend("/topic/game/" + gameCode, event);
    }

    // Een gamecode is de primary key. Een dubbele code zou een bestaand spel
    // overschrijven, dus we kiezen opnieuw zolang de code al in de database staat.
    private String generateGameCode() {
        Random random = new Random();
        String code;

        do {
            code = String.valueOf(100000 + random.nextInt(900000));
        } while (gameRepository.existsById(code));

        return code;
    }

    private record CategoryIntro(String category, String image) {
    }

    private record QuestionResult(List<String> correctAnswers, List<Player> leaderboard, List<Guess> guesses,
                                  String explanation, String explanationMediaType, String explanationMediaUrl,
                                  java.util.Map<String, Integer> answerCounts) {
    }

    private record Guess(String name, String value) {
    }

    private record QuestionForClient(String text, List<String> answers, long deadline,
                                String mediaType, String mediaUrl, boolean multiple,
                                boolean order, boolean estimate, boolean open, boolean jokerAllowed) {
    }
}