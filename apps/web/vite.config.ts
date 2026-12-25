import { fileURLToPath } from 'node:url'
import { defineConfig } from 'vite'

export default defineConfig({
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    host: '127.0.0.1',
    port: 3000,
    strictPort: true,
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: false,
      },
      '/oauth2/authorization': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: false,
      },
      '/login/oauth2/code': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: false,
      },
    },
  },
})
