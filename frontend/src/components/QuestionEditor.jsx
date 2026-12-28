function QuestionEditor({
  question,
  number,
  canRemove,
  onTextChange,
  onAnswerChange,
  onToggleCorrect,
  onFileChange,
  onRemove,
}) {
  return (
    <div className="question-editor">
      <h3>Vraag {number}</h3>
      <input
        type="text"
        placeholder="Vraagtekst"
        value={question.text}
        onChange={(e) => onTextChange(e.target.value)}
      />

      <label>
        Afbeelding, audio of video (niet verplicht)
        <input
          type="file"
          accept="image/jpeg,image/png,image/gif,image/webp,audio/mpeg,audio/wav,audio/ogg,audio/mp4,audio/x-m4a,video/mp4,video/webm"
          onChange={(e) => onFileChange(e.target.files[0] ?? null)}
        />
      </label>

      <p>Vink de juiste antwoorden aan</p>
      {question.answers.map((answer, aIndex) => (
        <div key={aIndex} className="answer-row">
          <input
            type="checkbox"
            aria-label={`Antwoord ${aIndex + 1} is juist`}
            checked={question.correct.includes(aIndex)}
            onChange={() => onToggleCorrect(aIndex)}
          />
          <input
            type="text"
            placeholder={`Antwoord ${aIndex + 1}`}
            value={answer}
            onChange={(e) => onAnswerChange(aIndex, e.target.value)}
          />
        </div>
      ))}

      {canRemove && <button onClick={onRemove}>Verwijder vraag</button>}
    </div>
  );
}

export default QuestionEditor;