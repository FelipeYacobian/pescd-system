/** PageObjects das telas do professor supervisor (PS.01, PS.02, PS.03 e PS.04/Mud2). */

/** Painel do supervisor com as ofertas e alunos supervisionados (PS.01). */
export class SupervisorDashboardPage {
  /** @param {import('@playwright/test').Page} page */
  constructor(page) {
    this.page = page;
  }

  async goto() {
    await this.page.goto('/professor/supervisor');
  }

  offerCard(offerName) {
    return this.page.locator('.card', { has: this.page.getByRole('heading', { name: offerName }) });
  }

  studentRow(offerName, studentName) {
    return this.offerCard(offerName).locator('tbody tr', { hasText: studentName });
  }

  async openStudent(offerName, studentName) {
    await this.studentRow(offerName, studentName).getByRole('link').click();
  }
}

/** Tela de análise de um aluno: aprovar/reprovar plano e aprovar relatório. */
export class SupervisorEnrollmentPage {
  /** @param {import('@playwright/test').Page} page */
  constructor(page) {
    this.page = page;
    this.statusBadge = page.locator('.page-header .badge');
    this.planParecer = page.getByPlaceholder('Descreva seu parecer sobre o plano de trabalho…');
    this.approvePlanButton = page.getByRole('button', { name: '✓ Aprovar plano' });
    this.rejectPlanButton = page.getByRole('button', { name: '✗ Reprovar plano' });
    this.reportParecer = page.getByPlaceholder('Descreva seu parecer sobre o relatório final…');
    this.approveReportButton = page.getByRole('button', { name: '✓ Aprovar relatório' });
    this.success = page.locator('.alert-success');
    this.error = page.locator('.alert-error');
  }

  async rejectPlan(parecer) {
    await this.planParecer.fill(parecer);
    await this.rejectPlanButton.click();
  }
}
