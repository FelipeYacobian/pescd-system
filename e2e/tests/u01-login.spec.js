import { test, expect } from '@playwright/test';
import { LoginPage, USERS } from '../pages/LoginPage.js';

// U.01 — Usuário realiza login e é levado à tela do seu perfil.
test.describe('U.01 login', () => {
  test('aluno com credenciais válidas entra e vê a tela do aluno', async ({ page }) => {
    const login = new LoginPage(page);

    await login.login(USERS.aluno.username, USERS.aluno.password);

    await expect(page).toHaveURL(/\/aluno\/ofertas$/);
    await expect(page.getByRole('heading', { name: 'Minhas ofertas' })).toBeVisible();
  });

  test('professor entra e cai no painel do supervisor', async ({ page }) => {
    const login = new LoginPage(page);

    await login.login(USERS.supervisorLevada.username, USERS.supervisorLevada.password);

    await expect(page).toHaveURL(/\/professor\/supervisor$/);
  });

  test('senha errada mostra erro e mantém na tela de login', async ({ page }) => {
    const login = new LoginPage(page);

    await login.login(USERS.aluno.username, 'senha-errada');

    await expect(login.error).toBeVisible();
    await expect(page).toHaveURL(/\/login$/);
  });
});
