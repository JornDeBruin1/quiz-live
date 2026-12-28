// Quiz als JSON-bestand opslaan en weer inlezen, inclusief media
import { BACKEND_URL } from "../config";

async function readMedia(url) {
  const response = await fetch(`${BACKEND_URL}${url}`, { cache: "no-store" });
  if (!response.ok) throw new Error(`Bestand niet gevonden: ${url}`);
  const blob = await response.blob();
  const data = await new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(reader.result);
    reader.onerror = () => reject(reader.error);
    reader.readAsDataURL(blob);
  });
  return { name: url.split("/").pop(), data };
}

// Maakt van de ingesloten data weer een bestand, zodat opslaan het gewoon uploadt
export async function toFile({ name, data }) {
  const blob = await (await fetch(data)).blob();
  return new File([blob], name, { type: blob.type });
}

export async function exportQuiz({ title, questions }) {
  const data = {
    version: 1,
    title,
    questions: await Promise.all(questions.map(async ({ text, answers, correctAnswers, order, mediaType, mediaUrl }) =>
      ({ text, answers, correctAnswers, order, mediaType, mediaUrl,
        media: mediaUrl ? await readMedia(mediaUrl) : undefined }))),
  };
  const url = URL.createObjectURL(new Blob([JSON.stringify(data, null, 2)], { type: "application/json" }));
  const link = document.createElement("a");
  link.href = url;
  link.download = `${title.replace(/[^\p{L}\p{N} _-]/gu, "").trim() || "quiz"}.json`;
  link.click();
  URL.revokeObjectURL(url);
}

const isStrings = (list) => Array.isArray(list) && list.every((a) => typeof a === "string");

export async function readQuizFile(file) {
  const data = JSON.parse(await file.text());
  const valid = data?.version === 1 && typeof data.title === "string"
    && Array.isArray(data.questions) && data.questions.length > 0
    && data.questions.every((q) => typeof q?.text === "string" && isStrings(q.answers) && isStrings(q.correctAnswers));
  if (!valid) throw new Error("Geen geldig quizbestand");
  for (const question of data.questions) {
    const media = question.media;
    if (media?.data?.startsWith("data:")) {
      question.file = await toFile(media);
      delete question.mediaType;
      delete question.mediaUrl;
    }
  }
  return data;
}
