import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: { port: 5173, host: '127.0.0.1' },
  // Paketin büyük kısmı Firebase SDK'sıdır (~280 KB gzip); tek sayfalık uygulama için kabul edilebilir.
  build: { chunkSizeWarningLimit: 1000 },
});
