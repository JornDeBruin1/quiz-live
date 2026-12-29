import Leaderboard from "./Leaderboard";
import MediaPlayer from "./MediaPlayer";

function ResultView({ questionResult, isOrder, isOpen, gameCode }) {
  return (
    <div className="screen-page">
      <h2>Correct antwoord:</h2>
      <p className="correct-answer">{isOpen ? questionResult.correctAnswers[0] : questionResult.correctAnswers.join(", ")}</p>
      {questionResult.guesses?.length > 0 && (
        <ol className="leaderboard">
          {questionResult.guesses.map((g) => (
            <li key={g.name}><span className="name">{g.name}</span><span>{g.value}</span></li>
          ))}
        </ol>
      )}
      {questionResult.explanation && <p className="explanation">{questionResult.explanation}</p>}
      <MediaPlayer type={questionResult.explanationMediaType} url={questionResult.explanationMediaUrl} />
      <h3>Stand:</h3>
      <Leaderboard gameCode={gameCode} players={questionResult.leaderboard} />
    </div>
  );
}

export default ResultView;