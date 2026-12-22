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

  const applySnapshot = useCallback((snapshot) => {
    setGame(snapshot);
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
    if (event.type === "PLAYER_JOINED" || event.type === "ANSWER_SUBMITTED") {
      setGame(event.payload);
    }

    if (event.type === "QUESTION_STARTED") {
      setCurrentQuestion(event.payload);
      setQuestionResult(null);
      setFinalStandings(null);
      setAnsweringClosed(false);
    }

    if (event.type === "ANSWERING_CLOSED") {
      setAnsweringClosed(true);
    }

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
    socketConnected,
  };
}

export default useScreenState;