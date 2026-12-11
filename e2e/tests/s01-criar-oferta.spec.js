import { test, expect } from '@playwright/test';
import { OfferFormPage, SecretaryOffersPage, SecretaryOfferDetailsPage } from '../pages/SecretaryPages.js';
import { loginAsSecretary, newOffer, toDisplayDate } from '../helpers/scenarios.js';

// S.01 — Secretário cria uma oferta.
test.describe('S.01 criar oferta', () => {
  test.beforeEach(async ({ page }) => {
    await loginAsSecretary(page);
    await new SecretaryOffersPage(page).newOfferButton.click();
  });

  test('secretário cria uma oferta com dados válidos', async ({ page }) => {
    const offer = newOffer();
    const details = new SecretaryOfferDetailsPage(page);

    await new OfferFormPage(page).create(offer);

    await expect(details.heading(offer.name)).toBeVisible();
    await expect(details.period).toContainText(offer.semester);
    await expect(details.period).toContainText(
      `${toDisplayDate(offer.startDate)} – ${toDisplayDate(offer.endDate)}`);
    await expect(page.getByText(`Responsável: ${offer.professor}`)).toBeVisible();
  });

  test('data de fim igual à de início é recusada', async ({ page }) => {
    const offer = newOffer();
    const form = new OfferFormPage(page);

    await form.create({ ...offer, endDate: offer.startDate });

    await expect(form.error).toHaveText('A data de fim deve ser depois da data de início.');
    const offers = new SecretaryOffersPage(page);
    await offers.goto();
    await expect(offers.rows.first()).toBeVisible();
    await expect(offers.row(offer.name)).toHaveCount(0);
  });
});
