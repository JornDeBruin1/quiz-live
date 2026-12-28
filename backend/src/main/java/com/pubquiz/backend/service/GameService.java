package com.pubquiz.backend.service;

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

        Player player = new Player(cleanName);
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

        game.startNextQuestion(QUESTION_DURATION_SECONDS);

        QuestionForClient safeQuestion = new QuestionForClient(
                question.getText(),
                question.getDisplayAnswers(gameCode),
                game.getQuestionDeadline(),
                question.getMediaType(),
                question.getMediaUrl(),
                question.getCorrectAnswers().size() > 1,
                question.isOrder()
        );
        broadcast(gameCode, "QUESTION_STARTED", safeQuestion);

        return true;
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
                game.getPlayers()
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
                || !currentQuestion.getAnswers().containsAll(answers)
                || (currentQuestion.getCorrectAnswers().size() == 1 && answers.size() > 1)) {
            return false;
        }

        if (currentQuestion.isOrder() && answers.size() != currentQuestion.getAnswers().size()) {
            return false;
        }

        game.markPlayerAnswered(playerToken);
        player.recordAnswers(answers);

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

    private void endQuestion(String gameCode, Game game) {
        game.endQuestion();
        broadcast(gameCode, "ANSWERING_CLOSED", game);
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

    private record QuestionResult(List<String> correctAnswers, List<Player> leaderboard) {
    }

    private record QuestionForClient(String text, List<String> answers, long deadline,
                                String mediaType, String mediaUrl, boolean multiple,
                                boolean order) {
    }
}