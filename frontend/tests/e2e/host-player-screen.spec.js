import { expect, test } from "@playwright/test";

const apiBase = "http://localhost:8080/api";

async function findUnusedGameCode(request, excludedCode) {
  for (let attempt = 0; attempt < 10; attempt += 1) {
    const gameCode = String(Math.floor(100000 + Math.random() * 900000));
    if (gameCode === excludedCode) continue;

    const response = await request.get(`${apiBase}/games/${gameCode}`);
    if (response.status() === 404) return gameCode;
  }

  throw new Error("Could not find an unused game code for the join validation test.");
}

test("host creates a quiz and runs it with a player and screen", async ({
  page,
  browser,
  request,
}) => {
  const username = `e2e-${Date.now()}`;
  const password = "e2e-test-password";
  const quizTitle = `E2E quiz ${Date.now()}`;
  const playerName = `E2E-${Date.now()}`;

  await page.goto("/register");
  await page.getByLabel("Gebruikersnaam").fill(username);
  await page.getByLabel("Wachtwoord").fill(password);
  await page.getByRole("button", { name: "Account maken" }).click();
  await expect(page).toHaveURL(/\/host$/);

  await page.goto("/quiz-editor");
  await page.getByRole("button", { name: "Quiz opslaan en spel starten" }).click();
  await expect(page.getByRole("alert")).toHaveText("Geef de quiz een titel.");

  await page.getByPlaceholder("Titel van de quiz").fill(quizTitle);
  await page.getByPlaceholder("Vraagtekst").fill("Which answer is correct?");
  await page.getByPlaceholder("Antwoord 1").fill("Answer A");
  await page.getByPlaceholder("Antwoord 2").fill("Answer B");
  await page.getByLabel("Antwoord 1 is juist").check();
  await page.getByRole("button", { name: "Quiz opslaan en spel starten" }).click();

  await expect(page.getByText(`Quiz: ${quizTitle}`)).toBeVisible();
  await page.getByRole("button", { name: "Nieuw spel starten" }).click();

  const gameCodeLocator = page.locator(".game-code");
  await expect(gameCodeLocator).toHaveText(/Gamecode: \d{6}/);
  const gameCodeText = await gameCodeLocator.innerText();
  const gameCode = gameCodeText.match(/\d{6}/)?.[0];
  expect(gameCode).toMatch(/^\d{6}$/);

  const screen = await page.context().newPage();
  await screen.goto(`/screen/${gameCode}`);
  await expect(screen.getByRole("heading", { name: "PubQuiz" })).toBeVisible();

  const player = await page.context().newPage();
  await player.goto("/player");
  const unusedCode = await findUnusedGameCode(request, gameCode);
  await player.getByLabel("Gamecode").fill(unusedCode);
  await player.getByLabel("Jouw naam").fill(playerName);
  await player.getByRole("button", { name: "Join" }).click();
  await expect(player.getByRole("alert")).toHaveText(
    "Geen spel gevonden met deze code. Controleer de code en probeer het opnieuw.",
  );

  await player.getByLabel("Gamecode").fill(gameCode);
  await player.getByRole("button", { name: "Join" }).click();
  await player.getByRole("radio", { name: "Het Brein" }).check({ force: true });
  await player.getByRole("button", { name: "Meedoen" }).click();
  await expect(player.getByText("Wachten tot de host de quiz start...")).toBeVisible();

  const duplicateContext = await browser.newContext();
  try {
    const duplicatePlayer = await duplicateContext.newPage();
    await duplicatePlayer.goto("/player");
    await duplicatePlayer.getByLabel("Gamecode").fill(gameCode);
    await duplicatePlayer.getByLabel("Jouw naam").fill(playerName);
    await duplicatePlayer.getByRole("button", { name: "Join" }).click();
    await expect(duplicatePlayer.getByRole("alert")).toHaveText(
      "Deze naam is al in gebruik in dit spel. Kies een andere naam.",
    );
  } finally {
    await duplicateContext.close();
  }

  await expect(page.locator(".player-list")).toContainText(playerName);
  await expect(screen.locator(".player-list")).toContainText(playerName);

  await page.getByRole("button", { name: "Volgende vraag" }).click();
  await expect(player.getByRole("heading", { name: "Which answer is correct?" })).toBeVisible();
  await expect(screen.getByRole("heading", { name: "Which answer is correct?" })).toBeVisible();

  await player.getByRole("button", { name: "Answer A" }).click();
  await expect(player.getByText("Antwoord verstuurd!")).toBeVisible();
  await page.getByRole("button", { name: "Toon resultaten" }).click();

  await expect(player.getByRole("status")).toContainText("Goed!");
  await expect(screen.getByText("Correct antwoord:")).toBeVisible();
  await expect(screen.locator(".correct-answer")).toHaveText("Answer A");
  await page.getByRole("button", { name: "Toon stand" }).click();
  await expect(screen.getByRole("heading", { name: "Stand:" })).toBeVisible();

  await page.getByRole("button", { name: "Volgende vraag" }).click();
  await expect(player.getByRole("heading", { name: "Quiz afgelopen!" })).toBeVisible();
  await expect(screen.getByRole("heading", { name: "Eindstand" })).toBeVisible();
  await expect(page.getByText("Quiz afgelopen.")).toBeVisible();
});

test("unauthenticated visitors are redirected away from host pages", async ({
  page,
}) => {
  await page.goto("/host");

  await expect(page).toHaveURL(/\/login$/);
  await expect(page.getByRole("heading", { name: "Inloggen" })).toBeVisible();
});
