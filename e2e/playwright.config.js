import { defineConfig, devices } from '@playwright/test';

/**
 * Os testes rodam contra o front React (Vite, porta 5173), que faz proxy de /api
 * para a API Spring Boot (porta 8082). Antes de rodar:
 *   docker compose up -d && ./mvnw spring-boot:run   (na raiz)
 *   cd frontend && npm run dev
 * Os usuários e ofertas usados vêm do DataInitializer (seed recriado a cada boot da API).
 */
export default defineConfig({
  testDir: './tests',
  // Os testes compartilham o mesmo banco (seed); rodar em série evita interferência entre eles.
  fullyParallel: false,
  workers: 1,
  retries: process.env.CI ? 1 : 0,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    baseURL: process.env.BASE_URL || 'http://localhost:5173',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
    // Câmera lenta opcional: SLOW_MO=600 npx playwright test --headed (pausa de 600 ms entre ações)
    launchOptions: { slowMo: Number(process.env.SLOW_MO || 0) },
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
});
