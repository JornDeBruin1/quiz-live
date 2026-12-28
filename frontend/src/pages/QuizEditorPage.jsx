import { useNavigate, useSearchParams } from "react-router-dom";
import useQuizEditor from "../hooks/useQuizEditor";
import QuestionEditor from "../components/QuestionEditor";
import { useState } from "react";
import { readQuizFile } from "../api/quizFile";
import { describeGameError } from "../api/GameErrors";

// key: wisselen tussen bewerken en nieuw begint met een leeg formulier
function QuizEditorPage() {
  const [searchParams] = useSearchParams();
  const quizId = searchParams.get("quizId");
  return <QuizEditor key={quizId ?? "new"} quizId={quizId} />;
}

function QuizEditor({ quizId }) {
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
    updateQuestion,
    moveQuestion,
    loading,
    loadFailed,
  } = useQuizEditor(quizId);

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
      const id = await save();
      navigate(quizId ? "/my-quizzes" : `/host?quizId=${id}`);
    } catch (err) {
      setError(describeGameError(err));
      setSaving(false);
    }
  }

  if (loadFailed) return <p className="error" role="alert">Kon de quiz niet laden.</p>;
  if (loading) return <p role="status">Quiz laden...</p>;

  const categories = [...new Set(questions.map((q) => q.category.trim()).filter(Boolean))];

  return (
    <div className="quiz-editor">
      <h1>{quizId ? "Quiz bewerken" : "Nieuwe quiz maken"}</h1>
      <datalist id="categories">
        {categories.map((c) => <option key={c} value={c} />)}
      </datalist>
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
            onChange={(changes) => updateQuestion(qIndex, changes)}
            onMoveUp={qIndex > 0 ? () => moveQuestion(qIndex, -1) : null}
            onMoveDown={qIndex < questions.length - 1 ? () => moveQuestion(qIndex, 1) : null}
          />
        ))}

      <button className="secondary" onClick={addNewQuestion}>+ Vraag toevoegen</button>
      <button onClick={handleSave} disabled={saving}>
        {saving ? "Bezig met opslaan..." : quizId ? "Wijzigingen opslaan" : "Quiz opslaan en spel starten"}
      </button>
      {error && <p className="error" role="alert">{error}</p>}
    </div>
  );
}

export default QuizEditorPage;