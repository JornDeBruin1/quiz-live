import { useState } from "react";
import { joinGame } from "./api/gameApi";

function JoinScreen({ onJoined }) {
  const [gameCode, setGameCode] = useState(
      () => new URLSearchParams(window.location.search).get("code") ?? ""
  );
  const [playerName, setPlayerName] = useState("");
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setError(null);
    setLoading(true);

    try {
      const player = await joinGame(gameCode, playerName);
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
        <button type="submit" disabled={loading}>
          {loading ? "Bezig..." : "Join"}
        </button>
      </form>
      {error && <p className="error" role="alert">{error}</p>}
    </div>
  );
}

export default JoinScreen;