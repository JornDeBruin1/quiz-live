import Avatar from "../components/Avatar";
import { useCallback, useState, useEffect } from "react";
import { useSearchParams } from "react-router-dom";
import useGameSocket from "../useGameSocket";
import { createGame, getGame, startNextQuestion, removePlayer, showResults, showStandings, closeAnswers } from "../api/gameApi";
import { describeGameError } from "../api/GameErrors";
import useHostQuiz from "../hooks/useHostQuiz";


function HostPage() {
  const [searchParams] = useSearchParams();
  const quizId = searchParams.get("quizId");

  const [game, setGame] = useState(null);
  const [currentQuestion, setCurrentQuestion] = useState(null);
  // true zolang een request onderweg is; voorkomt dubbel klikken
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const { quiz, error: quizError, loading: quizLoading } = useHostQuiz(quizId);
  // "idle" | "active" | "closed" | "results"
  const [phase, setPhase] = useState("idle");
  const [category, setCategory] = useState(null);
  const [standingsShown, setStandingsShown] = useState(false);
  // Spel onthouden, zodat de host na verversen of een weggevallen verbinding verder kan.
  // localStorage: telefoons gooien een tabblad op de achtergrond soms weg.
  const storageKey = `pubquiz_host_game_${quizId ?? "demo"}`;

  useEffect(() => {
    const code = localStorage.getItem(storageKey);
    if (!code) return;
    let cancelled = false;
    getGame(code)
      .then((snapshot) => {
        if (cancelled) return;
        if (snapshot.gameState === "GAME_FINISHED") {
          localStorage.removeItem(storageKey);
          return;
        }
        setGame(snapshot);
        setCurrentQuestion(snapshot.currentQuestion ?? null);
        setPhase({ QUESTION_ACTIVE: "active", QUESTION_ENDED: "closed", RESULTS_SHOWN: "results" }[snapshot.gameState] ?? "idle");
      })
      .catch((err) => {
        // Alleen vergeten als het spel echt weg is, niet bij een netwerkfout
        if (err.status === 404 || err.status === 403) localStorage.removeItem(storageKey);
        else if (!cancelled) setError(describeGameError(err));
      });
    return () => { cancelled = true; };
  }, [storageKey]);

  useEffect(() => {
    if (phase === "finished") localStorage.removeItem(storageKey);
    else if (game?.gameCode) localStorage.setItem(storageKey, game.gameCode);
  }, [game?.gameCode, phase, storageKey]);

  function handleForgetGame() {
    if (!window.confirm("Dit spel verlaten en opnieuw beginnen?")) return;
    localStorage.removeItem(storageKey);
    window.location.reload();
  }

  const handleGameEvent = useCallback((event) => {
    if (event.type === "PLAYER_JOINED" || event.type === "ANSWER_SUBMITTED" || event.type === "PLAYER_REMOVED") {
      setGame(event.payload);
    }

    if (event.type === "CATEGORY_STARTED") setCategory(event.payload.category);
    if (event.type === "GAME_FINISHED") setCategory(null);

    if (event.type === "QUESTION_STARTED") {
      setCategory(null);
      setCurrentQuestion(event.payload);
      setPhase("active");
      setStandingsShown(false);
    }

    if (event.type === "ANSWERING_CLOSED") {
      setGame(event.payload);
      setPhase("closed");
    }

    if (event.type === "QUESTION_ENDED") {
      setPhase("results");
    }

    if (event.type === "GAME_FINISHED") {
      setCurrentQuestion(null);
      setPhase("finished");
    }
  }, []);

  const restoreHostState = useCallback(async () => {
    if (!game?.gameCode) return;

    try {
      const snapshot = await getGame(game.gameCode);
      setGame(snapshot);
      setCurrentQuestion(snapshot.currentQuestion ?? null);
      setPhase({
        LOBBY: "idle",
        QUESTION_ACTIVE: "active",
        QUESTION_ENDED: "closed",
        RESULTS_SHOWN: "results",
        GAME_FINISHED: "finished",
      }[snapshot.gameState] ?? "idle");
      setError(null);
    } catch (err) {
      setError(describeGameError(err));
    }
  }, [game?.gameCode]);

  const socketConnected = useGameSocket(
    game?.gameCode,
    handleGameEvent,
    restoreHostState,
  );

  // Voert een actie uit met bezig-status en foutafhandeling, zodat elke knop
  // dit niet apart hoeft te doen. Een 401 wordt al afgehandeld in client.js
  // (doorsturen naar /login), de melding hieronder is dan alleen een vangnet.
  async function runAction(action) {
    setError(null);
    setBusy(true);
    try {
      await action();
    } catch (err) {
      setError(describeGameError(err));
    } finally {
      setBusy(false);
    }
  }

  function handleCreateGame() {
    return runAction(async () => {
      setGame(await createGame(quizId));
    });
  }

  function handleNextQuestion() {
    return runAction(() => startNextQuestion(game.gameCode));
  }

  function handleCloseAnswers() {
    return runAction(() => closeAnswers(game.gameCode));
  }

  function handleShowResults() {
    return runAction(() => showResults(game.gameCode));
  }

  // Bij een open vraag eerst de stand tonen, daarna pas verder
  const standingsPending = phase === "results" && !currentQuestion?.estimate && !currentQuestion?.order && !standingsShown;

  function handleShowStandings() {
    return runAction(async () => {
      await showStandings(game.gameCode);
      setStandingsShown(true);
    });
  }

  if (!game) {
    return (
      <div className="host-page">
        <h1>Host</h1>
        {!quizId && <p>Demo-quiz wordt gebruikt.</p>}
        {quizLoading && <p>Quiz laden...</p>}
        {quiz && <p>Quiz: {quiz.title}</p>}
        {quizError && (
          <p className="error" role="alert">{describeGameError(quizError)}</p>
        )}
        <button
          onClick={handleCreateGame}
          disabled={busy || quizLoading || Boolean(quizError)}
        >
          {busy ? "Bezig..." : "Nieuw spel starten"}
        </button>
        {error && <p className="error" role="alert">{error}</p>}
      </div>
    );
  }

  return (
    <div className="host-page">
      <h1>Host</h1>
      {!socketConnected && (
        <p role="status">Verbinding verbroken. Opnieuw verbinden...</p>
      )}
      <p className="game-code">Gamecode: {game.gameCode}</p>
      <p>
        <a href={`/screen/${game.gameCode}`} target="_blank" rel="noreferrer" className="button-link">
          Open groot scherm
        </a>
      </p>
      <h2>Spelers ({game.players.length})</h2>
      <ul className="player-list">
        {game.players.map((player) => (
          <li key={player.name}>
            <Avatar id={player.avatar} />{player.name} — {player.score} punten
            {(phase === "idle" || phase === "results") && (
              <button type="button" className="secondary remove-player" disabled={busy}
                onClick={() => window.confirm(`${player.name} verwijderen?`)
                  && runAction(() => removePlayer(game.gameCode, player.name))}>
                Verwijder
              </button>
            )}
          </li>
        ))}
      </ul>

      {currentQuestion && (
        <div className="current-question">
          <h3>Actieve vraag:</h3>
          <p>{currentQuestion.text}</p>
        </div>
      )}

      {category && <p role="status">Categorie "{category}" staat op het scherm.</p>}
      {phase === "active" && (
        <button onClick={handleCloseAnswers} disabled={busy}>
          Sluit antwoorden
        </button>
      )}
      {phase === "closed" && (
        <button onClick={handleShowResults} disabled={busy}>
          Toon resultaten
        </button>
      )}
      {standingsPending && (
        <button onClick={handleShowStandings} disabled={busy}>
          Toon stand
        </button>
      )}
      {(phase === "idle" || phase === "results") && !standingsPending && (
        <button onClick={handleNextQuestion} disabled={busy}>
          {category ? "Toon vraag" : "Volgende vraag"}
        </button>
      )}
      {phase === "finished" && <p>Quiz afgelopen.</p>}
      {error && <p className="error" role="alert">{error}</p>}
      <p><button type="button" className="secondary" onClick={handleForgetGame}>Nieuw spel beginnen</button></p>
    </div>
  );
}

export default HostPage;
