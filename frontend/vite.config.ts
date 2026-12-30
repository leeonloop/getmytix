import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// GETMYTIX frontend — API base comes from VITE_API_URL (gateway on :8080 by default).
export default defineConfig({
  plugins: [react()],
  server: { port: 5173 },
  preview: { port: 4173 },
  build: {
    // Split heavy vendor code so first paint stays fast on mobile networks.
    rollupOptions: {
      output: {
        manualChunks: {
          react: ['react', 'react-dom', 'react-router-dom'],
          charts: ['recharts'],
          motion: ['framer-motion'],
        },
      },
    },
  },
});
