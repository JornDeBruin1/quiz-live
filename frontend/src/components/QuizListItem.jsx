import { Link } from "react-router-dom";
import { exportQuiz } from "../api/quizFile";

export default function QuizListItem({ quiz, onDelete }) {
  const title = quiz.title?.trim() || "(zonder titel)";
  const count = quiz.questions.length;

  return (
    <li>
      <div className="quiz-info">
        <strong>{title}</strong>
        <span>{count} {count === 1 ? "vraag" : "vragen"}</span>
      </div>
      <div className="quiz-actions">
        <Link to={`/quiz-editor?quizId=${quiz.id}`} className="quiz-edit">Bewerken</Link>
        <button type="button" className="secondary" onClick={() => onDelete(quiz)}>Verwijderen</button>
        <button type="button" className="secondary" onClick={() => exportQuiz(quiz).catch(() => window.alert("Exporteren mislukt: een mediabestand kon niet worden opgehaald."))}>Exporteren</button>
        <Link to={`/host?quizId=${quiz.id}`} className="button-link">Spel starten</Link>
      </div>
    </li>
  );
}