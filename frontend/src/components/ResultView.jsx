import { sortStandings } from "../utils/standings";

function ResultView({ questionResult }) {
  return (
    <div className="screen-page">
      <h2>Correct antwoord:</h2>
      <p className="correct-answer">{questionResult.correctAnswers.join(", ")}</p>
      <h3>Stand:</h3>
      <ol className="leaderboard">
        {sortStandings(questionResult.leaderboard).slice(0, 5).map((player) => (
          <li key={player.name}>
            <span className="name">{player.name}</span>
            <span>{player.score} punten</span>
          </li>
        ))}
      </ol>
    </div>
  );
}

export default ResultView;