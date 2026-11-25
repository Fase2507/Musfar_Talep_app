import { expect, test } from '@playwright/test';
import type { APIRequestContext, Page } from '@playwright/test';
import { girisTokenAl } from './helpers';

const ELIF = { email: 'elif@musfar.local', sifre: '1234' };
const BURAK = { email: 'burak@musfar.local', sifre: '1234' };
const ADMIN = { email: 'selin@musfar.local', sifre: '1234' };

async function girisYap(page: Page, email: string, sifre: string) {
  await page.goto('/giris');
  await page.getByLabel('E-posta').fill(email);
  await page.getByLabel('Şifre').fill(sifre);
  await page.getByRole('button', { name: 'Giriş Yap' }).click();
  await expect(page.getByRole('heading', { name: 'Talepler', exact: true })).toBeVisible();
}

async function talepOlustur(request: APIRequestContext, baslik: string): Promise<number> {
  const token = await girisTokenAl(request, ELIF.email, ELIF.sifre);
  const yanit = await request.post('/api/talepler', {
    headers: { Authorization: `Bearer ${token}` },
    multipart: {
      baslik,
      aciklama: 'Silme akışı prova testi için oluşturulmuş talep açıklaması.',
      kategori: 'KIRTASIYE',
    },
  });
  expect(yanit.ok()).toBeTruthy();
  const talep = (await yanit.json()) as { id: number };
  return talep.id;
}

test('sahibi yeni talebini siler, liste ve detaydan kalkar', async ({ page, request }, testInfo) => {
  const baslik = `Silme prova talebi ${Date.now()}`;
  const id = await talepOlustur(request, baslik);

  await girisYap(page, ELIF.email, ELIF.sifre);
  await page.goto(`/talep/${id}`);
  await expect(page.getByRole('heading', { name: baslik })).toBeVisible();

  await page.getByRole('button', { name: 'Talebi Sil' }).click();
  await expect(page.getByRole('dialog')).toBeVisible();
  await expect(
    page.getByText('Bu talebi silmek istediğinize emin misiniz? Bu işlem listeden kaldırır.'),
  ).toBeVisible();

  await page.getByRole('button', { name: 'Sil', exact: true }).click();

  await expect(page).toHaveURL(/\/$/);
  await expect(page.getByText(/talebi silindi\.$/)).toBeVisible();
  await expect(page.getByText(/talep listeleniyor/)).toBeVisible();
  await expect(page.getByRole('link', { name: baslik })).toHaveCount(0);
  await page.screenshot({
    path: `../docs/feedback/ekranlar/${testInfo.project.name}-05-silme.png`,
    fullPage: false,
  });

  const token = await girisTokenAl(request, ELIF.email, ELIF.sifre);
  const detay = await request.get(`/api/talepler/${id}`, { headers: { Authorization: `Bearer ${token}` } });
  expect(detay.status()).toBe(404);
  const foto = await request.get(`/api/talepler/${id}/foto`, { headers: { Authorization: `Bearer ${token}` } });
  expect(foto.status()).toBe(404);

  await page.goto(`/talep/${id}`);
  await expect(page.getByRole('heading', { name: 'Talep açılamadı' })).toBeVisible();
});

test('silme iptal edilirse talep korunur', async ({ page, request }) => {
  const baslik = `Silme iptal talebi ${Date.now()}`;
  const id = await talepOlustur(request, baslik);

  await girisYap(page, ELIF.email, ELIF.sifre);
  await page.goto(`/talep/${id}`);
  await expect(page.getByRole('heading', { name: baslik })).toBeVisible();

  await page.getByRole('button', { name: 'Talebi Sil' }).click();
  await expect(page.getByRole('dialog')).toBeVisible();
  await page.getByRole('button', { name: 'Vazgeç' }).click();

  await expect(page.getByRole('dialog')).toHaveCount(0);
  await expect(page.getByRole('heading', { name: baslik })).toBeVisible();

  const detay = await request.get(`/api/talepler/${id}`);
  expect(detay.status()).toBe(200);

  const token = await girisTokenAl(request, ELIF.email, ELIF.sifre);
  const temizlik = await request.delete(`/api/talepler/${id}`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  expect(temizlik.status()).toBe(204);
});

test('yetkisiz kullanıcı butonu görmez ve API 403 döner', async ({ page, request }) => {
  const baslik = `Silme yetki talebi ${Date.now()}`;
  const id = await talepOlustur(request, baslik);

  await girisYap(page, BURAK.email, BURAK.sifre);
  await page.goto(`/talep/${id}`);
  await expect(page.getByRole('heading', { name: baslik })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Talebi Sil' })).toHaveCount(0);

  const burakToken = await girisTokenAl(request, BURAK.email, BURAK.sifre);
  const dogrudan = await request.delete(`/api/talepler/${id}`, {
    headers: { Authorization: `Bearer ${burakToken}` },
  });
  expect(dogrudan.status()).toBe(403);

  const adminToken = await girisTokenAl(request, ADMIN.email, ADMIN.sifre);
  const temizlik = await request.delete(`/api/talepler/${id}`, {
    headers: { Authorization: `Bearer ${adminToken}` },
  });
  expect(temizlik.status()).toBe(204);
});
