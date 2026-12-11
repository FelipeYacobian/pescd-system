import { test, expect } from '@playwright/test';
import { LoginPage, USERS } from '../pages/LoginPage.js';
import { ResponsavelDashboardPage, ResponsavelOfferDetailsPage } from '../pages/ResponsavelPages.js';

const OFFER = 'Algoritmo e Estrutura de Dados I';

// PR.04 — Professor responsável acompanha o andamento das suas ofertas.
test('PR.04 responsável vê a oferta, seus alunos e busca um deles pelo nome', async ({ page }) => {
  await new LoginPage(page).login(USERS.supervisorLevada.username, USERS.supervisorLevada.password);
  const dashboard = new ResponsavelDashboardPage(page);
  await dashboard.openFromMenu();
  await expect(dashboard.heading).toBeVisible();

  await dashboard.openOffer(OFFER);

  const details = new ResponsavelOfferDetailsPage(page);
  await expect(details.heading(OFFER)).toBeVisible();
  await expect(details.info).toContainText('Alexandre Levada');
  for (const name of ['Lucas Ferreira', 'Marina Souza', 'João Lima']) {
    await expect(details.studentRows.filter({ hasText: name })).toBeVisible();
  }

  await details.search('marina');
  await expect(details.studentRows).toHaveCount(1);
  await expect(details.studentRows.first()).toContainText('Marina Souza');

  await details.search('nome inexistente');
  await expect(details.noStudentsMessage).toBeVisible();
});
