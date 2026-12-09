/** PageObject da listagem pública de ofertas (V.01). */
export class PublicOffersPage {
  /** @param {import('@playwright/test').Page} page */
  constructor(page) {
    this.page = page;
    this.heading = page.getByRole('heading', { name: 'Ofertas públicas' });
    this.rows = page.locator('table tbody tr');
  }

  async goto() {
    await this.page.goto('/ofertas');
  }

  row(offerName) {
    return this.rows.filter({ hasText: offerName });
  }
}
