import Leaderboard from "./Leaderboard";

function ResultView({ questionResult, isOrder, gameCode }) {
  return (
    <div className="screen-page">
      <h2>Correct antwoord:</h2>
      <p className="correct-answer">{questionResult.correctAnswers.join(", ")}</p>
      {questionResult.guesses?.length > 0 && (
        <ol className="leaderboard">
          {questionResult.guesses.map((g) => (
            <li key={g.name}><span className="name">{g.name}</span><span>{g.value}</span></li>
          ))}
        </ol>
      )}
      <h3>Stand:</h3>
      <Leaderboard gameCode={gameCode} players={questionResult.leaderboard} />
    </div>
  );
}

export default ResultView;