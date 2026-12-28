import { useState } from "react";

function PlayerQuestionView({ currentQuestion, onAnswer }) {
  const [picked, setPicked] = useState([]);
  const multiple = currentQuestion.multiple;

  function handleClick(answer) {
    // Een juist antwoord: direct versturen. Meerdere: aan- en uitvinken
    if (!multiple) return onAnswer([answer]);
    setPicked((prev) =>
      prev.includes(answer) ? prev.filter((a) => a !== answer) : [...prev, answer]
    );
  }

  return (
    <div className="player-game">
      <h2>{currentQuestion.text}</h2>
      {multiple && <p>Meerdere antwoorden mogelijk</p>}
      <div className="answers">
        {currentQuestion.answers.map((answer) => (
          <button
            key={answer}
            className={picked.includes(answer) ? "answer-option selected" : "answer-option"}
            aria-pressed={multiple ? picked.includes(answer) : undefined}
            onClick={() => handleClick(answer)}
          >
            {picked.includes(answer) ? "✓ " : ""}{answer}
          </button>
        ))}
      </div>
      {multiple && (
        <button onClick={() => onAnswer(picked)} disabled={picked.length === 0}>
          Verstuur
        </button>
      )}
    </div>
  );
}

export default PlayerQuestionView;
