function AnswerChart({ answers, counts }) {
  if (!counts || Object.keys(counts).length === 0) return null;

  // Minimaal 1, anders delen we door nul als niemand heeft gestemd
  const highest = Math.max(1, ...Object.values(counts));

  return (
    <ul className="answer-chart">
      {answers.map((answer) => (
        <li key={answer}>
          <span>{answer}</span>
          <span className="bar" style={{ width: `${((counts[answer] ?? 0) / highest) * 100}%` }} />
          <strong>{counts[answer] ?? 0}</strong>
        </li>
      ))}
    </ul>
  );
}

export default AnswerChart;
