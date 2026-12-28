import { request } from "./client";

export function createQuiz(title) {
  return request("/quizzes", { method: "POST", body: { title } });
}

export function uploadMedia(file) {
  const form = new FormData();
  form.append("file", file);
  return request("/media", { method: "POST", body: form });
}

export function addQuestion(quizId, { text, answers, correctAnswers, order , mediaType, mediaUrl }) {
  return request(`/quizzes/${quizId}/questions`, {
    method: "POST",
    body: { text, answers, correctAnswers, order, mediaType, mediaUrl },
  });
}

export function listMyQuizzes() {
  return request("/quizzes");
}

export function getQuiz(quizId) {
  return request(`/quizzes/${quizId}`);
}

export function updateQuiz(quizId, title, questions) {
  return request(`/quizzes/${quizId}`, { method: "PUT", body: { title, questions } });
}

export function deleteQuiz(quizId) {
  return request(`/quizzes/${quizId}`, { method: "DELETE" });
}
