import { useCallback, useState } from "react";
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

  return (
    <div className="player-page">
      {notice && <p role="status">{notice}</p>}
      {session ? (
        <PlayerGame
          gameCode={session.gameCode}
          playerName={session.player.name}
          playerToken={session.player.token}
          onInvalidSession={handleInvalidSession}
        />
      ) : (
        <JoinScreen onJoined={handleJoined} />
      )}
    </div>
  );
}

export default PlayerPage;