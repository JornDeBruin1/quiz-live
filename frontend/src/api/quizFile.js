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
  const seen = new Set(); // categorie-afbeelding maar een keer insluiten
  const data = {
    version: 1,
    title,
    questions: await Promise.all(questions.map(async (q) => {
      const { text, answers, correctAnswers, order, estimate, open, margin, mediaType, mediaUrl, category, categoryImage } = q;
      const { explanation, explanationMediaType, explanationMediaUrl } = q;
      const first = categoryImage && !seen.has(category);
      if (first) seen.add(category);
      return {
        text, answers, correctAnswers, order, estimate, open, margin, mediaType, mediaUrl, category, categoryImage,
        media: mediaUrl ? await readMedia(mediaUrl) : undefined,
        explanation, explanationMediaType, explanationMediaUrl,
        explanationMedia: explanationMediaUrl ? await readMedia(explanationMediaUrl) : undefined,
        categoryMedia: first ? await readMedia(categoryImage) : undefined,
      };
    })),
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
    const answerMedia = question.explanationMedia;
    if (answerMedia?.data?.startsWith("data:")) {
      question.explanationFile = await toFile(answerMedia);
      delete question.explanationMediaType;
      delete question.explanationMediaUrl;
    }
  }
  for (const question of data.questions) {
    if (question.categoryMedia?.data?.startsWith("data:")) {
      question.categoryFile = await toFile(question.categoryMedia);
      // Ook de andere vragen van deze categorie verwijzen niet meer naar het oude pad
      for (const other of data.questions) {
        if (other.category === question.category) delete other.categoryImage;
      }
    }
  }
  return data;
}
