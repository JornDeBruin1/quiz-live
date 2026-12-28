function QuestionEditor({
  question,
  number,
  canRemove,
  onTextChange,
  onAnswerChange,
  onCorrectAnswerChange,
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

      {question.answers.map((answer, aIndex) => (
        <input
          key={aIndex}
          type="text"
          placeholder={`Antwoord ${aIndex + 1}`}
          value={answer}
          onChange={(e) => onAnswerChange(aIndex, e.target.value)}
        />
      ))}

      <select
        value={question.correctAnswer}
        onChange={(e) => onCorrectAnswerChange(e.target.value)}
      >
        <option value="">Kies het juiste antwoord</option>
        {question.answers.map(
          (answer, aIndex) =>
            answer && (
              <option key={aIndex} value={answer}>
                {answer}
              </option>
            )
        )}
      </select>

      {canRemove && <button onClick={onRemove}>Verwijder vraag</button>}
    </div>
  );
}

export default QuestionEditor;