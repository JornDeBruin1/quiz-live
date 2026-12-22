import Timer from "./Timer";

function QuestionView({ currentQuestion, answeringClosed }) {
  return (
    <div className="screen-page">
      {answeringClosed ? (
        <p>Antwoorden gesloten</p>
      ) : (
        <Timer deadline={currentQuestion.deadline} />
      )}
      <h2>{currentQuestion.text}</h2>
      <ul className="answer-list">
        {currentQuestion.answers.map((answer) => (
          <li key={answer}>{answer}</li>
        ))}
      </ul>
    </div>
  );
}

export default QuestionView;