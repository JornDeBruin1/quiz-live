import { defineConfig } from "@playwright/test";

export default defineConfig({
  testDir: "./tests/e2e",
    use: {
    baseURL: "http://localhost:5173",
    browserName: "chromium",
    },
    webServer: {
    command: "npm.cmd run dev -- --host 127.0.0.1",
    url: "http://localhost:5173",
    reuseExistingServer: !process.env.CI,
    },
});