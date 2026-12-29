import { useEffect, useState } from "react";
import { createQuiz, getQuiz, updateQuiz, uploadMedia } from "../api/quizApi";

// Zelfde grens als in application.properties
const MAX_FILE_BYTES = 50 * 1024 * 1024;

// Vaste id per vraag: anders schuift het gekozen bestand mee bij het verwijderen van een vraag
let nextId = 0;

function emptyQuestion() {
  return { id: nextId++, file: null, text: "", answers: ["", "", "", ""], correct: [], order: false, estimate: false, open: false, margin: "",
    category: "", categoryFile: null, explanation: "", explanationFile: null };
}


// Formulierstate en opslaan van de quiz-editor. De pagina toont alleen.
function useQuizEditor(quizId) {
  const [title, setTitle] = useState("");
  const [questions, setQuestions] = useState([emptyQuestion()]);

  const [loading, setLoading] = useState(Boolean(quizId));
  const [loadFailed, setLoadFailed] = useState(false);

  useEffect(() => {
    if (!quizId) return;
    let cancelled = false;
    getQuiz(quizId)
      .then((quiz) => {
        if (cancelled) return;
        loadQuiz(quiz);
        setLoading(false);
      })
      .catch(() => { if (!cancelled) setLoadFailed(true); });
    return () => { cancelled = true; };
  }, [quizId]);

  function updateQuestion(index, changes) {
    setQuestions((prev) => prev.map((q, i) => (i === index ? { ...q, ...changes } : q)));
  }

  function moveQuestion(index, step) {
    setQuestions((prev) => {
      const next = [...prev];
      [next[index], next[index + step]] = [next[index + step], next[index]];
      return next;
    });
  }

  function updateQuestionText(index, text) {
    setQuestions((prev) =>
      prev.map((q, i) => (i === index ? { ...q, text } : q))
    );
  }

  function updateAnswer(questionIndex, answerIndex, value) {
    setQuestions((prev) =>
      prev.map((q, i) =>
        i !== questionIndex
          ? q
          : {
              ...q,
              answers: q.answers.map((a, j) => (j === answerIndex ? value : a)),
            }
      )
    );
  }

  function toggleCorrect(questionIndex, answerIndex) {
    setQuestions((prev) =>
      prev.map((q, i) =>
        i !== questionIndex
          ? q
          : {
              ...q,
              correct: q.correct.includes(answerIndex)
                ? q.correct.filter((c) => c !== answerIndex)
                : [...q.correct, answerIndex],
            }
      )
    );
  }

  function updateFile(questionIndex, file) {
    setQuestions((prev) =>
      prev.map((q, i) => (i === questionIndex ? { ...q, file } : q))
    );
  }

  function updateOrder(index, order) {
    setQuestions((prev) => prev.map((q, i) => (i === index ? { ...q, order } : q)));
  }

  function makeTrueFalse(index) {
    setQuestions((prev) =>
      prev.map((q, i) => {
        if (i !== index) return q;
        const isTrueFalse = q.answers.join() === "Waar,Niet waar";
        return {
          ...q,
          order: false,
          estimate: false,
          open: false,
          correct: [],
          answers: isTrueFalse ? ["", "", "", ""] : ["Waar", "Niet waar"],
        };
      })
    );
  }

  // Vervangt het formulier door de inhoud van een exportbestand
  function loadQuiz(quiz) {
    setTitle(quiz.title);
    setQuestions(quiz.questions.map((q) => {
      const answers = [...q.answers];
      const isTrueFalse = answers.join() === "Waar,Niet waar";
      while (!q.estimate && !isTrueFalse && answers.length < 4) answers.push("");
      return {
        ...emptyQuestion(),
        text: q.text,
        file: q.file ?? null,
        category: q.category ?? "",
        categoryImage: q.categoryImage ?? undefined,
        categoryFile: q.categoryFile ?? null,
        answers,
        order: q.order === true,
        estimate: q.estimate === true,
        open: q.open === true,
        margin: q.margin ?? "",
        correct: q.order ? [] : q.correctAnswers.map((a) => answers.indexOf(a)).filter((i) => i >= 0),
        mediaType: q.mediaType ?? undefined,
        mediaUrl: q.mediaUrl ?? undefined,
        explanation: q.explanation ?? "",
        explanationFile: q.explanationFile ?? null,
        explanationMediaType: q.explanationMediaType ?? undefined,
        explanationMediaUrl: q.explanationMediaUrl ?? undefined,
      };
    }));
  }

  function addNewQuestion() {
    setQuestions((prev) => [...prev, emptyQuestion()]);
  }

  function removeQuestion(index) {
    setQuestions((prev) => prev.filter((_, i) => i !== index));
  }

  // Spaties weg en lege antwoordvelden eruit, zodat spelers geen lege knoppen zien
  function cleanQuestions() {
    return questions.map((q) => ({
      file: q.file,
      category: q.category.trim() || undefined,
      categoryFile: q.categoryFile,
      categoryImage: q.categoryImage,
      mediaType: q.mediaType,
      mediaUrl: q.mediaUrl,
      explanation: q.explanation.trim() || undefined,
      explanationFile: q.explanationFile,
      explanationMediaType: q.explanationMediaType,
      explanationMediaUrl: q.explanationMediaUrl,
      text: q.text.trim(),
      answers: q.answers.map((a) => a.trim()).filter((a) => a !== ""),
      order: q.order,
      estimate: q.estimate,
      open: q.open,
      margin: q.estimate && q.margin.trim() ? q.margin.trim() : undefined,
      // correct bevat de nummers van de aangevinkte velden
      correctAnswers: (q.order || q.estimate || q.open ? q.answers : q.correct.map((i) => q.answers[i]))
        .map((a) => a.trim()).filter((a) => a !== ""),
    }));
  }

  // Geeft een melding voor de eerste fout, of null als alles klopt
  function validate() {
    if (title.trim() === "") {
      return "Geef de quiz een titel.";
    }

    const cleaned = cleanQuestions();
    for (let i = 0; i < cleaned.length; i++) {
      const q = cleaned[i];
      const n = i + 1;

      if (q.file && q.file.size > MAX_FILE_BYTES) {
        return `Het bestand bij vraag ${n} is groter dan 50 MB.`;
      }
      if (q.explanationFile && q.explanationFile.size > MAX_FILE_BYTES) {
        return `Het bestand bij het antwoord van vraag ${n} is groter dan 50 MB.`;
      }
      if (q.categoryFile && q.categoryFile.size > MAX_FILE_BYTES) {
        return `De categorie-afbeelding bij vraag ${n} is groter dan 50 MB.`;
      }
      if (q.text === "") {
        return `Vraag ${n} heeft nog geen vraagtekst.`;
      }
      if (q.estimate && !/^-?\d+([.,]\d+)?$/.test(q.answers[0] ?? "")) {
        return `Vul bij vraag ${n} het juiste getal in.`;
      }
      if (q.margin && !/^\d+([.,]\d+)?$/.test(q.margin)) {
        return `De marge bij vraag ${n} moet een getal van 0 of hoger zijn.`;
      }
      if (q.open && q.answers.length === 0) {
        return `Vul bij vraag ${n} het juiste antwoord in.`;
      }
      if (!q.estimate && !q.open && q.answers.length < 2) {
        return `Vraag ${n} heeft minstens twee antwoorden nodig.`;
      }
      if (new Set(q.answers).size !== q.answers.length) {
        return `Vraag ${n} heeft twee keer hetzelfde antwoord.`;
      }
      if (q.correctAnswers.length === 0) {
        return `Vink bij vraag ${n} minstens een juist antwoord aan.`;
      }
    }

    return null;
  }

  async function save() {
    const cleaned = cleanQuestions();
    // Een afbeelding per categorie; een nieuw gekozen bestand gaat voor
    const images = {};
    for (const q of cleaned) {
      if (q.category && q.categoryImage) images[q.category] ??= q.categoryImage;
    }
    for (const q of cleaned) {
      if (q.category && q.categoryFile) images[q.category] = (await uploadMedia(q.categoryFile)).mediaUrl;
    }

    // Eerst alle bestanden: mislukt een upload, dan ontstaat er geen halve quiz
    const prepared = [];
    for (const { file, explanationFile, categoryFile, categoryImage, ...question } of cleaned) {
      // Zonder nieuw bestand blijft de bestaande media staan
      const media = file ? await uploadMedia(file) : {};
      if (explanationFile) {
        const { mediaType, mediaUrl } = await uploadMedia(explanationFile);
        question.explanationMediaType = mediaType;
        question.explanationMediaUrl = mediaUrl;
      }
      prepared.push({ ...question, ...media, categoryImage: images[question.category] });
    }

    const id = quizId ?? (await createQuiz(title.trim())).id;
    await updateQuiz(id, title.trim(), prepared);
    return id;
  }

  return {
    title,
    setTitle,
    questions,
    updateQuestionText,
    updateAnswer,
    toggleCorrect,
    updateFile,
    addNewQuestion,
    removeQuestion,
    validate,
    updateOrder,
    save,
    makeTrueFalse,
    loadQuiz,
    updateQuestion,
    moveQuestion,
    loading,
    loadFailed,
  };

}

export default useQuizEditor;