import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8181',
      '/actuator': 'http://localhost:8181',
      '/uploads': 'http://localhost:8181',
    },
  },
  build: {
    outDir: 'dist',
    emptyOutDir: true,
  },
})
