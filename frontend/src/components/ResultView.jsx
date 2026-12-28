import Leaderboard from "./Leaderboard";

function ResultView({ questionResult, isOrder, gameCode }) {
  return (
    <div className="screen-page">
      <h2>Correct antwoord:</h2>
      <p className="correct-answer">{questionResult.correctAnswers.join(", ")}</p>
      <h3>Stand:</h3>
      <Leaderboard gameCode={gameCode} players={questionResult.leaderboard} />
    </div>
  );
}

export default ResultView;