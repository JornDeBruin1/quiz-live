import { getToken } from "./token";
import { API_BASE_URL } from "../config";

export class ApiError extends Error {
  constructor(status) {
    super(`Request mislukt (status ${status})`);
    this.status = status;
  }
}

let unauthorizedHandler = () => {};

export function setUnauthorizedHandler(handler) {
  unauthorizedHandler = handler;
}

export async function request(path, { method = "GET", body, headers: extraHeaders = {} } = {},) {
  const hasBody = body !== undefined;
  // Een bestand gaat als FormData: de browser zet dan zelf de Content-Type
  const isFile = body instanceof FormData;
  const token = getToken();

  const headers = { ...extraHeaders };
  if (hasBody && !isFile) headers["Content-Type"] = "application/json";
  if (token) headers["Authorization"] = `Bearer ${token}`;

  const response = await fetch(`${API_BASE_URL}${path}`, {
    method,
    headers,
    body: !hasBody ? undefined : isFile ? body : JSON.stringify(body),
  });

  if (!response.ok) {
    // Verlopen of ongeldig token: de handler beslist wat ermee gebeurt.
    // Een mislukte login (ook 401) telt niet mee.
    if (response.status === 401 && token && !path.startsWith("/auth/")) {
      unauthorizedHandler();
    }
    throw new ApiError(response.status);
  }

  const text = await response.text();
  return text ? JSON.parse(text) : null;
}