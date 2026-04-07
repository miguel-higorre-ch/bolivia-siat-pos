import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig({
  plugins: [react()],
  resolve: { alias: { "@": new URL("./src", import.meta.url).pathname.replace(/^\/([a-zA-Z]:)/, '$1') } },
  server: {
    port: 5173,
    proxy: {
      "/api": {
        target: "http://localhost:8383",
        changeOrigin: true,
        rewrite: (path) => path,
      },
    },
  },
});
