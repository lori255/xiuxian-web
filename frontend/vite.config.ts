import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  define: {
    global: 'globalThis'
  },
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:18080',
        changeOrigin: true
      },
      '/ws': {
        target: 'http://127.0.0.1:18080',
        ws: true,
        changeOrigin: true
      },
      '/ws-native': {
        target: 'http://127.0.0.1:18080',
        ws: true,
        changeOrigin: true
      }
    }
  }
})
