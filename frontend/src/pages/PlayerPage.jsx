import { useCallback, useState } from "react";
import { Link } from "react-router-dom";
import JoinScreen from "../JoinScreen";
import PlayerGame from "./PlayerGame";
import {
  clearPlayerSession,
  loadPlayerSession,
  savePlayerSession,
} from "../api/playerSession";

function PlayerPage() {
  const [session, setSession] = useState(() => {
    const saved = loadPlayerSession();
    const code = new URLSearchParams(window.location.search).get("code");
    return code && saved?.gameCode !== code ? null : saved;
  });
  const [notice, setNotice] = useState(null);

  function handleJoined(player, gameCode) {
    const nextSession = {
      gameCode,
      player: { name: player.name, token: player.token },
    };

    setSession(nextSession);
    setNotice(null);

    try {
      savePlayerSession(nextSession);
    } catch (error) {
      console.error("Could not save player session:", error);
      setNotice("Je sessie kan niet worden bewaard voor een paginaverversing.");
    }
  }

  const handleInvalidSession = useCallback(() => {
    clearPlayerSession();
    setSession(null);
    setNotice("Je vorige spelsessie is verlopen. Doe opnieuw mee.");
  }, []);

  function handleLeave() {
    clearPlayerSession();
    // Anders vult het meedoen-scherm de oude spelcode weer in
    window.history.replaceState(window.history.state, "", window.location.pathname);
    setSession(null);
  }

  return (
    <div className="player-page">
      {notice && <p role="status">{notice}</p>}
      {session ? (
        <PlayerGame
          gameCode={session.gameCode}
          playerName={session.player.name}
          avatar={session.player.avatar}
          playerToken={session.player.token}
          onInvalidSession={handleInvalidSession}
          onLeave={handleLeave}
        />
      ) : (
        <>
          <JoinScreen onJoined={handleJoined} />
          {/* Alleen vóór het meedoen: tijdens een spel tik je jezelf er zo niet uit */}
          <Link to="/" className="back-link">← Terug naar start</Link>
        </>
      )}
    </div>
  );
}

export default PlayerPage;