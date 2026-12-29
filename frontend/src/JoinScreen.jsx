import { useState } from "react";
import { joinGame } from "./api/gameApi";
import Avatar from "./components/Avatar";
import { AVATARS } from "./utils/avatars";

function JoinScreen({ onJoined }) {
  const [gameCode, setGameCode] = useState(
      () => new URLSearchParams(window.location.search).get("code") ?? ""
  );
  const [playerName, setPlayerName] = useState("");
  const [avatar, setAvatar] = useState("");
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    if (!avatar) {
      setError("Kies eerst een avatar.");
      return;
    }
    setError(null);
    setLoading(true);

    try {
      const player = await joinGame(gameCode, playerName, avatar);
      onJoined(player, gameCode);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="join-screen">
      <h1>PubQuiz</h1>
      <form onSubmit={handleSubmit}>
        <input
          type="text"
          inputMode="numeric"
          autoComplete="off"
          aria-label="Gamecode"
          placeholder="Gamecode"
          value={gameCode}
          onChange={(e) => setGameCode(e.target.value)}
        />
        <input
          type="text"
          autoComplete="off"
          aria-label="Jouw naam"
          placeholder="Jouw naam"
          value={playerName}
          onChange={(e) => setPlayerName(e.target.value)}
        />
        <fieldset className="avatar-picker">
          <legend>Kies je avatar</legend>
          {AVATARS.map((a) => (
            <label key={a.id}>
              <input type="radio" name="avatar" aria-label={a.name}
                checked={avatar === a.id} onChange={() => setAvatar(a.id)} />
              <Avatar id={a.id} />
            </label>
          ))}
        </fieldset>
        <button type="submit" disabled={loading}>
          {loading ? "Bezig..." : "Join"}
        </button>
      </form>
      {error && <p className="error" role="alert">{error}</p>}
    </div>
  );
}

export default JoinScreen;