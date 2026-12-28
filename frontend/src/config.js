// Het adres van de backend volgt het adres waarmee de pagina is geopend:
// "localhost" op je laptop, "192.168.x.x" op je telefoon.
// const HOST = window.location.hostname;

// export const API_BASE_URL = `http://${HOST}:8080/api`;
// export const WS_URL = `ws://${HOST}:8080/ws`;

export const BACKEND_URL =
  import.meta.env.VITE_API_URL ??
  (import.meta.env.PROD
    ? 'http://localhost:8080'
    : `http://${window.location.hostname}:8080`)

export const API_BASE_URL = `${BACKEND_URL}/api`

// http wordt ws, en https wordt wss
export const WS_URL = `${BACKEND_URL.replace(/^http/, 'ws')}/ws`