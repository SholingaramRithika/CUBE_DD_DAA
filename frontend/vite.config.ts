import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';

// The Java backend listens on 8080. The dev server forwards /api so the browser sees a single origin.
const BACKEND = 'http://127.0.0.1:8080';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': { target: BACKEND, changeOrigin: true },
    },
  },
  test: {
    environment: 'node',
    include: ['src/**/*.test.{ts,tsx}'],
  },
});
