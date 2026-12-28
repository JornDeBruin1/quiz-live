import { BACKEND_URL } from "../config";

function MediaPlayer({ type, url }) {
  if (!type || !url) return null;

  // De database bewaart alleen het pad; het bestand staat bij de backend
  const src = `${BACKEND_URL}${url}`;

  if (type === "image") {
    return <img className="question-media" src={src} alt="" />;
  }
  if (type === "audio") {
    return <audio src={src} controls autoPlay />;
  }
  return <video className="question-media" src={src} controls autoPlay />;
}

export default MediaPlayer;