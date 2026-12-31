import { rankPlayers } from "../utils/standings";
import { formatNumber } from "../utils/numberFormat";

function PlayerResultView({ questionResult, selectedAnswers, playerName, isOrder, isEstimate, isOpen }) {
  const { correctAnswers } = questionResult;
  const answered = selectedAnswers.length > 0;
  const right = selectedAnswers.filter((a, i) =>
    isOrder ? correctAnswers[i] === a : correctAnswers.includes(a)).length;
  const wrong = selectedAnswers.length - right;
  const wasCorrect = right === correctAnswers.length && wrong === 0;
  const me = rankPlayers(questionResult.leaderboard).find((p) => p.name === playerName);
  let bannerText = "Fout!";
  let bannerClass = "incorrect";
  if (wasCorrect) {
    bannerText = "Goed!";
    bannerClass = "correct";
  } else if (isOrder ? right > 0 : right > wrong) {
    bannerText = "Deels goed!";
    bannerClass = "correct";
  } else if (!answered) {
    bannerText = "Geen antwoord";
    bannerClass = "incorrect no-answer";
  }

  // De server beoordeelt een getypt antwoord; hier niet letterlijk vergelijken
  if (isOpen && answered) {
    const good = (me?.lastPoints ?? 0) > 0;
    bannerText = good ? "Goed!" : "Fout!";
    bannerClass = good ? "correct" : "incorrect";
  }

  if (isEstimate) {
    bannerText = answered ? `Jouw schatting: ${formatNumber(selectedAnswers[0])}` : "Geen antwoord";
    bannerClass = answered ? "correct" : "incorrect no-answer";
  }

  return (
    <div className="player-game result-view">
      <p className={`result-banner ${bannerClass}`} role="status">
        <span className="result-icon" aria-hidden="true">
          {isEstimate ? (answered ? "🎯" : "–") : bannerClass === "correct" ? "✓" : answered ? "✗" : "–"}
        </span>
        {bannerText}
        {me && answered && <span className="result-points">+{me.lastPoints ?? 0} punten</span>}
      </p>
      <p className="result-card">Correct antwoord: <strong>{isOpen ? correctAnswers[0] : isEstimate ? formatNumber(correctAnswers[0]) : correctAnswers.join(", ")}</strong></p>
      {me && (
        <div className="result-stats">
          <p className="result-card"><strong>{me.rank}e plek</strong></p>
          <p className="result-card"><strong>{me.score}</strong> punten</p>
        </div>
      )}
      <p className="muted result-wait">Wachten op de volgende vraag...</p>
    </div>
  );
}

export default PlayerResultView;