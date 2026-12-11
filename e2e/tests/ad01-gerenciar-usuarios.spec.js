import { test, expect } from '@playwright/test';
import { LoginPage, USERS } from '../pages/LoginPage.js';
import { UsersPage } from '../pages/AdminPages.js';
import { logout, uniqueId } from '../helpers/scenarios.js';

function newUser() {
  const id = uniqueId();
  return {
    fullName: `Usuário E2E ${id}`,
    email: `usuario${id}@exemplo.com`,
    username: `usuario${id}`,
    password: 'senha123',
    role: 'Secretário',
  };
}

async function loginAsAdmin(page) {
  await new LoginPage(page).login(USERS.admin.username, USERS.admin.password);
  const users = new UsersPage(page);
  await expect(users.heading).toBeVisible();
  return users;
}

// AD.01 — Administrador gerencia o cadastro de usuários.
test.describe('AD.01 gerenciar usuários', () => {
  test('administrador cria, edita e remove um usuário', async ({ page }) => {
    const user = newUser();
    const users = await loginAsAdmin(page);

    await users.create(user);
    await expect(users.success).toHaveText('Usuário criado.');
    await expect(users.row(user.email)).toContainText(user.fullName);
    await expect(users.row(user.email)).toContainText('SECRETARIO');

    await users.rename(user.email, `${user.fullName} editado`);
    await expect(users.success).toHaveText('Usuário atualizado.');
    await expect(users.row(user.email)).toContainText(`${user.fullName} editado`);

    await users.remove(user.email);
    await expect(users.success).toHaveText('Usuário removido.');
    await expect(users.row(user.email)).toHaveCount(0);
  });

  test('usuário bloqueado não consegue entrar até ser desbloqueado (Mud1)', async ({ page }) => {
    const user = newUser();
    const login = new LoginPage(page);
    const users = await loginAsAdmin(page);
    await users.create(user);
    await expect(users.statusBadge(user.email)).toHaveText('Ativo');

    // 1) Bloqueado: o login é recusado com uma mensagem clara
    await users.block(user.email);
    await expect(users.statusBadge(user.email)).toHaveText('Bloqueado');
    await logout(page);
    await login.login(user.username, user.password);
    await expect(login.error).toHaveText('Sua conta está bloqueada. Procure o administrador.');
    await expect(page).toHaveURL(/\/login$/);

    // 2) Desbloqueado: o login volta a funcionar
    await loginAsAdmin(page);
    await users.unblock(user.email);
    await expect(users.statusBadge(user.email)).toHaveText('Ativo');
    await logout(page);
    await login.login(user.username, user.password);
    await expect(page).toHaveURL(/\/secretaria\/ofertas$/);

    // 3) Limpeza
    await logout(page);
    await loginAsAdmin(page);
    await users.remove(user.email);
    await expect(users.row(user.email)).toHaveCount(0);
  });

  test('administrador não pode bloquear a si mesmo', async ({ page }) => {
    const users = await loginAsAdmin(page);

    await expect(users.row('admin@pescd.com')).toBeVisible();
    await expect(users.blockButton('admin@pescd.com')).toHaveCount(0);
  });
});
