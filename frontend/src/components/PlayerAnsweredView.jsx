import Timer from "./Timer";

// Zodra er geantwoord is, tonen we de vraag niet meer enkel een wachtscherm
function PlayerAnsweredView({ deadline, answerFailed, answeringClosed }) {
  return (
    <div className="player-game">
      {!answeringClosed && <Timer deadline={deadline} />}
      {answerFailed ? (
        <p className="error" role="alert">Je antwoord is niet geteld.</p>
      ) : (
        <>
          <h2>Antwoord verstuurd!</h2>
          <p className="muted">
            {answeringClosed
              ? "Wachten op de uitslag..."
              : "Wachten op de andere spelers..."}
          </p>
        </>
      )}
    </div>
  );
}

export default PlayerAnsweredView;