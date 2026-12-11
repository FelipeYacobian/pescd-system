import { test, expect } from '@playwright/test';
import { LoginPage } from '../pages/LoginPage.js';
import { SecretaryOfferDetailsPage } from '../pages/SecretaryPages.js';
import { StudentEnrollmentsPage } from '../pages/StudentPages.js';
import { createOffer, loginAsSecretary, logout, newStudent } from '../helpers/scenarios.js';

// S.02 — Secretário adiciona alunos a uma oferta.
test.describe('S.02 adicionar alunos', () => {
  let offer;

  test.beforeEach(async ({ page }) => {
    await loginAsSecretary(page);
    offer = await createOffer(page);
  });

  test('aluno adicionado manualmente passa a ter acesso ao sistema', async ({ page }) => {
    const student = newStudent();
    const details = new SecretaryOfferDetailsPage(page);

    await details.addStudent(student);

    await expect(details.success).toHaveText('Aluno adicionado à oferta.');
    await expect(details.studentRow(student.email)).toContainText('Não enviado');

    // O aluno novo entra com o e-mail e o RA como senha
    await logout(page);
    await new LoginPage(page).login(student.email, student.ra);
    await expect(new StudentEnrollmentsPage(page).row(offer.name)).toBeVisible();
  });

  test('aluno já inscrito não é adicionado de novo', async ({ page }) => {
    const student = newStudent();
    const details = new SecretaryOfferDetailsPage(page);
    await details.addStudent(student);
    await expect(details.studentRow(student.email)).toBeVisible();

    await details.addStudent(student);

    await expect(details.error).toHaveText('Este aluno já está inscrito nesta oferta.');
    await expect(details.studentRows).toHaveCount(1);
  });

  test('alunos são importados por CSV', async ({ page }) => {
    const students = [newStudent(), newStudent()];
    const lines = students.map((s) => `${s.ra},${s.fullName},${s.email}`);
    const details = new SecretaryOfferDetailsPage(page);

    await details.importCsv(['RA,NOME_COMPLETO,EMAIL', ...lines].join('\n'));

    await expect(details.success).toHaveText('2 aluno(s) importado(s) do CSV.');
    for (const student of students) {
      await expect(details.studentRow(student.email)).toContainText(student.fullName);
    }
  });
});
