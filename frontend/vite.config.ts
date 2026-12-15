import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// Proxy de desarrollo: el navegador ve un solo origen (localhost:5173),
// así la cookie de sesión y el token CSRF funcionan sin CORS.
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
