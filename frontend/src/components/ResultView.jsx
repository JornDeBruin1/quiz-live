import AnswerChart from "./AnswerChart";
import Leaderboard from "./Leaderboard";
import MediaPlayer from "./MediaPlayer";

function ResultView({ questionResult, isOrder, isOpen, showStandings, gameCode, answers }) {
  // Na "Toon stand" bij de host blijft alleen de stand over
  if (isOpen && showStandings) {
    return (
      <div className="screen-page">
        <h2>Stand:</h2>
        <Leaderboard gameCode={gameCode} players={questionResult.leaderboard} />
      </div>
    );
  }

  return (
    <div className="screen-page">
      <h2>Correct antwoord:</h2>
      <p className="correct-answer">{isOpen ? questionResult.correctAnswers[0] : questionResult.correctAnswers.join(", ")}</p>
      <AnswerChart answers={answers} counts={questionResult.answerCounts} />
      {questionResult.guesses?.length > 0 && (
        <ol className="leaderboard">
          {questionResult.guesses.map((g) => (
            <li key={g.name}><span className="name">{g.name}</span><span>{g.value}</span></li>
          ))}
        </ol>
      )}
      {questionResult.explanation && <p className="explanation">{questionResult.explanation}</p>}
      <MediaPlayer type={questionResult.explanationMediaType} url={questionResult.explanationMediaUrl} />
      {/* Bij een open vraag komt de stand pas als de host erom vraagt */}
      {!isOpen && (
        <>
          <h3>Stand:</h3>
          <Leaderboard gameCode={gameCode} players={questionResult.leaderboard} />
        </>
      )}
    </div>
  );
}

export default ResultView;