import MediaPreview from "./MediaPreview";

function QuestionEditor({
  onChange,
  onMoveUp,
  onMoveDown,
  question,
  number,
  canRemove,
  onTextChange,
  onAnswerChange,
  onToggleCorrect,
  onFileChange,
  onRemove,
  onOrderChange,
  onTrueFalse,
}) {
  return (
    <div className="question-editor">
      <h3>Vraag {number}</h3>
      <div className="move-buttons">
        <button type="button" className="secondary" disabled={!onMoveUp} onClick={onMoveUp}>↑ Omhoog</button>
        <button type="button" className="secondary" disabled={!onMoveDown} onClick={onMoveDown}>↓ Omlaag</button>
      </div>
      <input
        type="text"
        list="categories"
        placeholder="Categorie, bijv. Sport (niet verplicht)"
        maxLength={100}
        value={question.category}
        onChange={(e) => onChange({ category: e.target.value, categoryImage: undefined, categoryFile: null })}
      />
      <label>
        {question.category.trim()
          ? "Afbeelding voor deze categorie (een keer kiezen is genoeg)"
          : "Afbeelding voor de categorie (vul eerst hierboven een categorie in)"}
        <input type="file" accept="image/jpeg,image/png,image/gif,image/webp"
          disabled={!question.category.trim()}
          onChange={(e) => onChange({ categoryFile: e.target.files[0] ?? null })} />
        <MediaPreview file={question.categoryFile} url={question.categoryImage} type="image" />
      </label>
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
      <MediaPreview file={question.file} url={question.mediaUrl} type={question.mediaType} />
      {(question.file || question.mediaUrl) && (
        <button type="button" className="secondary"
          onClick={(e) => {
            e.currentTarget.parentElement.querySelector('input[accept*="audio"]').value = "";
            onChange({ file: null, mediaUrl: undefined, mediaType: undefined });
          }}>
          Media verwijderen
        </button>
      )}
      <button type="button" className="secondary" onClick={onTrueFalse}>
        Waar / niet waar
      </button>
      <label>
        <input type="checkbox" checked={question.order}
          onChange={(e) => {
            if (question.estimate || question.open) onChange({ estimate: false, open: false, answers: ["", "", "", ""], correct: [] });
            onOrderChange(e.target.checked);
          }} />
        Volgordevraag
      </label>
      <label>
        <input type="checkbox" checked={question.estimate}
          onChange={(e) => onChange({
            estimate: e.target.checked, open: false, order: false, correct: [],
            answers: e.target.checked ? [""] : ["", "", "", ""],
          })} />
        Schattingsvraag
      </label>
      <label>
        <input type="checkbox" checked={question.open}
          onChange={(e) => onChange({
            open: e.target.checked, estimate: false, order: false, correct: [],
            answers: ["", "", "", ""],
          })} />
        Open vraag (speler typt zelf)
      </label>
      {question.open ? (
        <>
          <p>Hoofdletters, accenten, spaties en leestekens tellen niet mee. Tikfouten wel.</p>
          {question.answers.map((answer, aIndex) => (
            <input key={aIndex} type="text" maxLength={100}
              placeholder={aIndex === 0 ? "Het juiste antwoord" : "Ook goed (niet verplicht)"}
              value={answer} onChange={(e) => onAnswerChange(aIndex, e.target.value)} />
          ))}
        </>
      ) : question.estimate ? (
        <>
          <input type="text" inputMode="decimal" placeholder="Het juiste getal"
            value={question.answers[0]} onChange={(e) => onAnswerChange(0, e.target.value)} />
          <input type="text" inputMode="decimal" aria-label="Marge"
            placeholder="Marge, bijv. 10 = 10 te hoog of te laag mag (niet verplicht)"
            value={question.margin} onChange={(e) => onChange({ margin: e.target.value })} />
        </>
      ) : (
        <>
      <p>{question.order ? "Vul in de juiste volgorde in" : "Vink de juiste antwoorden aan"}</p>
      {question.answers.map((answer, aIndex) => (
        <div key={aIndex} className="answer-row">
          {!question.order && (
            <input
              type="checkbox"
              aria-label={`Antwoord ${aIndex + 1} is juist`}
              checked={question.correct.includes(aIndex)}
              onChange={() => onToggleCorrect(aIndex)}
            />
          )}
          <input
            type="text"
            placeholder={`Antwoord ${aIndex + 1}`}
            value={answer}
            onChange={(e) => onAnswerChange(aIndex, e.target.value)}
          />
        </div>
      ))}
        </>
      )}

      <div>
        <textarea
          aria-label="Toelichting bij het antwoord"
          placeholder="Toelichting bij het antwoord (niet verplicht)"
          maxLength={1000}
          rows={3}
          value={question.explanation}
          onChange={(e) => onChange({ explanation: e.target.value })}
        />
        <label>
          Audio, video of afbeelding bij het antwoord (niet verplicht)
          <input
            type="file"
            accept="image/jpeg,image/png,image/gif,image/webp,audio/mpeg,audio/wav,audio/ogg,audio/mp4,audio/x-m4a,video/mp4,video/webm"
            onChange={(e) => onChange({ explanationFile: e.target.files[0] ?? null })}
          />
        </label>
        <MediaPreview file={question.explanationFile} url={question.explanationMediaUrl}
          type={question.explanationMediaType} />
        {(question.explanationFile || question.explanationMediaUrl) && (
          <button type="button" className="secondary"
            onClick={(e) => {
              e.currentTarget.parentElement.querySelector('input[type="file"]').value = "";
              onChange({ explanationFile: null, explanationMediaUrl: undefined, explanationMediaType: undefined });
            }}>
            Media bij antwoord verwijderen
          </button>
        )}
      </div>

      {canRemove && <button onClick={onRemove}>Verwijder vraag</button>}
    </div>
  );
}

export default QuestionEditor;