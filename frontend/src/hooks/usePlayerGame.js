import { useCallback, useRef, useState } from "react";
import useGameSocket from "../useGameSocket";
import { getPlayerSession, submitAnswer } from "../api/gameApi";
import { ApiError } from "../api/client";


function usePlayerGame(gameCode, playerToken, onInvalidSession) {
  const [currentQuestion, setCurrentQuestion] = useState(null);
  const [selectedAnswers, setSelectedAnswers] = useState([]);
  const [questionResult, setQuestionResult] = useState(null);
  const [gameFinished, setGameFinished] = useState(false);
  const [answerFailed, setAnswerFailed] = useState(false);
  const [answeringClosed, setAnsweringClosed] = useState(false);
  const [finalStandings, setFinalStandings] = useState(null);
  const [hasAnswered, setHasAnswered] = useState(false);
  const [categoryIntro, setCategoryIntro] = useState(null);
  const [jokersLeft, setJokersLeft] = useState(0);
  const [restoring, setRestoring] = useState(true);
  const [restoreError, setRestoreError] = useState(null);
  const readyRef = useRef(false);
  const pendingEventsRef = useRef([]);
  const recoveryIdRef = useRef(0);
  const applySnapshot = useCallback((snapshot) => {
  setCurrentQuestion(snapshot.currentQuestion);
  setJokersLeft(snapshot.jokersLeft ?? 0);
  setSelectedAnswers(snapshot.selectedAnswers);
  setHasAnswered(snapshot.hasAnswered);
  setQuestionResult(snapshot.questionResult);
  setGameFinished(snapshot.gameState === "GAME_FINISHED");
  setAnsweringClosed(snapshot.gameState === "QUESTION_ENDED");
  setFinalStandings(snapshot.finalStandings);
  setAnswerFailed(false);
}, []);

const applyEvent = useCallback((event) => {
  if (event.type === "CATEGORY_STARTED") setCategoryIntro(event.payload);
  if (event.type === "GAME_FINISHED") setCategoryIntro(null);

  if (event.type === "QUESTION_STARTED") {
    setCategoryIntro(null);
    setCurrentQuestion(event.payload);
    setSelectedAnswers([]);
    setHasAnswered(false);
    setQuestionResult(null);
    setAnsweringClosed(false);
    setAnswerFailed(false);
  }

  if (event.type === "ANSWERING_CLOSED") {
    setAnsweringClosed(true);
  }

  if (event.type === "QUESTION_ENDED") {
    setQuestionResult(event.payload);
  }

  if (event.type === "GAME_FINISHED") {
    setFinalStandings(event.payload);
    setGameFinished(true);
  }
}, []);

const handleGameEvent = useCallback((event) => {
  if (!readyRef.current) {
    pendingEventsRef.current.push(event);
    return;
  }
  applyEvent(event);
}, [applyEvent]);

const restoreSession = useCallback(async () => {
  const recoveryId = ++recoveryIdRef.current;
  readyRef.current = false;
  pendingEventsRef.current = [];
  setRestoring(true);
  setRestoreError(null);

  try {
    const snapshot = await getPlayerSession(gameCode, playerToken);
    if (recoveryId !== recoveryIdRef.current) return;

    applySnapshot(snapshot);
    readyRef.current = true;

    for (const event of pendingEventsRef.current) {
      applyEvent(event);
    }
    pendingEventsRef.current = [];
  } catch (error) {
    if (recoveryId !== recoveryIdRef.current) return;

    if (error instanceof ApiError && error.status === 404) {
      onInvalidSession();
      return;
    }

    console.error("Spelsessie herstellen mislukt:", error);
    setRestoreError("Je spelsessie kon niet worden hersteld. Probeer het opnieuw.");
  } finally {
    if (recoveryId === recoveryIdRef.current) {
      setRestoring(false);
    }
  }
}, [gameCode, playerToken, onInvalidSession, applySnapshot, applyEvent]);

// Verwijderd door de host? Dan geeft herstellen 404 en volgt het meedoen-scherm
const handleSocketEvent = useCallback((event) => {
  if (event.type === "PLAYER_REMOVED") void restoreSession();
  else handleGameEvent(event);
}, [restoreSession, handleGameEvent]);

const socketConnected = useGameSocket(gameCode, handleSocketEvent, restoreSession);

  async function handleAnswer(answers, joker = false) {
  if (!readyRef.current || hasAnswered || questionResult || answeringClosed) return;

  setSelectedAnswers(answers);
  setHasAnswered(true);

    try {
      await submitAnswer(gameCode, playerToken, answers, joker);
      if (joker) setJokersLeft((left) => left - 1);
    } catch (error) {
      // De server weigert bijvoorbeeld een antwoord na de deadline,
      // of de verbinding is weg. Zo weet de speler dat het niet telde.
      console.error("Antwoord versturen mislukt:", error);
      setAnswerFailed(true);
    }
  }

  return {
    currentQuestion,
    selectedAnswers,
    questionResult,
    gameFinished,
    answerFailed,
    answeringClosed,
    finalStandings,
    hasAnswered,
    restoring,
    restoreError,
    retryRecovery: restoreSession,
    handleAnswer,
    socketConnected,
    categoryIntro,
    jokersLeft,
  };
}

export default usePlayerGame;