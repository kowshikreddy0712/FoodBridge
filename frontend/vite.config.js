import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    port: 3000,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        configure: (proxy) => {
          proxy.on('error', (error, _request, response) => {
            console.error('FoodBridge API proxy failed:', error.message);
            if (!response || typeof response.writeHead !== 'function' || response.headersSent) return;
            response.writeHead(503, { 'Content-Type': 'application/problem+json' });
            response.end(JSON.stringify({
              title: 'FoodBridge API unavailable',
              detail: 'Start the backend and confirm the database and JWT_SECRET in the root .env file.',
            }));
          });
        },
      }
    }
  }
})
