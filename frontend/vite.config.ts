import { defineConfig } from "vite";
import react, { reactCompilerPreset } from "@vitejs/plugin-react";
import babel from "@rolldown/plugin-babel";

// https://vite.dev/config/
export default defineConfig({
  server: {
    proxy: {
      "/ws": { target: "http://localhost:8080", ws: true },
      "/api": "http://localhost:8080",
      "/oauth2": "http://localhost:8080",
      "/login/oauth2": "http://localhost:8080",
    },
  },
  plugins: [react(), babel({ presets: [reactCompilerPreset()] })],
});

