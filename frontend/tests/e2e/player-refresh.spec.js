import { expect, test } from "@playwright/test";

const apiBase = "http://localhost:8080/api";

test("restores the player through a question, answer, and results after refresh", async ({
  page,
  request,
}) => {
  const username = `e2e-${Date.now()}`;
  const password = "e2e-test-password";

  const registration = await request.post(`${apiBase}/auth/register`, {
    data: { username, password },
  });
  expect(registration.status()).toBe(201);

  const login = await request.post(`${apiBase}/auth/login`, {
    data: { username, password },
  });
  expect(login.status()).toBe(200);

  const { token } = await login.json();
  const hostHeaders = { Authorization: `Bearer ${token}` };

  const quizResponse = await request.post(`${apiBase}/quizzes`, {
    headers: hostHeaders,
    data: { title: `E2E quiz ${Date.now()}` },
  });
  expect(quizResponse.status()).toBe(200);

  const quiz = await quizResponse.json();
  const questionResponse = await request.post(
    `${apiBase}/quizzes/${quiz.id}/questions`,
    {
      headers: hostHeaders,
      data: {
        text: "Which answer is correct?",
        answers: ["Answer A", "Answer B"],
        correctAnswers: ["Answer A"],
      },
    },
  );
  expect(questionResponse.status()).toBe(200);

  const gameResponse = await request.post(`${apiBase}/games`, {
    headers: hostHeaders,
    data: { quizId: quiz.id },
  });
  expect(gameResponse.status()).toBe(200);

  const { gameCode } = await gameResponse.json();

  const startResponse = await request.post(
    `${apiBase}/games/${gameCode}/next-question`,
    { headers: hostHeaders },
  );
  expect(startResponse.status()).toBe(200);

  await page.goto("/player");
  await page.getByLabel("Gamecode").fill(gameCode);
  await page.getByLabel("Jouw naam").fill(`E2E-${Date.now()}`);
  await page.getByRole("button", { name: "Join" }).click();
  await page.getByRole("radio", { name: "Het Brein" }).check({ force: true });
  await page.getByRole("button", { name: "Meedoen" }).click();

  const answers = page.locator("button.answer-option");
  await expect(answers.first()).toBeVisible();

  await page.reload();
  await expect(answers.first()).toBeVisible();

  const answerResponsePromise = page.waitForResponse(
    (response) =>
      response.url().endsWith(`/games/${gameCode}/answer`) &&
      response.request().method() === "POST",
  );
  await answers.getByText("Answer A").click();
  const answerResponse = await answerResponsePromise;
  expect(answerResponse.ok()).toBeTruthy();
  await expect(page.getByText("Antwoord verstuurd!")).toBeVisible();

  await page.reload();
  await expect(page.getByText("Antwoord verstuurd!")).toBeVisible();

  const resultsResponse = await request.post(
    `${apiBase}/games/${gameCode}/show-results`,
    { headers: hostHeaders },
  );
  expect(resultsResponse.status()).toBe(200);

  await page.reload();
  await expect(page.getByText(/Correct antwoord:/)).toBeVisible();
  await expect(page.getByText("Answer A")).toBeVisible();
});