import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { test, expect } from '@playwright/test';
import { LoginPage } from '../pages/LoginPage.js';
import { StudentEnrollmentsPage, StudentEnrollmentDetailsPage, WorkPlanFormPage } from '../pages/StudentPages.js';
import { createOfferWithStudent, logout } from '../helpers/scenarios.js';

const PDF = path.join(path.dirname(fileURLToPath(import.meta.url)), '..', 'fixtures', 'plano-corrigido.pdf');
const PLAN = { code: '1001', name: 'Algoritmos', course: 'Computação', supervisor: 'César Comin' };

// AL.02 — Aluno envia o plano de trabalho.
test.describe('AL.02 enviar plano', () => {
  let offer;

  // Cada teste usa um aluno novo, pois o plano só pode ser enviado uma vez.
  test.beforeEach(async ({ page }) => {
    const scenario = await createOfferWithStudent(page);
    offer = scenario.offer;
    await logout(page);
    await new LoginPage(page).login(scenario.student.email, scenario.student.ra);
    await new StudentEnrollmentsPage(page).open(offer.name);
    await new StudentEnrollmentDetailsPage(page).sendPlanButton.click();
  });

  test('aluno envia o plano em PDF e o status muda', async ({ page }) => {
    const form = new WorkPlanFormPage(page);
    const details = new StudentEnrollmentDetailsPage(page);

    await form.fill({ ...PLAN, pdfPath: PDF });
    await form.send();

    await expect(details.statusBadge).toHaveText('Plano enviado');
    await expect(details.sendPlanButton).toHaveCount(0);
    await expect(details.historyRows.last()).toContainText('Plano de trabalho enviado');
  });

  test('arquivo que não é PDF é recusado', async ({ page }) => {
    const form = new WorkPlanFormPage(page);

    await form.fill({
      ...PLAN,
      pdfPath: { name: 'plano.txt', mimeType: 'text/plain', buffer: Buffer.from('texto') },
    });
    await form.send();

    await expect(form.error).toHaveText('O arquivo deve estar no formato PDF.');
    const enrollments = new StudentEnrollmentsPage(page);
    await enrollments.goto();
    await expect(enrollments.row(offer.name)).toContainText('Não enviado');
  });
});
