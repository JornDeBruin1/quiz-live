import { useEffect, useState } from "react";
import { createPortal } from "react-dom";

// Staat in de header, ver van de antwoordknoppen
function LeaveButton({ onLeave }) {
  const [slot, setSlot] = useState(null);

  useEffect(() => {
    // De header staat pas in de DOM na de eerste render
    // eslint-disable-next-line react-hooks/set-state-in-effect
    setSlot(document.getElementById("player-actions"));
  }, []);

  if (!slot) return null;

  return createPortal(
    <button type="button" className="secondary leave-game"
      onClick={() => window.confirm("Weet je zeker dat je het spel wilt verlaten?") && onLeave()}>
      Verlaten
    </button>,
    slot,
  );
}

export default LeaveButton;
