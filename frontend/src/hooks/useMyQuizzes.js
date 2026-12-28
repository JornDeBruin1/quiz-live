import { useEffect, useState } from "react";
import { listMyQuizzes, deleteQuiz } from "../api/quizApi";

export function useMyQuizzes() {
  const [quizzes, setQuizzes] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    let cancelled = false;
    listMyQuizzes()
      .then((data) => { if (!cancelled) setQuizzes(data); })
      .catch((err) => { if (!cancelled) setError(err); })
      .finally(() => { if (!cancelled) setLoading(false); });
    return () => { cancelled = true; };
  }, []);

  async function remove(quiz) {
    if (!window.confirm(`Quiz "${quiz.title}" definitief verwijderen?`)) return;
    try {
      await deleteQuiz(quiz.id);
      setQuizzes((prev) => prev.filter((q) => q.id !== quiz.id));
    } catch {
      window.alert("Verwijderen mislukt.");
    }
  }

  return { quizzes, loading, error, remove };
}