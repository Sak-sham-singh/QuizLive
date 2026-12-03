import { defineConfig, loadEnv } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

// In development every /api and /ws request is forwarded to the Spring Boot backend, so the
// browser only ever talks to this dev server (no CORS needed, works from phones on the same Wi-Fi).
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, '.', '')
  const backend = env.BACKEND_URL || 'http://localhost:8080'
  const proxy = {
    '/api': { target: backend, changeOrigin: true },
    '/ws': { target: backend, changeOrigin: true, ws: true },
  }
  return {
    plugins: [react(), tailwindcss()],
    // sockjs-client expects Node's `global`.
    define: { global: 'globalThis' },
    server: { host: true, port: 5173, proxy },
    preview: { host: true, port: 4173, proxy },
  }
})
