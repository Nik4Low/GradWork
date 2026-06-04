import path from "path";
import fs from "fs";
import { fileURLToPath } from "url";
import { defineConfig } from "vite";
import vue from "@vitejs/plugin-vue";
import { viteStaticCopy } from "vite-plugin-static-copy";

const rootDir = path.dirname(fileURLToPath(import.meta.url));

function devStatic(mountPath, diskRoot) {
  const root = path.resolve(diskRoot);
  return (req, res, next) => {
    const url = req.url || "";
    if (!url.startsWith(mountPath)) return next();
    const rel = decodeURIComponent(url.slice(mountPath.length).split("?")[0]);
    const file = path.normalize(path.join(root, rel));
    if (!file.startsWith(root)) return next();
    fs.stat(file, (err, st) => {
      if (err || !st.isFile()) return next();
      if (file.endsWith(".svg")) res.setHeader("Content-Type", "image/svg+xml");
      fs.createReadStream(file).pipe(res);
    });
  };
}

export default defineConfig({
  plugins: [
    vue(),
    viteStaticCopy({
      targets: [
        { src: "js/layers/**/*", dest: "js/layers" },
        { src: "fonts/**/*", dest: "fonts" },
      ],
    }),
    {
      name: "serve-static-assets-dev",
      configureServer(server) {
        server.middlewares.use(devStatic("/js/layers", path.join(rootDir, "js/layers")));
        server.middlewares.use(devStatic("/fonts", path.join(rootDir, "fonts")));
      },
    },
  ],
  server: {
    port: 8080,
    proxy: {
      "/api": {
        target: "http://localhost:8083",
        changeOrigin: true,
      },
      "/ws": {
        target: "http://localhost:8083",
        ws: true,
        changeOrigin: true,
      },
    },
  },
  preview: {
    port: 8080,
    proxy: {
      "/api": { target: "http://localhost:8083", changeOrigin: true },
      "/ws": { target: "http://localhost:8083", ws: true, changeOrigin: true },
    },
  },
  resolve: {
    alias: {
      "@": path.resolve(rootDir, "src"),
    },
  },
  define: {
    global: "globalThis",
  },
});
