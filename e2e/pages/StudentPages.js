/** PageObjects das telas do aluno (AL.01, AL.02 e a parte do aluno na Mud2). */

/** Lista "Minhas ofertas" (AL.01). */
export class StudentEnrollmentsPage {
  /** @param {import('@playwright/test').Page} page */
  constructor(page) {
    this.page = page;
    this.heading = page.getByRole('heading', { name: 'Minhas ofertas' });
    this.rows = page.locator('table tbody tr');
  }

  async goto() {
    await this.page.goto('/aluno/ofertas');
  }

  row(offerName) {
    return this.rows.filter({ hasText: offerName });
  }

  async open(offerName) {
    await this.row(offerName).getByRole('link', { name: 'Abrir' }).click();
  }
}

/** Detalhes da inscrição (AL.01) — mostra status, envios e o parecer de reprovação (Mud2). */
export class StudentEnrollmentDetailsPage {
  /** @param {import('@playwright/test').Page} page */
  constructor(page) {
    this.page = page;
    this.statusBadge = page.locator('.card .badge').first();
    this.rejectionNotice = page.getByTestId('parecer-reprovacao');
    this.sendPlanButton = page.getByRole('link', { name: 'Enviar plano (AL.02)' });
    this.resubmitButton = page.getByRole('link', { name: 'Reenviar plano (AL.02)' });
    this.historyRows = page.locator('table tbody tr');
  }
}

/** Formulário de envio do plano de trabalho (AL.02). */
export class WorkPlanFormPage {
  /** @param {import('@playwright/test').Page} page */
  constructor(page) {
    this.page = page;
    this.heading = page.getByRole('heading', { name: 'Enviar plano de trabalho' });
    this.submit = page.getByRole('button', { name: 'Enviar plano' });
    this.error = page.locator('.alert-error');
  }

  field(label) {
    return this.page.locator('.form-group', { hasText: label });
  }

  async fill({ code, name, course, supervisor, pdfPath }) {
    await this.field('Código da disciplina').locator('input').fill(code);
    await this.field('Nome da disciplina').locator('input').fill(name);
    await this.field('Curso da disciplina').locator('input').fill(course);
    await this.field('Professor supervisor').locator('select').selectOption({ label: supervisor });
    await this.field('Arquivo (PDF)').locator('input[type=file]').setInputFiles(pdfPath);
  }

  async send() {
    await this.submit.click();
  }
}
