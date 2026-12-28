import MediaPlayer from "./MediaPlayer";

function QuestionView({ currentQuestion, answeringClosed }) {
  return (
    <div className="screen-page">
      {answeringClosed && <p>Antwoorden gesloten</p>}
      <h2>{currentQuestion.text}</h2>
      <MediaPlayer type={currentQuestion.mediaType} url={currentQuestion.mediaUrl} />
      <ul className="answer-list">
        {currentQuestion.answers.map((answer) => (
          <li key={answer}>{answer}</li>
        ))}
      </ul>
    </div>
  );
}

export default QuestionView;