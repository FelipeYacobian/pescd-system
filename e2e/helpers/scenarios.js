import { expect } from '@playwright/test';
import { LoginPage, USERS } from '../pages/LoginPage.js';
import { SecretaryOffersPage, OfferFormPage, SecretaryOfferDetailsPage } from '../pages/SecretaryPages.js';

/** Sufixo único, para que os testes possam ser repetidos no mesmo banco. */
export function uniqueId() {
  return `${Date.now()}${Math.floor(Math.random() * 1000)}`;
}

/** Data local daqui a `days` dias (negativo = passado), no formato AAAA-MM-DD. */
export function dateFromToday(days) {
  const date = new Date();
  date.setDate(date.getDate() + days);
  const pad = (n) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

/** Converte AAAA-MM-DD para o formato exibido nas telas (DD/MM/AAAA). */
export function toDisplayDate(isoDate) {
  return isoDate.split('-').reverse().join('/');
}

/** Dados de uma oferta em andamento com nome único. */
export function newOffer() {
  return {
    name: `Oferta E2E ${uniqueId()}`,
    semester: '2026/2',
    startDate: dateFromToday(-10),
    endDate: dateFromToday(90),
    professor: 'César Comin',
  };
}

/** Dados de um aluno com e-mail único. Ele entra com o e-mail e o RA como senha. */
export function newStudent() {
  const id = uniqueId();
  return { fullName: `Aluno E2E ${id}`, email: `aluno${id}@exemplo.com`, ra: id };
}

export async function loginAsSecretary(page) {
  await new LoginPage(page).login(USERS.secretario.username, USERS.secretario.password);
  await expect(new SecretaryOffersPage(page).heading).toBeVisible();
}

/** Como secretário já logado, cria uma oferta e termina na tela de detalhes dela. */
export async function createOffer(page, offer = newOffer()) {
  await new SecretaryOffersPage(page).goto();
  await new SecretaryOffersPage(page).newOfferButton.click();
  await new OfferFormPage(page).create(offer);
  await expect(new SecretaryOfferDetailsPage(page).heading(offer.name)).toBeVisible();
  return offer;
}

/** Entra como secretário e cria uma oferta com um aluno inscrito. */
export async function createOfferWithStudent(page) {
  await loginAsSecretary(page);
  const offer = await createOffer(page);
  const student = newStudent();
  const details = new SecretaryOfferDetailsPage(page);
  await details.addStudent(student);
  await expect(details.studentRow(student.email)).toBeVisible();
  return { offer, student };
}

export async function logout(page) {
  await new LoginPage(page).logout();
  await expect(page).toHaveURL(/\/login$/);
}
