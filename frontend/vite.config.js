import { defineConfig } from 'vite';
import vue from '@vitejs/plugin-vue';

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      // 开发时把接口请求代理到本地 Spring Boot
      '/document': 'http://localhost:8080',
      '/qa': 'http://localhost:8080',
      '/ticket': 'http://localhost:8080',
    },
  },
  build: {
    outDir: 'dist',
  },
});
