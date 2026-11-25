import { expect, test } from '@playwright/test';
import type { Page } from '@playwright/test';
import { girisTokenAl } from './helpers';

const AMIR = { email: 'murat@musfar.local', sifre: '1234' };
const CALISAN = { email: 'elif@musfar.local', sifre: '1234' };
const ELIFISTIN_EMAIL = 'elif@musfar.local';
const ELIFISTIN_SIFRE = '1234';

let token: string;

test.beforeEach(async ({ request }) => {
  token = await girisTokenAl(request, ELIFISTIN_EMAIL, ELIFISTIN_SIFRE);
});

async function girisYap(page: Page, email: string, sifre: string) {
  await page.goto('/giris');
  await page.getByLabel('E-posta').fill(email);
  await page.getByLabel('Şifre').fill(sifre);
  await page.getByRole('button', { name: 'Giriş Yap' }).click();
  await expect(page.getByRole('heading', { name: 'Talepler', exact: true })).toBeVisible();
}

test('amir aynı birimdeki talebi onaylar', async ({ page, request }, testInfo) => {
  const baslik = `Onay prova talebi ${Date.now()}`;
  const olusturma = await request.post('/api/talepler', {
    headers: { Authorization: `Bearer ${token}` },
    multipart: {
      baslik,
      aciklama: 'Onay akışı prova testi için oluşturulmuş talep açıklaması.',
      kategori: 'KIRTASIYE',
    },
  });
  expect(olusturma.ok()).toBeTruthy();
  const talep = (await olusturma.json()) as { id: number };

  await girisYap(page, AMIR.email, AMIR.sifre);
  await page.goto(`/talep/${talep.id}`);
  await expect(page.getByRole('heading', { name: baslik })).toBeVisible();

  await page.getByLabel('Onay notu (opsiyonel)').fill('Prova onayı');
  await page.getByRole('button', { name: 'Onayla' }).click();

  const onayPenceresi = page.getByRole('dialog');
  await expect(onayPenceresi.getByRole('heading', { name: 'Talebi onayla' })).toBeVisible();
  await onayPenceresi.getByRole('button', { name: 'Onayla', exact: true }).click();

  await expect(page.getByText('Talep onaylandı.')).toBeVisible();
  await expect(page.locator('.durum-etiketi')).toHaveText('Onaylandı');
  await expect(page.getByRole('heading', { name: 'Karar bilgisi' })).toBeVisible();
  await expect(page.getByText('Prova onayı')).toBeVisible();
  await page.screenshot({
    path: `../docs/feedback/ekranlar/${testInfo.project.name}-03-onay.png`,
    fullPage: true,
  });
});

test('amir gerekçeli reddeder', async ({ page, request }, testInfo) => {
  const baslik = `Red prova talebi ${Date.now()}`;
  const olusturma = await request.post('/api/talepler', {
    headers: { Authorization: `Bearer ${token}` },
    multipart: {
      baslik,
      aciklama: 'Red akışı prova testi için oluşturulmuş talep açıklaması.',
      kategori: 'KIRTASIYE',
    },
  });
  expect(olusturma.ok()).toBeTruthy();
  const talep = (await olusturma.json()) as { id: number };

  await girisYap(page, AMIR.email, AMIR.sifre);
  await page.goto(`/talep/${talep.id}`);
  await expect(page.getByRole('heading', { name: baslik })).toBeVisible();

  await page.getByRole('button', { name: 'Reddet' }).click();
  await expect(page.getByText('Red gerekçesi en az 5 karakter olmalıdır.')).toBeVisible();
  await expect(page.getByRole('dialog')).toHaveCount(0);

  await page.getByLabel('Red gerekçesi *').fill('Prova red gerekçesi');
  await page.getByRole('button', { name: 'Reddet' }).click();

  const redPenceresi = page.getByRole('dialog');
  await expect(redPenceresi.getByRole('heading', { name: 'Talebi reddet' })).toBeVisible();
  await redPenceresi.getByRole('button', { name: 'Reddet', exact: true }).click();

  await expect(page.getByText('Talep reddedildi.')).toBeVisible();
  await expect(page.locator('.durum-etiketi')).toHaveText('Reddedildi');
  await expect(page.getByText('Prova red gerekçesi')).toBeVisible();
  await page.screenshot({
    path: `../docs/feedback/ekranlar/${testInfo.project.name}-04-red.png`,
    fullPage: true,
  });
});

test('çalışan detayda karar butonlarını görmez', async ({ page }) => {
  await girisYap(page, CALISAN.email, CALISAN.sifre);
  await page.goto('/talep/1');
  await expect(page.getByRole('heading', { name: 'Talep bilgileri' })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Onayla' })).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Reddet' })).toHaveCount(0);
});
