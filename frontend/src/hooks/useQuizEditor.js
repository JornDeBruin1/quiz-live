import { useState } from "react";
import { createQuiz, addQuestion, uploadMedia } from "../api/quizApi";

// Zelfde grens als in application.properties
const MAX_FILE_BYTES = 50 * 1024 * 1024;

// Vaste id per vraag: anders schuift het gekozen bestand mee bij het verwijderen van een vraag
let nextId = 0;

function emptyQuestion() {
  return { id: nextId++, file: null, text: "", answers: ["", "", "", ""], correct: [], order: false };
}


// Formulierstate en opslaan van de quiz-editor. De pagina toont alleen.
function useQuizEditor() {
  const [title, setTitle] = useState("");
  const [questions, setQuestions] = useState([emptyQuestion()]);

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
      while (!isTrueFalse && answers.length < 4) answers.push("");
      return {
        ...emptyQuestion(),
        text: q.text,
        file: q.file ?? null,
        answers,
        order: q.order === true,
        correct: q.order ? [] : q.correctAnswers.map((a) => answers.indexOf(a)).filter((i) => i >= 0),
        mediaType: q.mediaType ?? undefined,
        mediaUrl: q.mediaUrl ?? undefined,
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
      mediaType: q.mediaType,
      mediaUrl: q.mediaUrl,
      text: q.text.trim(),
      answers: q.answers.map((a) => a.trim()).filter((a) => a !== ""),
      order: q.order,
      // correct bevat de nummers van de aangevinkte velden
      correctAnswers: (q.order ? q.answers : q.correct.map((i) => q.answers[i]))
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
      if (q.text === "") {
        return `Vraag ${n} heeft nog geen vraagtekst.`;
      }
      if (q.answers.length < 2) {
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
    // Eerst alle bestanden: mislukt een upload, dan ontstaat er geen halve quiz
    const prepared = [];
    for (const { file, ...question } of cleanQuestions()) {
      const media = file ? await uploadMedia(file) : {};
      // Zonder nieuw bestand blijft de media uit een import staan
      prepared.push({ ...question, ...media });
    }

    const quiz = await createQuiz(title.trim());

    for (const question of prepared) {
      await addQuestion(quiz.id, question);
    }

    return quiz.id;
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
  };

}

export default useQuizEditor;