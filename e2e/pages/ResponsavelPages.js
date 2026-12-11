/** PageObjects das telas do professor responsável (PR.04). */

/** Painel com as ofertas pelas quais o professor é responsável. */
export class ResponsavelDashboardPage {
  /** @param {import('@playwright/test').Page} page */
  constructor(page) {
    this.page = page;
    this.heading = page.getByRole('heading', { name: 'Professor responsável' });
  }

  async goto() {
    await this.page.goto('/professor/responsavel');
  }

  /** Abre a área pelo menu superior. */
  async openFromMenu() {
    await this.page.getByRole('link', { name: 'Responsável', exact: true }).click();
  }

  offerCard(offerName) {
    return this.page.locator('.card', { has: this.page.getByRole('heading', { name: offerName }) });
  }

  async openOffer(offerName) {
    await this.offerCard(offerName).getByRole('link', { name: 'Ver oferta' }).click();
  }
}

/** Detalhes da oferta, com busca de alunos pelo nome. */
export class ResponsavelOfferDetailsPage {
  /** @param {import('@playwright/test').Page} page */
  constructor(page) {
    this.page = page;
    this.info = page.locator('.detail-grid');
    this.searchInput = page.getByPlaceholder('Buscar aluno pelo nome');
    this.studentRows = page.locator('table tbody tr');
    this.noStudentsMessage = page.getByText('Nenhum aluno encontrado.');
  }

  heading(offerName) {
    return this.page.getByRole('heading', { name: offerName });
  }

  async search(name) {
    await this.searchInput.fill(name);
    await this.page.getByRole('button', { name: 'Buscar' }).click();
  }
}
