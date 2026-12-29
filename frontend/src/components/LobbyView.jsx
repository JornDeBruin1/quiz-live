import Avatar from "./Avatar";
import { QRCodeSVG } from "qrcode.react";

function LobbyView({ gameCode, players }) {
  return (
    <div className="screen-page">
      <h1>PubQuiz</h1>
      <p className="muted">Gamecode</p>
      <p className="game-code">{gameCode}</p>
      <div style={{ background: "white", padding: 16, display: "inline-block" }}>
        <QRCodeSVG value={`${window.location.origin}/player?code=${gameCode}`} size={240} />
      </div>
      <h2>Spelers ({players.length})</h2>
      <ul className="player-list">
        {players.map((player) => (
          <li key={player.name}><Avatar id={player.avatar} />{player.name}</li>
        ))}
      </ul>
    </div>
  );
}

export default LobbyView;