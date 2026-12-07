import { defineConfig } from "vite";
import { tanstackStart } from "@tanstack/react-start/plugin/vite";
import viteReact from "@vitejs/plugin-react";
import tailwindcss from "@tailwindcss/vite";
import tsConfigPaths from "vite-tsconfig-paths";
import { nitro } from "nitro/vite";

export default defineConfig(({ command }) => ({
  // Caminhos relativos para o Electron conseguir carregar os arquivos via file://
  base: "./",
  server: {
    port: 8080,
    // Em desenvolvimento, /api vai para a API na porta 8081 (mesma origem, sem CORS)
    proxy: { "/api": "http://localhost:8081" },
  },
  resolve: {
    alias: { "@": `${process.cwd()}/src` },
    // Garante uma única cópia do React e do React Query no bundle
    dedupe: [
      "react",
      "react-dom",
      "react/jsx-runtime",
      "react/jsx-dev-runtime",
      "@tanstack/react-query",
      "@tanstack/query-core",
    ],
  },
  optimizeDeps: {
    include: [
      "react",
      "react-dom",
      "react-dom/client",
      "react/jsx-runtime",
      "react/jsx-dev-runtime",
    ],
  },
  plugins: [
    tailwindcss(),
    tsConfigPaths({ projects: ["./tsconfig.json"] }),
    tanstackStart({
      // Entrada do servidor em src/server.ts (trata erros de SSR)
      server: { entry: "server" },
      // Impede que código de servidor seja importado no navegador
      importProtection: {
        behavior: "error",
        client: { files: ["**/server/**"], specifiers: ["server-only"] },
      },
    }),
    // No build, gera um servidor Node em dist/ (usado também pela versão Electron)
    ...(command === "build"
      ? [
          nitro({
            preset: "node-server",
            output: { dir: "dist", serverDir: "dist/server", publicDir: "dist/client" },
          }),
        ]
      : []),
    viteReact(),
  ],
}));
