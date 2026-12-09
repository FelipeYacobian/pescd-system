import { test, expect } from '@playwright/test';
import { LoginPage, USERS } from '../pages/LoginPage.js';
import { SupervisorDashboardPage } from '../pages/SupervisorPages.js';

// PS.01 — Supervisor vê as ofertas e os alunos sob sua supervisão.
test('PS.01 supervisor vê seus alunos com status e a ação disponível', async ({ page }) => {
  await new LoginPage(page).login(USERS.supervisorLevada.username, USERS.supervisorLevada.password);
  const dashboard = new SupervisorDashboardPage(page);

  const row = dashboard.studentRow('Algoritmo e Estrutura de Dados I', 'João Lima');

  await expect(row).toContainText('Plano enviado');
  await expect(row.getByRole('link', { name: 'Analisar plano' })).toBeVisible();
});
