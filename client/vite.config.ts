import { fileURLToPath, URL } from 'node:url'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'
import tailwindcss from '@tailwindcss/vite'

// https://vite.dev/config/
export default defineConfig({
  devtools: {
    // Remove this `apply` property to enable devtools for build as well
    apply: 'serve',
  },
  plugins: [react(), tailwindcss()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    proxy: {
      '/v1/ws': {
        target: 'wss://localhost:8443',
        ws: true,
        secure: false,
        changeOrigin: true,
      },
      '/v1': {
        target: 'https://localhost:8443',
        changeOrigin: true,
        secure: false, // allows local self-signed HTTPS certs in dev
      },
    },
  },
})