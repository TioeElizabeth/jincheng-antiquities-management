import { fileURLToPath } from 'node:url'
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, '.', '')
  return {
    resolve: { alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) } },
    plugins: [vue()],
    server: {
      host: '127.0.0.1',
      proxy: {
        '/api': env.VITE_API_PROXY || 'http://127.0.0.1:8080',
      },
    },
  }
})
