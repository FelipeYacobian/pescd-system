import { test, expect } from '@playwright/test';
import { LoginPage, USERS } from '../pages/LoginPage.js';
import { StudentEnrollmentsPage } from '../pages/StudentPages.js';

// AL.01 — Aluno visualiza as ofertas em que está inscrito e o status de cada uma.
test('AL.01 aluno vê suas ofertas com status e abre os detalhes', async ({ page }) => {
  await new LoginPage(page).login(USERS.aluno.username, USERS.aluno.password);
  const enrollments = new StudentEnrollmentsPage(page);

  await expect(enrollments.heading).toBeVisible();
  await expect(enrollments.row('Algoritmo e Estrutura de Dados I')).toContainText('Não enviado');
  await expect(enrollments.row('Processamento Digital de Imagens')).toContainText('Concluído pelo responsável');

  await enrollments.open('Algoritmo e Estrutura de Dados I');

  await expect(page.getByRole('heading', { name: 'Algoritmo e Estrutura de Dados I' })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Enviar plano (AL.02)' })).toBeVisible();
});
