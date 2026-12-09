import { test, expect } from '@playwright/test';
import { LoginPage, USERS } from '../pages/LoginPage.js';
import { SupervisorDashboardPage, SupervisorEnrollmentPage } from '../pages/SupervisorPages.js';

// PS.03 — Supervisor abre o relatório enviado e vê o formulário de aprovação.
// Não submete: aprovar é irreversível e quebraria a repetição dos testes sem reiniciar a API.
test('PS.03 supervisor vê os dados do relatório e o formulário de aprovação', async ({ page }) => {
  await new LoginPage(page).login(USERS.supervisorEndo.username, USERS.supervisorEndo.password);
  const dashboard = new SupervisorDashboardPage(page);
  await dashboard.openStudent('Desenvolvimento Web I', 'Beatriz Costa');
  const enrollment = new SupervisorEnrollmentPage(page);

  await expect(enrollment.statusBadge).toHaveText('Relatório enviado');
  await expect(page.getByText('Relatório final (enviado pelo aluno)')).toBeVisible();
  await expect(enrollment.reportParecer).toBeVisible();
  await expect(enrollment.approveReportButton).toBeEnabled();
  // Parecer é obrigatório: o navegador bloqueia o envio vazio.
  await expect(enrollment.reportParecer).toHaveAttribute('required', '');
});
