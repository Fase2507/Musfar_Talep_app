import { expect, test } from '@playwright/test';

const ELIF = { email: 'elif@musfar.local', sifre: '1234' };

test('giriş yapılır ve talep listesi görünür', async ({ page }, testInfo) => {
  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'İhtiyaçlarınızı tek yerden bildirin.' })).toBeVisible();

  await page.getByLabel('E-posta').fill(ELIF.email);
  await page.getByLabel('Şifre').fill(ELIF.sifre);
  await page.getByRole('button', { name: 'Giriş Yap' }).click();

  await expect(page.getByRole('heading', { name: 'Talepler', exact: true })).toBeVisible();
  await expect(page.getByText('Tuvalet peçetesi bitti').first()).toBeVisible();
  await page.screenshot({
    path: `../docs/feedback/ekranlar/${testInfo.project.name}-01-talep-listesi.png`,
    fullPage: true,
  });
});

test('yeni talep oluşturulur ve detayda görünür', async ({ page }, testInfo) => {
  await page.goto('/giris');
  await page.getByLabel('E-posta').fill(ELIF.email);
  await page.getByLabel('Şifre').fill(ELIF.sifre);
  await page.getByRole('button', { name: 'Giriş Yap' }).click();

  await page.getByRole('link', { name: '+ Yeni Talep' }).click();
  await expect(page.getByRole('heading', { name: 'Yeni Talep' })).toBeVisible();

  const baslik = `Prova talebi ${Date.now()}`;
  await page.getByLabel('Başlık *').fill(baslik);
  await page.getByLabel('Açıklama *').fill('Playwright prova testi için oluşturulmuş talep açıklaması.');
  await page.getByLabel('Kategori *').selectOption('KIRTASIYE');
  await page.getByRole('button', { name: 'Talebi Gönder' }).click();

  await expect(page.getByRole('heading', { name: baslik })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Talep bilgileri' })).toBeVisible();
  await page.screenshot({
    path: `../docs/feedback/ekranlar/${testInfo.project.name}-02-talep-detay.png`,
    fullPage: true,
  });
});

test('hatalı şifre Türkçe hata gösterir', async ({ page }) => {
  await page.goto('/giris');
  await page.getByLabel('E-posta').fill(ELIF.email);
  await page.getByLabel('Şifre').fill('yanlis-sifre');
  await page.getByRole('button', { name: 'Giriş Yap' }).click();

  await expect(page.getByText('E-posta veya şifre hatalı.')).toBeVisible();
});
