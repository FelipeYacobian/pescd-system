import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { test, expect } from '@playwright/test';
import { LoginPage } from '../pages/LoginPage.js';
import {
  SecretaryOffersPage, SecretaryOfferDetailsPage, SecretaryStudentDetailsPage,
} from '../pages/SecretaryPages.js';
import { StudentEnrollmentsPage, StudentEnrollmentDetailsPage, WorkPlanFormPage } from '../pages/StudentPages.js';
import {
  createOffer, createOfferWithStudent, loginAsSecretary, logout, toDisplayDate,
} from '../helpers/scenarios.js';

const PDF = path.join(path.dirname(fileURLToPath(import.meta.url)), '..', 'fixtures', 'plano-corrigido.pdf');

// S.03 — Secretário acompanha o andamento das ofertas.
test.describe('S.03 acompanhar ofertas', () => {
  test('lista mostra os dados da oferta e os detalhes mostram os alunos', async ({ page }) => {
    const { offer, student } = await createOfferWithStudent(page);
    const offers = new SecretaryOffersPage(page);

    await offers.goto();

    const row = offers.row(offer.name);
    await expect(row).toContainText(offer.semester);
    await expect(row).toContainText(`${toDisplayDate(offer.startDate)} – ${toDisplayDate(offer.endDate)}`);
    await expect(row).toContainText('Em andamento');
    await expect(row.locator('td').nth(4)).toHaveText('1'); // inscritos

    await offers.open(offer.name);
    await expect(new SecretaryOfferDetailsPage(page).studentRow(student.email)).toContainText('Não enviado');
  });

  test('oferta sem alunos mostra uma mensagem informativa', async ({ page }) => {
    await loginAsSecretary(page);
    await createOffer(page);

    await expect(new SecretaryOfferDetailsPage(page).noStudentsMessage).toBeVisible();
  });

  test('detalhes do aluno mostram o histórico de status', async ({ page }) => {
    const { offer, student } = await createOfferWithStudent(page);

    // 1) O aluno envia o plano, o que gera um registro no histórico
    await logout(page);
    await new LoginPage(page).login(student.email, student.ra);
    await new StudentEnrollmentsPage(page).open(offer.name);
    const enrollment = new StudentEnrollmentDetailsPage(page);
    await enrollment.sendPlanButton.click();
    const form = new WorkPlanFormPage(page);
    await form.fill({
      code: '1001', name: 'Algoritmos', course: 'Computação', supervisor: 'César Comin', pdfPath: PDF,
    });
    await form.send();
    await expect(enrollment.statusBadge).toHaveText('Plano enviado');
    await logout(page);

    // 2) O secretário vê a mudança nos detalhes do aluno
    await loginAsSecretary(page);
    await new SecretaryOffersPage(page).open(offer.name);
    await new SecretaryOfferDetailsPage(page).openStudent(student.email);
    const details = new SecretaryStudentDetailsPage(page);
    await expect(details.heading).toBeVisible();
    await expect(details.info).toContainText(student.email);
    await expect(details.statusBadge).toHaveText('Plano enviado');
    await expect(details.historyRows).toHaveCount(1);
    await expect(details.historyRows.first()).toContainText('Não enviado');
    await expect(details.historyRows.first()).toContainText('Plano de trabalho enviado');
  });
});
