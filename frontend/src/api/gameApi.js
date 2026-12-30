import { request, ApiError } from "./client";

// Elke functie hoort bij één operationId in api/openapi.yaml

export function createGame(quizId) {
  // Het contract eist een body; {quizId: null} geeft de demo-vragen
  return request("/games", { method: "POST", body: { quizId } });
}

export function getGame(gameCode) {
  return request(`/games/${gameCode}`);
}

export async function getAvatars(gameCode, name) {
  try {
    return await request(`/games/${encodeURIComponent(gameCode)}/avatars?name=${encodeURIComponent(name)}`);
  } catch (error) {
    if (error instanceof ApiError) {
      if (error.status === 404) throw new Error("Geen spel gevonden met deze code. Controleer de code en probeer het opnieuw.", { cause: error });
      if (error.status === 410) throw new Error("Dit spel is al afgelopen.", { cause: error });
      throw new Error("Kon niet meedoen. Probeer het zo opnieuw.", { cause: error });
    }
    throw error;
  }
}

export async function joinGame(gameCode, playerName, avatar) {
  try {
    return await request(`/games/${gameCode}/players`, {
      method: "POST",
      body: { name: playerName, avatar },
    });
  } catch (error) {
    if (error instanceof ApiError) {
      if (error.status === 404) {
        throw new Error("Geen spel gevonden met deze code. Controleer de code en probeer het opnieuw.", {cause: error},);
      }
      if (error.status === 409) {
        throw new Error("Deze naam is al in gebruik in dit spel. Kies een andere naam.", {cause: error},);
      }
      if (error.status === 422) {
        throw new Error("Deze avatar is net gekozen. Kies een andere.", { cause: error });
      }
      if (error.status === 410) {
        throw new Error("Dit spel is al afgelopen.", {cause: error},);
      }
      throw new Error("Kon niet meedoen. Probeer het zo opnieuw.", { cause: error });
    }
    throw error;
  }
}

export function startNextQuestion(gameCode) {
  return request(`/games/${gameCode}/next-question`, { method: "POST" });
}

export function submitAnswer(gameCode, playerToken, answers, joker) {
  return request(`/games/${gameCode}/answer`, {
    method: "POST",
    body: { playerToken, answers, joker },
  });
}

export function closeAnswers(gameCode) {
  return request(`/games/${gameCode}/close-answers`, { method: "POST" });
}

export function showResults(gameCode) {
  return request(`/games/${gameCode}/show-results`, { method: "POST" });
}

export function showStandings(gameCode) {
  return request(`/games/${gameCode}/show-standings`, { method: "POST" });
}

export function getPlayerSession(gameCode, playerToken) {
  return request(`/games/${gameCode}/players/session`, {
    headers: { "X-Player-Token": playerToken },
  });
}

export function removePlayer(gameCode, name) {
  return request(`/games/${gameCode}/players?name=${encodeURIComponent(name)}`, { method: "DELETE" });
}
