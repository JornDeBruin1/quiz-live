import Avatar from "../components/Avatar";
import { useEffect } from "react";
import ConnectionStatus from "../components/ConnectionStatus";
import { clearPlayerSession } from "../api/playerSession";
import usePlayerGame from "../hooks/usePlayerGame";
import PlayerFinishedView from "../components/PlayerFinishedView";
import PlayerResultView from "../components/PlayerResultView";
import PlayerAnsweredView from "../components/PlayerAnsweredView";
import PlayerQuestionView from "../components/PlayerQuestionView";

function PlayerGame({ gameCode, playerName, avatar, playerToken, onInvalidSession, onLeave }) {
  const {
    currentQuestion,
    selectedAnswers,
    questionResult,
    gameFinished,
    answerFailed,
    answeringClosed,
    finalStandings,
    hasAnswered,
    restoring,
    restoreError,
    retryRecovery,
    handleAnswer,
    socketConnected,
    categoryIntro,
    jokersLeft,
  } = usePlayerGame(gameCode, playerToken, onInvalidSession);

  // Na afloop niet meer bewaren: verversen geeft dan weer het meedoen-scherm
  useEffect(() => {
    if (gameFinished) clearPlayerSession();
  }, [gameFinished]);

  if (restoring) {
    return <p role="status">Spelsessie herstellen...</p>;
  }

  if (restoreError) {
    return (
      <div className="player-game">
        <p className="error" role="alert">{restoreError}</p>
        <button onClick={retryRecovery}>Opnieuw proberen</button>
      </div>
    );
  }

  return (
    <>
      <ConnectionStatus connected={socketConnected} />
      {view()}
      {!gameFinished && (
        <button type="button" className="leave-game"
          onClick={() => window.confirm("Weet je zeker dat je het spel wilt verlaten?") && onLeave()}>
          Spel verlaten
        </button>
      )}
    </>
  );

  function view() {
  if (gameFinished) {
    return (
      <PlayerFinishedView playerName={playerName} standings={finalStandings} onLeave={onLeave} />
    );
  }

  if (categoryIntro) {
    return (
      <div className="player-game">
        <p className="muted">Volgende ronde</p>
        <h1>{categoryIntro.category}</h1>
      </div>
    );
  }

  if (questionResult) {
    return (
      <PlayerResultView
        questionResult={questionResult}
        selectedAnswers={selectedAnswers}
        playerName={playerName}
        isOrder={currentQuestion?.order}
        isEstimate={currentQuestion?.estimate}
      />
    );
  }

  if (!currentQuestion) {
    return (
      <div className="player-game">
        <div className="my-avatar"><Avatar id={avatar} /></div>
        <p><strong>{playerName}</strong></p>
        <p>Wachten tot de host de quiz start...</p>
      </div>
    );
  }

  if (hasAnswered) {
    return (
      <PlayerAnsweredView
        deadline={currentQuestion.deadline}
        answerFailed={answerFailed}
        answeringClosed={answeringClosed}
      />
    );
  }

  if (answeringClosed) {
    return (
      <div className="player-game">
        <p role="status">Antwoorden gesloten.</p>
        <p className="muted">Wachten op de resultaten...</p>
      </div>
    );
  }

  return (
    <PlayerQuestionView
        key={currentQuestion.text}
      currentQuestion={currentQuestion}
      onAnswer={handleAnswer}
      jokersLeft={jokersLeft}
    />
  );
  }
}

export default PlayerGame;