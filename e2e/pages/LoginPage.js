/**
 * PageObject da tela de login (U.01). Os testes só chamam estes métodos;
 * se a tela mudar, só este arquivo precisa ser ajustado.
 */
export class LoginPage {
  /** @param {import('@playwright/test').Page} page */
  constructor(page) {
    this.page = page;
    this.username = page.locator('#username');
    this.password = page.locator('#password');
    this.submit = page.getByRole('button', { name: 'Entrar' });
    this.error = page.locator('.alert-error');
  }

  async goto() {
    await this.page.goto('/login');
  }

  async login(username, password) {
    await this.goto();
    await this.username.fill(username);
    await this.password.fill(password);
    await this.submit.click();
  }

  async logout() {
    await this.page.getByRole('button', { name: 'Sair' }).click();
  }
}

/** Usuários do seed (DataInitializer). */
export const USERS = {
  admin: { username: 'admin', password: 'admin123' },
  secretario: { username: 'secretario', password: '123456' },
  aluno: { username: 'lferreira', password: '123456' },
  alunoPlanoEnviado: { username: 'jlima', password: '123456', fullName: 'João Lima' },
  supervisorLevada: { username: 'alevada', password: '123456' },
  supervisorEndo: { username: 'aendo', password: '123456' },
};
