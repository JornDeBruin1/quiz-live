function PlayerResultView({ questionResult, selectedAnswers, playerName, isOrder }) {
  const { correctAnswers } = questionResult;
  const answered = selectedAnswers.length > 0;
  const right = selectedAnswers.filter((a, i) =>
    isOrder ? correctAnswers[i] === a : correctAnswers.includes(a)).length;
  const wrong = selectedAnswers.length - right;
  const wasCorrect = right === correctAnswers.length && wrong === 0;
  const me = questionResult.leaderboard.find((p) => p.name === playerName);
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

  return (
    <div className="player-game">
      <p className={`result-banner ${bannerClass}`} role="status">
        {bannerText}
      </p>
      <p>Correct antwoord: <strong>{correctAnswers.join(", ")}</strong></p>
      {me && <p>Jouw totaalscore: <strong>{me.score} punten</strong></p>}
      <p className="muted">Wachten op de volgende vraag...</p>
    </div>
  );
}

export default PlayerResultView;