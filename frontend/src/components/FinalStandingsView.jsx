import Avatar from "./Avatar";
import Confetti from "./Confetti";
import { rankPlayers } from "../utils/standings";

function FinalStandingsView({ standings }) {
  const top3 = rankPlayers(standings).filter((p) => p.rank <= 3);

  return (
    <div className="screen-page">
      <Confetti />
      <h1>Eindstand</h1>
      <ol className="leaderboard">
        {top3.map((player) => (
          <li key={player.name} style={{ counterSet: `rank ${player.rank}` }}>
            <span className="name"><Avatar id={player.avatar} />{player.name}</span>
            <span>{player.score} punten</span>
          </li>
        ))}
      </ol>
    </div>
  );
}

export default FinalStandingsView;