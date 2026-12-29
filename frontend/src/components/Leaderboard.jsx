import Avatar from "./Avatar";
import { useEffect, useLayoutEffect, useRef, useState } from "react";
import { sortStandings } from "../utils/standings";

// Vorige stand per spel, blijft bewaard tussen de vragen
const history = new Map();

function Leaderboard({ gameCode, players, limit = 5 }) {
  const [before] = useState(() => history.get(gameCode));
  const [showNew, setShowNew] = useState(!before);
  const nodes = useRef(new Map());
  const tops = useRef(new Map());

  // Eerst even de oude stand tonen, daarna wisselen
  useEffect(() => {
    history.set(gameCode, players);
    const timer = setTimeout(() => setShowNew(true), 1200);
    return () => clearTimeout(timer);
  }, [gameCode, players]);

  const rows = sortStandings(showNew ? players : before).slice(0, limit);

  // Laat elke rij van zijn oude plek naar zijn nieuwe plek schuiven
  useLayoutEffect(() => {
    const still = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    const next = new Map();
    nodes.current.forEach((el, name) => {
      if (!el) return;
      const top = el.offsetTop;
      const old = tops.current.get(name);
      next.set(name, top);
      if (still || tops.current.size === 0) return;
      if (old === undefined) {
        el.animate([{ opacity: 0 }, { opacity: 1 }], 600);
      } else if (old !== top) {
        el.animate(
          [{ transform: `translateY(${old - top}px)` }, { transform: "none" }],
          { duration: 800, easing: "cubic-bezier(.3,1.3,.5,1)" }
        );
      }
    });
    tops.current = next;
  });

  return (
    <ol className="leaderboard">
      {rows.map((player) => (
        <li key={player.name} ref={(el) => nodes.current.set(player.name, el)}>
          <span className="name"><Avatar id={player.avatar} />{player.name}</span>
          <span>{player.score} punten</span>
        </li>
      ))}
    </ol>
  );
}

export default Leaderboard;
