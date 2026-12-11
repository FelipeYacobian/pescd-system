import { test, expect } from '@playwright/test';
import { PublicOffersPage } from '../pages/PublicOffersPage.js';

// V.01 — Visitante visualiza a lista de ofertas do programa, sem login.
test('V.01 visitante vê as ofertas públicas sem estar logado', async ({ page }) => {
  const offers = new PublicOffersPage(page);

  await offers.goto();

  await expect(offers.heading).toBeVisible();
  await expect(offers.row('Algoritmo e Estrutura de Dados I')).toContainText('2026/1');
  await expect(offers.row('Algoritmo e Estrutura de Dados I')).toContainText('Alexandre Levada');
  await expect(page.getByRole('link', { name: 'Entrar' })).toBeVisible();
});
