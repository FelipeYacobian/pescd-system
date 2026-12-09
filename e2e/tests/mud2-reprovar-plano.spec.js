import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { test, expect } from '@playwright/test';
import { LoginPage, USERS } from '../pages/LoginPage.js';
import { SupervisorDashboardPage, SupervisorEnrollmentPage } from '../pages/SupervisorPages.js';
import { StudentEnrollmentsPage, StudentEnrollmentDetailsPage, WorkPlanFormPage } from '../pages/StudentPages.js';

const OFFER = 'Algoritmo e Estrutura de Dados I';
const PDF = path.join(path.dirname(fileURLToPath(import.meta.url)), '..', 'fixtures', 'plano-corrigido.pdf');

// PS.04 / Mud2 — Supervisor reprova o plano; aluno vê o parecer e reenvia (AL.02).
// O ciclo termina no mesmo status em que começou (Plano enviado), então o teste pode ser repetido.
test('Mud2 supervisor reprova o plano e o aluno reenvia após ver o parecer', async ({ page }) => {
  const parecer = `Faltou o cronograma de atividades (${Date.now()})`;
  const login = new LoginPage(page);

  // 1) Supervisor reprova o plano do João Lima
  await login.login(USERS.supervisorLevada.username, USERS.supervisorLevada.password);
  const dashboard = new SupervisorDashboardPage(page);
  await dashboard.openStudent(OFFER, USERS.alunoPlanoEnviado.fullName);
  const supervisorView = new SupervisorEnrollmentPage(page);
  await expect(supervisorView.statusBadge).toHaveText('Plano enviado');

  await supervisorView.rejectPlan(parecer);

  await expect(supervisorView.success).toContainText('Plano de trabalho reprovado');
  await expect(supervisorView.statusBadge).toHaveText('Plano reprovado pelo supervisor');
  await login.logout();

  // 2) Aluno vê o parecer e o botão de reenvio
  await login.login(USERS.alunoPlanoEnviado.username, USERS.alunoPlanoEnviado.password);
  const enrollments = new StudentEnrollmentsPage(page);
  await expect(enrollments.row(OFFER)).toContainText('Plano reprovado pelo supervisor');
  await enrollments.open(OFFER);
  const details = new StudentEnrollmentDetailsPage(page);
  await expect(details.rejectionNotice).toContainText(parecer);

  // 3) Aluno reenvia o plano corrigido
  await details.resubmitButton.click();
  const form = new WorkPlanFormPage(page);
  await form.fill({
    code: '1000123',
    name: OFFER,
    course: 'Bacharelado em Ciência da Computação',
    supervisor: 'Alexandre Levada',
    pdfPath: PDF,
  });
  await form.send();

  await expect(details.statusBadge).toHaveText('Plano enviado');
  await expect(details.rejectionNotice).toHaveCount(0);
  // O histórico acumula a cada execução; a última linha é a mais recente.
  await expect(details.historyRows.last()).toContainText('Plano de trabalho reenviado após reprovação');
});
