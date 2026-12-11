/** PageObjects das telas do secretário (S.01, S.02 e S.03). */

/** Lista de ofertas (S.03). */
export class SecretaryOffersPage {
  /** @param {import('@playwright/test').Page} page */
  constructor(page) {
    this.page = page;
    this.heading = page.getByRole('heading', { name: 'Ofertas', exact: true });
    this.newOfferButton = page.getByRole('link', { name: 'Nova oferta' });
    this.rows = page.locator('table tbody tr');
  }

  async goto() {
    await this.page.goto('/secretaria/ofertas');
  }

  row(offerName) {
    return this.rows.filter({ hasText: offerName });
  }

  async open(offerName) {
    await this.row(offerName).getByRole('link', { name: 'Detalhes' }).click();
  }
}

/** Formulário de criação de oferta (S.01). */
export class OfferFormPage {
  /** @param {import('@playwright/test').Page} page */
  constructor(page) {
    this.page = page;
    this.heading = page.getByRole('heading', { name: 'Nova oferta' });
    this.error = page.locator('.alert-error');
  }

  field(label) {
    return this.page.locator('.form-group', { hasText: label });
  }

  /** As datas são no formato AAAA-MM-DD. */
  async create({ name, semester, startDate, endDate, professor }) {
    await this.field('Nome (opcional)').locator('input').fill(name);
    await this.field('Semestre').locator('input').fill(semester);
    await this.field('Início').locator('input').fill(startDate);
    await this.field('Fim').locator('input').fill(endDate);
    await this.field('Professor responsável').locator('select').selectOption({ label: professor });
    await this.page.getByRole('button', { name: 'Criar oferta' }).click();
  }
}

/** Detalhes da oferta, com os alunos inscritos e as formas de adicioná-los (S.02 e S.03). */
export class SecretaryOfferDetailsPage {
  /** @param {import('@playwright/test').Page} page */
  constructor(page) {
    this.page = page;
    this.statusBadge = page.locator('.card .badge').first();
    this.period = page.locator('.page-header p');
    this.studentRows = page.locator('table tbody tr');
    this.noStudentsMessage = page.getByText('Nenhum aluno inscrito ainda.');
    this.addForm = this.card('Adicionar aluno (S.02)');
    this.csvForm = this.card('Importar via CSV (S.02)');
    this.success = page.locator('.alert-success');
    this.error = page.locator('.alert-error');
  }

  card(title) {
    return this.page.locator('.card', { has: this.page.getByRole('heading', { name: title }) });
  }

  heading(offerName) {
    return this.page.getByRole('heading', { name: offerName });
  }

  studentRow(email) {
    return this.studentRows.filter({ hasText: email });
  }

  async addStudent({ fullName, email, ra }) {
    const field = (label) => this.addForm.locator('.form-group', { hasText: label }).locator('input');
    await field('Nome completo').fill(fullName);
    await field('E-mail').fill(email);
    await field(/^RA$/).fill(ra);
    await this.addForm.getByRole('button', { name: 'Adicionar' }).click();
  }

  async importCsv(content) {
    await this.csvForm.locator('input[type=file]').setInputFiles({
      name: 'alunos.csv',
      mimeType: 'text/csv',
      buffer: Buffer.from(content, 'utf-8'),
    });
    await this.csvForm.getByRole('button', { name: 'Importar' }).click();
  }

  async openStudent(email) {
    await this.studentRow(email).getByRole('link', { name: 'Ver detalhes' }).click();
  }
}

/** Detalhes de um aluno na oferta, com o histórico de status (S.03). */
export class SecretaryStudentDetailsPage {
  /** @param {import('@playwright/test').Page} page */
  constructor(page) {
    this.page = page;
    this.heading = page.getByRole('heading', { name: 'Detalhes do aluno' });
    this.info = page.locator('.detail-grid');
    this.statusBadge = this.info.locator('.badge');
    this.historyRows = page.locator('table tbody tr');
  }
}
