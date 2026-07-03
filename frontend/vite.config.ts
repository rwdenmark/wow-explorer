/// <reference types="vitest/config" />
import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig({
  // Relative asset URLs so the built SPA works at the site root (Render) and behind
  // a reverse-proxy subpath (e.g. /wow) from one build.
  base: "./",
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      "/api": "http://localhost:8080"
    }
  },
  // globals gives Testing Library its automatic per-test cleanup.
  test: {
    environment: "jsdom",
    globals: true
  }
});
