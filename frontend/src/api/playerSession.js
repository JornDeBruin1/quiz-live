const KEY = "pubquiz_player_session";

export function loadPlayerSession() {
  const stored = sessionStorage.getItem(KEY);
  if (stored === null) return null;

  try {
    const session = JSON.parse(stored);
    if (
      typeof session?.gameCode === "string" &&
      typeof session?.player?.name === "string" &&
      typeof session?.player?.token === "string"
    ) {
      return session;
    }
  } catch (error) {
    if (!(error instanceof SyntaxError)) throw error;
    console.error("Saved player session is invalid:", error);
  }

  console.error("Clearing invalid saved player session.");
  sessionStorage.removeItem(KEY);
  return null;
}

export function savePlayerSession(session) {
  sessionStorage.setItem(KEY, JSON.stringify(session));
}

export function clearPlayerSession() {
  sessionStorage.removeItem(KEY);
}