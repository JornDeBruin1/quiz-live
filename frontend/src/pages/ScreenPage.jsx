import CategoryView from "../components/CategoryView";
import ConnectionStatus from "../components/ConnectionStatus";
import { useParams } from "react-router-dom";
import useScreenState from "../hooks/useScreenState";
import LobbyView from "../components/LobbyView";
import QuestionView from "../components/QuestionView";
import ResultView from "../components/ResultView";
import FinalStandingsView from "../components/FinalStandingsView";

function ScreenPage() {
  const { gameCode } = useParams();
  const { game, error, currentQuestion, questionResult, finalStandings, answeringClosed, categoryIntro, showStandings, socketConnected } = useScreenState(gameCode);

  if (error && !game) {
    return <p>Spel niet gevonden voor gamecode {gameCode}</p>;
  }

  if (!game) {
    return <p>Laden...</p>;
  }

  function view() {
  if (finalStandings) {
    return <FinalStandingsView standings={finalStandings} />;
  }

  if (!currentQuestion) {
    return <LobbyView gameCode={gameCode} players={game.players} />;
  }

  if (questionResult) {
    return <ResultView questionResult={questionResult} isOrder={currentQuestion.order} isOpen={currentQuestion.open} isEstimate={currentQuestion.estimate} showStandings={showStandings} gameCode={gameCode} answers={currentQuestion.answers} />;
  }

  return (
    <QuestionView
      currentQuestion={currentQuestion}
      questionNumber={game.currentQuestionIndex + 1}
      answeringClosed={answeringClosed}
    />
  );
  }

  return (
    <>
      <ConnectionStatus connected={socketConnected} />
      {categoryIntro ? <CategoryView {...categoryIntro} /> : view()}
    </>
  );
}
export default ScreenPage;