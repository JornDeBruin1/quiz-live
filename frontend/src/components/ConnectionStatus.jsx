import { useState } from "react";

// Meldt alleen een verbroken verbinding, niet het eerste verbinden
function ConnectionStatus({ connected }) {
  const [wasConnected, setWasConnected] = useState(false);
  if (connected && !wasConnected) setWasConnected(true);
  if (connected || !wasConnected) return null;
  return <p className="connection-lost" role="status">Verbinding verbroken. Opnieuw verbinden...</p>;
}

export default ConnectionStatus;
