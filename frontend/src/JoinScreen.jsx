import { useState } from "react";
import { getAvatars, joinGame } from "./api/gameApi";
import Avatar from "./components/Avatar";
import { AVATARS } from "./utils/avatars";

function JoinScreen({ onJoined }) {
  const [gameCode, setGameCode] = useState(
      () => new URLSearchParams(window.location.search).get("code") ?? ""
  );
  const [playerName, setPlayerName] = useState("");
  const [avatar, setAvatar] = useState("");
  // null = stap 1 (code en naam); anders de lijst met bezette avatars
  const [taken, setTaken] = useState(null);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(false);

  async function join(chosen) {
    onJoined(await joinGame(gameCode, playerName, chosen), gameCode);
  }

  // Haalt de bezette avatars op; zijn ze allemaal weg, dan meedoen met het gast-icoon
  async function showAvatars() {
    const result = await getAvatars(gameCode, playerName);
    if (result.nameTaken) {
      setTaken(null);
      throw new Error("Deze naam is al in gebruik in dit spel. Kies een andere naam.");
    }
    if (AVATARS.every((a) => result.taken.includes(a.id))) {
      await join("gast");
      return;
    }
    setTaken(result.taken);
    setAvatar((current) => (result.taken.includes(current) ? "" : current));
  }

  async function handleSubmit(event) {
    event.preventDefault();
    if (!playerName.trim() || !gameCode.trim()) {
      setError("Vul de gamecode en je naam in.");
      return;
    }
    if (taken && !avatar) {
      setError("Kies eerst een avatar.");
      return;
    }
    setError(null);
    setLoading(true);

    try {
      if (taken) await join(avatar);
      else await showAvatars();
    } catch (err) {
      setError(err.message);
      // Iemand was net eerder: lijst verversen
      if (err.cause?.status === 422) await showAvatars().catch(() => {});
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="join-screen">
      <h1>PubQuiz</h1>
      <form onSubmit={handleSubmit}>
        {!taken ? (
          <>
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
              maxLength={20}
              aria-label="Jouw naam"
              placeholder="Jouw naam"
              value={playerName}
              onChange={(e) => setPlayerName(e.target.value)}
            />
            <button type="submit" disabled={loading}>
              {loading ? "Bezig..." : "Join"}
            </button>
          </>
        ) : (
          <>
            <fieldset className="avatar-picker">
              <legend>Kies je avatar, {playerName}</legend>
              {AVATARS.map((a) => (
                <label key={a.id} className={taken.includes(a.id) ? "taken" : undefined}>
                  <input type="radio" name="avatar" disabled={taken.includes(a.id)}
                    aria-label={taken.includes(a.id) ? `${a.name} (bezet)` : a.name}
                    checked={avatar === a.id} onChange={() => { setAvatar(a.id); setError(null); }} />
                  <Avatar id={a.id} />
                </label>
              ))}
            </fieldset>
            <div className="picker-actions">
              <button type="button" className="secondary" onClick={() => { setTaken(null); setError(null); }}>
                Terug
              </button>
              <button type="submit" disabled={loading || !avatar}>
                {loading ? "Bezig..." : "Meedoen"}
              </button>
            </div>
          </>
        )}
      </form>
      {error && <p className="error" role="alert">{error}</p>}
    </div>
  );
}

export default JoinScreen;
