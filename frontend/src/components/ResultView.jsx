import AnswerChart from "./AnswerChart";
import Leaderboard from "./Leaderboard";
import MediaPlayer from "./MediaPlayer";
import { formatNumber } from "../utils/numberFormat";

// Een schatting buiten de marge heeft " ✗" achter het getal
function formatGuess(value) {
  const [number, ...mark] = value.split(" ");
  return [formatNumber(number), ...mark].join(" ");
}

function ResultView({ questionResult, isOrder, isOpen, isEstimate, showStandings, gameCode, answers }) {
  // Open en meerkeuze: eerst de antwoorden, de stand pas als de host erom vraagt
  const standingsLater = !isOrder && (isOpen || Object.keys(questionResult.answerCounts ?? {}).length > 0);

  // Na "Toon stand" bij de host blijft alleen de stand over
  if (standingsLater && showStandings) {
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
      <p className="correct-answer">{isOpen ? questionResult.correctAnswers[0] : isEstimate ? formatNumber(questionResult.correctAnswers[0]) : questionResult.correctAnswers.join(", ")}</p>
      <AnswerChart answers={answers} counts={questionResult.answerCounts} />
      {questionResult.guesses?.length > 0 && (
        <ol className="leaderboard">
          {questionResult.guesses.map((g) => (
            <li key={g.name}><span className="name">{g.name}</span><span>{isEstimate ? formatGuess(g.value) : g.value}</span></li>
          ))}
        </ol>
      )}
      {questionResult.explanation && <p className="explanation">{questionResult.explanation}</p>}
      <MediaPlayer type={questionResult.explanationMediaType} url={questionResult.explanationMediaUrl} />
      {!standingsLater && (
        <>
          <h3>Stand:</h3>
          <Leaderboard gameCode={gameCode} players={questionResult.leaderboard} />
        </>
      )}
    </div>
  );
}

export default ResultView;