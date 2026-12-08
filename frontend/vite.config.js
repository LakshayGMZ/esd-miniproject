import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, '.', 'VITE_')
  const backendUrl = env.VITE_API_BASE_URL || 'http://localhost:8080'

  return {
    devtools: {
      apply: 'serve',
    },
    plugins: [react()],
    server: {
      proxy: {
        '/auth': { target: backendUrl, changeOrigin: true },
        '/courses': { target: backendUrl, changeOrigin: true },
        '/oauth2': { target: backendUrl, changeOrigin: true },
      },
    },
  }
})
