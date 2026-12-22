import { useCallback, useState } from "react";
import useGameSocket from "../useGameSocket";
import useGame from "./useGame";

function useScreenState(gameCode) {
  const { game, setGame, error } = useGame(gameCode);
  const [currentQuestion, setCurrentQuestion] = useState(null);
  const [questionResult, setQuestionResult] = useState(null);
  const [finalStandings, setFinalStandings] = useState(null);
  const [answeringClosed, setAnsweringClosed] = useState(false);
  const handleGameEvent = useCallback((event) => {
    if (event.type === "PLAYER_JOINED" || event.type === "ANSWER_SUBMITTED") {
      setGame(event.payload);
    }

    if (event.type === "QUESTION_STARTED") {
      setCurrentQuestion(event.payload);
      setQuestionResult(null);
      setAnsweringClosed(false);
    }

    if (event.type === "QUESTION_ENDED") {
      setQuestionResult(event.payload);
    }

    if (event.type === "GAME_FINISHED") {
      setCurrentQuestion(null);
      setQuestionResult(null);
      setFinalStandings(event.payload);
    }

    if (event.type === "ANSWERING_CLOSED") {
      setAnsweringClosed(true);
    }
  }, [setGame]);

  useGameSocket(gameCode, handleGameEvent);

  return { game, error, currentQuestion, questionResult, finalStandings, answeringClosed };
}

export default useScreenState;