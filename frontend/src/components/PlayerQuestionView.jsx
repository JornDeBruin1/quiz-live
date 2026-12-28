import { useState } from "react";
import OrderAnswers from "./OrderAnswers";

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

  if (currentQuestion.order) {
    return (
      <div className="player-game">
        <h2>{currentQuestion.text}</h2>
        <OrderAnswers answers={currentQuestion.answers} onAnswer={onAnswer} />
      </div>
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
            {picked.includes(answer) ? (currentQuestion.order ? `${picked.indexOf(answer) + 1}. ` : "✓ ") : ""}{answer}
          </button>
        ))}
      </div>
      {multiple && (
        <button onClick={() => onAnswer(picked)} disabled={currentQuestion.order ? picked.length < currentQuestion.answers.length : picked.length === 0}>
          Verstuur
        </button>
      )}
    </div>
  );
}

export default PlayerQuestionView;
