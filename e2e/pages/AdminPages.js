/** PageObject da tela de usuários do administrador (AD.01). */
export class UsersPage {
  /** @param {import('@playwright/test').Page} page */
  constructor(page) {
    this.page = page;
    this.heading = page.getByRole('heading', { name: 'Usuários' });
    this.rows = page.locator('table tbody tr');
    this.form = page.locator('.card', { has: page.getByRole('heading', { name: /^(Novo|Editar) usuário$/ }) });
    this.success = page.locator('.alert-success');
    this.error = page.locator('.alert-error');
  }

  /** Linha da tabela, localizada pelo e-mail (único por usuário). */
  row(email) {
    return this.rows.filter({ hasText: email });
  }

  statusBadge(email) {
    return this.row(email).locator('.badge');
  }

  blockButton(email) {
    return this.row(email).getByRole('button', { name: 'Bloquear', exact: true });
  }

  field(label) {
    return this.form.locator('.form-group', { hasText: label });
  }

  async create({ fullName, email, username, password, role }) {
    await this.field('Nome completo').locator('input').fill(fullName);
    await this.field('E-mail').locator('input').fill(email);
    await this.field('Usuário').locator('input').fill(username);
    await this.field('Senha').locator('input').fill(password);
    await this.field('Perfil').locator('select').selectOption({ label: role });
    await this.form.getByRole('button', { name: 'Criar' }).click();
  }

  async rename(email, newFullName) {
    await this.row(email).getByRole('button', { name: 'Editar' }).click();
    await this.field('Nome completo').locator('input').fill(newFullName);
    await this.form.getByRole('button', { name: 'Salvar' }).click();
  }

  /** Bloquear e remover pedem confirmação em uma caixa do navegador. */
  acceptNextDialog() {
    this.page.once('dialog', (dialog) => dialog.accept());
  }

  async block(email) {
    this.acceptNextDialog();
    await this.blockButton(email).click();
  }

  async unblock(email) {
    await this.row(email).getByRole('button', { name: 'Desbloquear' }).click();
  }

  async remove(email) {
    this.acceptNextDialog();
    await this.row(email).getByRole('button', { name: 'Remover' }).click();
  }
}
