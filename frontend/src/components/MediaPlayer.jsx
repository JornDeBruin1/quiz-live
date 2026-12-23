function MediaPlayer({ type, url }) {
  if (!type || !url) return null;

  if (type === "image") {
    return <img className="question-media" src={url} alt="" />;
  }
  if (type === "audio") {
    return <audio src={url} controls autoPlay />;
  }
  return <video className="question-media" src={url} controls autoPlay />;
}

export default MediaPlayer;