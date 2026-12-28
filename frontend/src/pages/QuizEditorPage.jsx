import { useNavigate } from "react-router-dom";
import useQuizEditor from "../hooks/useQuizEditor";
import QuestionEditor from "../components/QuestionEditor";
import { useState } from "react";
import { readQuizFile } from "../api/quizFile";
import { describeGameError } from "../api/GameErrors";

function QuizEditorPage() {
  const navigate = useNavigate();
  const {
    title,
    setTitle,
    questions,
    updateQuestionText,
    updateAnswer,
    toggleCorrect,
    updateFile,
    updateOrder,
    makeTrueFalse,
    addNewQuestion,
    removeQuestion,
    validate,
    save,
    loadQuiz,
  } = useQuizEditor();

  const [error, setError] = useState(null);
  const [saving, setSaving] = useState(false);

  async function handleImport(event) {
    const input = event.target;
    const file = input.files[0];
    if (!file) return;
    const filled = title !== "" || questions.some((q) => q.text !== "");
    try {
      const quiz = await readQuizFile(file);
      if (!filled || window.confirm("Ingevulde vragen vervangen?")) loadQuiz(quiz);
      setError(null);
    } catch {
      setError("Dit is geen geldig quizbestand.");
    }
    input.value = "";
  }

  async function handleSave() {
    const problem = validate();
    if (problem) {
      setError(problem);
      return;
    }

    setError(null);
    setSaving(true);
    try {
      const quizId = await save();
      navigate(`/host?quizId=${quizId}`);
    } catch (err) {
      setError(describeGameError(err));
      setSaving(false);
    }
  }

  return (
    <div className="quiz-editor">
      <h1>Nieuwe quiz maken</h1>
      <label>
        Quiz importeren (JSON)
        <input type="file" accept=".json,application/json" onChange={handleImport} />
      </label>
      <input
        type="text"
        placeholder="Titel van de quiz"
        value={title}
        onChange={(e) => setTitle(e.target.value)}
      />

        {questions.map((question, qIndex) => (
          <QuestionEditor
            key={question.id}
            question={question}
            number={qIndex + 1}
            canRemove={questions.length > 1}
            onTextChange={(text) => updateQuestionText(qIndex, text)}
            onAnswerChange={(aIndex, text) => updateAnswer(qIndex, aIndex, text)}
            onToggleCorrect={(aIndex) => toggleCorrect(qIndex, aIndex)}
            onFileChange={(file) => updateFile(qIndex, file)}
            onOrderChange={(order) => updateOrder(qIndex, order)}
            onRemove={() => removeQuestion(qIndex)}
            onTrueFalse={() => makeTrueFalse(qIndex)}
          />
        ))}

      <button className="secondary" onClick={addNewQuestion}>+ Vraag toevoegen</button>
      <button onClick={handleSave} disabled={saving}>
        {saving ? "Bezig met opslaan..." : "Quiz opslaan en spel starten"}
      </button>
      {error && <p className="error" role="alert">{error}</p>}
    </div>
  );
}

export default QuizEditorPage;