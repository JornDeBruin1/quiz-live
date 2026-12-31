import { useState } from "react";
import OrderAnswers from "./OrderAnswers";
import { addThousandsDots } from "../utils/numberFormat";

function PlayerQuestionView({ currentQuestion, onAnswer: send, jokersLeft }) {
  const [useJoker, setUseJoker] = useState(false);
  const [guess, setGuess] = useState("");
  const onAnswer = (answers) => send(answers, useJoker);
  const joker = jokersLeft > 0 && currentQuestion.jokerAllowed && (
    <label className="joker">
      <input type="checkbox" role="switch" checked={useJoker} onChange={(e) => setUseJoker(e.target.checked)} />
      <span className="joker-card" aria-hidden="true">×2</span>
      <span className="joker-text">
        <strong>{useJoker ? "Joker ingezet" : "Joker inzetten"}</strong>
        <small>{useJoker ? "Dubbele punten deze ronde" : `Dubbele punten deze ronde, nog ${jokersLeft} over`}</small>
      </span>
      <span className="joker-switch" aria-hidden="true" />
    </label>
  );
  const [picked, setPicked] = useState([]);
  const multiple = currentQuestion.multiple;

  function handleClick(answer) {
    // Een juist antwoord: direct versturen. Meerdere: aan- en uitvinken
    if (!multiple) return onAnswer([answer]);
    setPicked((prev) =>
      prev.includes(answer) ? prev.filter((a) => a !== answer) : [...prev, answer]
    );
  }

  if (currentQuestion.estimate) {
    // Punten zijn alleen voor het lezen: de server krijgt het getal zonder
    const number = guess.replace(/[.\s]/g, "");
    return (
      <div className="player-game">
        <h2>{currentQuestion.text}</h2>
        {joker}
        <input type="text" inputMode="decimal" aria-label="Jouw schatting" placeholder="Jouw schatting"
          value={guess} onChange={(e) => setGuess(addThousandsDots(e.target.value))} />
        <button onClick={() => onAnswer([number])} disabled={!/^-?\d+(,\d+)?$/.test(number)}>
          Verstuur
        </button>
      </div>
    );
  }

  if (currentQuestion.open) {
    return (
      <div className="player-game">
        <h2>{currentQuestion.text}</h2>
        {joker}
        <input type="text" aria-label="Jouw antwoord" placeholder="Jouw antwoord" maxLength={100}
          autoComplete="off" autoCorrect="off" spellCheck={false}
          value={guess} onChange={(e) => setGuess(e.target.value)} />
        <button onClick={() => onAnswer([guess.trim()])} disabled={!guess.trim()}>
          Verstuur
        </button>
      </div>
    );
  }

  if (currentQuestion.order) {
    return (
      <div className="player-game">
        <h2>{currentQuestion.text}</h2>
        {joker}
        <OrderAnswers answers={currentQuestion.answers} onAnswer={onAnswer} />
      </div>
    );
  }

  return (
    <div className="player-game">
      <h2>{currentQuestion.text}</h2>
      {joker}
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
