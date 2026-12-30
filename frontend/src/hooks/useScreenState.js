import { useCallback, useEffect, useState } from "react";
import useGameSocket from "../useGameSocket";
import { getGame } from "../api/gameApi";

function useScreenState(gameCode) {
  const [game, setGame] = useState(null);
  const [error, setError] = useState(null);
  const [currentQuestion, setCurrentQuestion] = useState(null);
  const [questionResult, setQuestionResult] = useState(null);
  const [finalStandings, setFinalStandings] = useState(null);
  const [answeringClosed, setAnsweringClosed] = useState(false);

  const [showStandings, setShowStandings] = useState(false);
  const [categoryIntro, setCategoryIntro] = useState(null);

  const applySnapshot = useCallback((snapshot) => {
    setGame(snapshot);
    if (snapshot.gameState === "QUESTION_ACTIVE") setCategoryIntro(null);
    setCurrentQuestion(snapshot.currentQuestion ?? null);
    setQuestionResult(snapshot.questionResult ?? null);
    setAnsweringClosed(snapshot.gameState === "QUESTION_ENDED");
    setFinalStandings(
      snapshot.gameState === "GAME_FINISHED" ? snapshot.players : null,
    );
    setError(null);
  }, []);

  const restoreState = useCallback(async () => {
    try {
      applySnapshot(await getGame(gameCode));
    } catch (restoreError) {
      setError(restoreError);
    }
  }, [gameCode, applySnapshot]);

  useEffect(() => {
    void restoreState();
  }, [restoreState]);

  const handleGameEvent = useCallback((event) => {
    if (event.type === "PLAYER_JOINED" || event.type === "ANSWER_SUBMITTED" || event.type === "PLAYER_REMOVED") {
      setGame(event.payload);
    }

    if (event.type === "CATEGORY_STARTED") setCategoryIntro(event.payload);
    if (event.type === "GAME_FINISHED") setCategoryIntro(null);

    if (event.type === "QUESTION_STARTED") {
      setCategoryIntro(null);
      setCurrentQuestion(event.payload);
      // Het event bevat geen vraagnummer, dus tellen we zelf mee
      setGame((previous) => previous && { ...previous, currentQuestionIndex: previous.currentQuestionIndex + 1 });
      setQuestionResult(null);
      setFinalStandings(null);
      setAnsweringClosed(false);
      setShowStandings(false);
    }

    if (event.type === "ANSWERING_CLOSED") {
      setAnsweringClosed(true);
    }

    if (event.type === "STANDINGS_SHOWN") setShowStandings(true);

    if (event.type === "QUESTION_ENDED") {
      setQuestionResult(event.payload);
    }

    if (event.type === "GAME_FINISHED") {
      setCurrentQuestion(null);
      setQuestionResult(null);
      setFinalStandings(event.payload);
    }
  }, []);

  const socketConnected = useGameSocket(
    gameCode,
    handleGameEvent,
    restoreState,
  );

  return {
    game,
    error,
    currentQuestion,
    questionResult,
    finalStandings,
    answeringClosed,
    categoryIntro,
    showStandings,
    socketConnected,
  };
}

export default useScreenState;