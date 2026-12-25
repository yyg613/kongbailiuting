import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// https://vite.dev/config/
export default defineConfig({
  plugins: [vue()],
  base: process.env.GITHUB_ACTIONS === 'true' ? '/kongbailiuting/' : '/',
  server: {
    proxy: { '/api': 'http://127.0.0.1:8080' },
    port: 5173
  }
})
