import { expect, test } from '@playwright/test';
import type { APIRequestContext, Page } from '@playwright/test';
import { girisTokenAl } from './helpers';

const ELIF = { email: 'elif@musfar.local', sifre: '1234' };
const BURAK = { email: 'burak@musfar.local', sifre: '1234' };
const ADMIN = { email: 'selin@musfar.local', sifre: '1234' };

type Kisi = { email: string; sifre: string };

async function diliSec(page: Page, dil: 'TR' | 'EN') {
  await page.getByRole('button', { name: dil, exact: true }).click();
  await expect(page.locator('html')).toHaveAttribute('lang', dil.toLowerCase());
}

async function girisYap(page: Page, kisi: Kisi, dil: 'TR' | 'EN' = 'TR') {
  await page.goto('/giris');
  if (dil === 'EN') {
    await diliSec(page, 'EN');
  }
  await page.getByLabel(dil === 'EN' ? 'Email' : 'E-posta').fill(kisi.email);
  await page.getByLabel(dil === 'EN' ? 'Password' : 'Şifre').fill(kisi.sifre);
  await page.getByRole('button', { name: dil === 'EN' ? 'Sign In' : 'Giriş Yap' }).click();
  await expect(
    page.getByRole('heading', { name: dil === 'EN' ? 'Requests' : 'Talepler', exact: true }),
  ).toBeVisible();
}

async function talepOlustur(
  request: APIRequestContext,
  kullanici: Kisi,
  baslik: string,
): Promise<number> {
  const token = await girisTokenAl(request, kullanici.email, kullanici.sifre);
  const yanit = await request.post('/api/talepler', {
    headers: { Authorization: `Bearer ${token}` },
    multipart: {
      baslik,
      aciklama: 'Çöp kutusu prova testi için oluşturulmuş talep açıklaması.',
      kategori: 'KIRTASIYE',
    },
  });
  expect(yanit.ok()).toBeTruthy();
  const talep = (await yanit.json()) as { id: number };
  return talep.id;
}

async function softSil(request: APIRequestContext, id: number, kullanici: Kisi) {
  const token = await girisTokenAl(request, kullanici.email, kullanici.sifre);
  const yanit = await request.delete(`/api/talepler/${id}`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  expect(yanit.status()).toBe(204);
}

async function kaliciSil(request: APIRequestContext, id: number) {
  const token = await girisTokenAl(request, ADMIN.email, ADMIN.sifre);
  const yanit = await request.delete(`/api/talepler/${id}/kalici`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  expect([204, 404]).toContain(yanit.status());
}

async function tamamenTemizle(request: APIRequestContext, id: number) {
  const token = await girisTokenAl(request, ADMIN.email, ADMIN.sifre);
  await request.delete(`/api/talepler/${id}`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  await kaliciSil(request, id);
}

test('yonetici silinmis talebi cop kutusunda gorur ve geri yukler', async ({
  page,
  request,
}, testInfo) => {
  const baslik = `Cop geri yukle ${testInfo.project.name} ${Date.now()}`;
  const id = await talepOlustur(request, ELIF, baslik);
  await softSil(request, id, ADMIN);

  await girisYap(page, ADMIN);
  await page.getByRole('link', { name: 'Çöp Kutusu' }).click();
  await expect(page.getByRole('heading', { name: 'Çöp Kutusu', exact: true })).toBeVisible();

  await page.getByRole('searchbox').fill(baslik);
  const kart = page.locator('article', { hasText: baslik });
  await expect(kart).toBeVisible();
  await expect(kart.getByText('Selin Koç')).toBeVisible();
  await expect(kart.getByText('İdari İşler')).toBeVisible();

  await kart.getByRole('button', { name: 'Geri yükle', exact: true }).click();
  const dialog = page.getByRole('dialog');
  await expect(dialog).toBeVisible();
  await expect(dialog.getByText(baslik)).toBeVisible();
  await dialog.getByRole('button', { name: 'Geri Yükle', exact: true }).click();

  await expect(page.getByText('Talep geri yüklendi. Talepler listesinde görüntüleniyor.')).toBeVisible();
  await expect(page.getByText(baslik)).toHaveCount(0);

  await page.goto('/');
  await expect(page.getByRole('link', { name: baslik })).toBeVisible();
  const token = await girisTokenAl(request, ADMIN.email, ADMIN.sifre);
  expect((await request.get(`/api/talepler/${id}`, { headers: { Authorization: `Bearer ${token}` } })).status()).toBe(200);

  await tamamenTemizle(request, id);
});

test('calisan yalniz kendi silinmis talebini gorur ve kendi sildigini geri yukler', async ({
  page,
  request,
}, testInfo) => {
  const onek = `Cop sahiplik ${testInfo.project.name} ${Date.now()}`;
  const elifBaslik = `${onek} elif`;
  const burakBaslik = `${onek} burak`;
  const elifId = await talepOlustur(request, ELIF, elifBaslik);
  const burakId = await talepOlustur(request, BURAK, burakBaslik);
  await softSil(request, elifId, ADMIN);
  await softSil(request, burakId, BURAK);

  await girisYap(page, BURAK);
  await page.getByRole('link', { name: 'Çöp Kutusu' }).click();
  await page.getByRole('searchbox').fill(onek);

  await expect(page.getByText(burakBaslik)).toBeVisible();
  await expect(page.getByText(elifBaslik)).toHaveCount(0);

  const kart = page.locator('article', { hasText: burakBaslik });
  await expect(kart.getByRole('button', { name: 'Geri yükle', exact: true })).toBeVisible();
  await expect(kart.getByRole('button', { name: 'Kalıcı sil', exact: true })).toHaveCount(0);

  await kart.getByRole('button', { name: 'Geri yükle', exact: true }).click();
  await page
    .getByRole('dialog')
    .getByRole('button', { name: 'Geri Yükle', exact: true })
    .click();
  await expect(page.getByText('Talep geri yüklendi. Talepler listesinde görüntüleniyor.')).toBeVisible();

  await page.goto('/');
  await expect(page.getByRole('link', { name: burakBaslik })).toBeVisible();

  await tamamenTemizle(request, burakId);
  const adminToken = await girisTokenAl(request, ADMIN.email, ADMIN.sifre);
  await request.delete(`/api/talepler/${elifId}/kalici`, {
    headers: { Authorization: `Bearer ${adminToken}` },
  });
});

test('eslesmeyen aramada bos durum gosterilir', async ({ page }) => {
  await girisYap(page, ADMIN);
  await page.goto('/cop-kutusu');

  await page.getByRole('searchbox').fill(`eslesmeyen-${Date.now()}`);
  await expect(page.getByRole('heading', { name: 'Çöp kutusu boş' })).toBeVisible();
  await expect(page.getByText('Aramanızla eşleşen silinmiş talep yok.')).toBeVisible();
});

test('yonetici kalici siler, dialog geri alinamaz uyarisi verir ve kayit 404 olur', async ({
  page,
  request,
}, testInfo) => {
  const baslik = `Cop kalici sil ${testInfo.project.name} ${Date.now()}`;
  const id = await talepOlustur(request, ELIF, baslik);
  await softSil(request, id, ADMIN);

  const adminToken = await girisTokenAl(request, ADMIN.email, ADMIN.sifre);
  expect((await request.get(`/api/talepler/${id}`, { headers: { Authorization: `Bearer ${adminToken}` } })).status()).toBe(404);

  await girisYap(page, ADMIN);
  await page.goto('/cop-kutusu');
  await page.getByRole('searchbox').fill(baslik);

  const kart = page.locator('article', { hasText: baslik });
  await expect(kart).toBeVisible();
  await kart.getByRole('button', { name: 'Kalıcı sil', exact: true }).click();

  const dialog = page.getByRole('dialog');
  await expect(dialog.getByRole('heading', { name: 'Talebi kalıcı sil' })).toBeVisible();
  await expect(dialog.getByText(baslik)).toBeVisible();
  await expect(dialog.getByText('Bu işlem geri alınamaz.')).toBeVisible();

  for (let adim = 0; adim < 3; adim += 1) {
    await page.keyboard.press('Tab');
  }
  expect(
    await page.evaluate(() => document.activeElement?.closest('[role="dialog"]') !== null),
  ).toBe(true);

  await page.keyboard.press('Escape');
  await expect(dialog).toHaveCount(0);

  await kart.getByRole('button', { name: 'Kalıcı sil', exact: true }).click();
  await page
    .getByRole('dialog')
    .getByRole('button', { name: 'Kalıcı Sil', exact: true })
    .click();

  await expect(page.getByText('Talep kalıcı olarak silindi.')).toBeVisible();
  await expect(page.getByText(baslik)).toHaveCount(0);
  expect((await request.get(`/api/talepler/${id}`, { headers: { Authorization: `Bearer ${adminToken}` } })).status()).toBe(404);

  const tekrar = await request.delete(`/api/talepler/${id}/kalici`, {
    headers: { Authorization: `Bearer ${adminToken}` },
  });
  expect(tekrar.status()).toBe(404);
});

test('cop kutusu TR ve EN metinleri, dil kaliciligi ve giris yonlendirmesi', async ({ page }) => {
  await page.goto('/cop-kutusu');
  await expect(page).toHaveURL(/\/giris$/);
  await expect(page.getByRole('heading', { name: 'Giriş yap' })).toBeVisible();

  await diliSec(page, 'EN');
  await page.getByLabel('Email').fill(ADMIN.email);
  await page.getByLabel('Password').fill(ADMIN.sifre);
  await page.getByRole('button', { name: 'Sign In' }).click();

  await page.getByRole('link', { name: 'Trash' }).click();
  await expect(page.getByRole('heading', { name: 'Trash', exact: true })).toBeVisible();
  await expect(page.getByLabel('Search deleted requests')).toBeVisible();
  await expect(page.getByText(/deleted requests?$/)).toBeVisible();

  await page.reload();
  await expect(page.locator('html')).toHaveAttribute('lang', 'en');
  await expect(page.getByRole('heading', { name: 'Trash', exact: true })).toBeVisible();

  await diliSec(page, 'TR');
  await expect(page.getByRole('heading', { name: 'Çöp Kutusu', exact: true })).toBeVisible();
  await expect(page.getByLabel('Silinmiş taleplerde ara')).toBeVisible();
});
