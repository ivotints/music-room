import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api': 'http://nginx:80',
      '/media': 'http://nginx:80',
      '/ws': {
        target: 'ws://nginx:80',
        ws: true,
      },
    },
  },
});
