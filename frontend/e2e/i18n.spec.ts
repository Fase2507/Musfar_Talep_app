import { expect, test } from '@playwright/test';
import type { APIRequestContext, Page } from '@playwright/test';
import { girisTokenAl } from './helpers';

const ELIF = { id: 1, email: 'elif@musfar.local', sifre: '1234' };
const AMIR = { email: 'murat@musfar.local', sifre: '1234' };
const ADMIN_ID = 8;

async function diliSec(page: Page, dil: 'TR' | 'EN') {
  await page.getByRole('button', { name: dil, exact: true }).click();
  await expect(page.locator('html')).toHaveAttribute('lang', dil.toLowerCase());
}

async function girisYap(page: Page, email: string, sifre: string, dil: 'TR' | 'EN' = 'TR') {
  await page.goto('/giris');
  if (dil === 'EN') {
    await diliSec(page, 'EN');
  }
  await page.getByLabel(dil === 'EN' ? 'Email' : 'E-posta').fill(email);
  await page.getByLabel(dil === 'EN' ? 'Password' : 'Şifre').fill(sifre);
  await page.getByRole('button', { name: dil === 'EN' ? 'Sign In' : 'Giriş Yap' }).click();
  await expect(
    page.getByRole('heading', { name: dil === 'EN' ? 'Requests' : 'Talepler', exact: true }),
  ).toBeVisible();
}

async function talepOlustur(
  request: APIRequestContext,
  baslik: string,
  tutarTahmini?: string,
): Promise<number> {
  const token = await girisTokenAl(request, 'elif@musfar.local', '1234');
  const yanit = await request.post('/api/talepler', {
    headers: { Authorization: `Bearer ${token}` },
    multipart: {
      baslik,
      aciklama: 'i18n prova testi icin olusturulmus talep aciklamasi.',
      kategori: 'KIRTASIYE',
      ...(tutarTahmini ? { tutarTahmini } : {}),
    },
  });
  expect(yanit.ok()).toBeTruthy();
  const talep = (await yanit.json()) as { id: number };
  return talep.id;
}

async function talepSil(request: APIRequestContext, id: number) {
  const token = await girisTokenAl(request, 'selin@musfar.local', '1234');
  await request.delete(`/api/talepler/${id}`, {
    headers: { Authorization: `Bearer ${token}` },
  });
}

test('varsayilan dil Turkce, secim aninda uygulanir ve yenilemede korunur', async ({ page }) => {
  await page.goto('/');
  await expect(page.locator('html')).toHaveAttribute('lang', 'tr');
  await expect(page).toHaveTitle(/Musfar Talep Sistemi/);
  await expect(
    page.getByRole('heading', { name: 'İhtiyaçlarınızı tek yerden bildirin.' }),
  ).toBeVisible();
  await expect(page.getByRole('button', { name: 'TR', exact: true })).toHaveAttribute(
    'aria-pressed',
    'true',
  );

  await diliSec(page, 'EN');
  await expect(
    page.getByRole('heading', { name: 'Report your needs from one place.' }),
  ).toBeVisible();

  await page.reload();
  await expect(page.locator('html')).toHaveAttribute('lang', 'en');
  await expect(
    page.getByRole('heading', { name: 'Report your needs from one place.' }),
  ).toBeVisible();
  expect(await page.evaluate(() => localStorage.getItem('musfar.dil'))).toBe('en');
});

test('EN giris, liste, filtreler ve detay dili', async ({ page }) => {
  await girisYap(page, ELIF.email, ELIF.sifre, 'EN');

  await expect(page.getByRole('link', { name: '+ New Request' })).toBeVisible();
  await expect(page.getByRole('option', { name: 'All statuses' })).toBeAttached();
  await expect(page.getByRole('option', { name: 'All categories' })).toBeAttached();
  await expect(page.getByLabel('Search requests')).toBeVisible();

  await page.goto('/talep/1');
  await expect(page.getByRole('heading', { name: 'Request details' })).toBeVisible();
  await expect(page.getByText('Requested by')).toBeVisible();
  await expect(page.getByText('Estimated amount')).toBeVisible();
  await expect(page.getByRole('link', { name: '← Requests' })).toBeVisible();

  await page.reload();
  await expect(page.locator('html')).toHaveAttribute('lang', 'en');
  await expect(page.getByRole('heading', { name: 'Request details' })).toBeVisible();
});

test('EN hatali sifre ve form dogrulama mesajlari', async ({ page }) => {
  await page.goto('/giris');
  await diliSec(page, 'EN');

  await page.getByLabel('Email').fill(ELIF.email);
  await page.getByLabel('Password').fill('yanlis-sifre');
  await page.getByRole('button', { name: 'Sign In' }).click();
  await expect(page.getByText('Invalid email or password.')).toBeVisible();

  await page.getByLabel('Password').fill(ELIF.sifre);
  await page.getByRole('button', { name: 'Sign In' }).click();
  await expect(page.getByRole('heading', { name: 'Requests', exact: true })).toBeVisible();

  await page.getByRole('link', { name: '+ New Request' }).click();
  await page.getByLabel('Title *').fill('ab');
  await page.getByLabel('Description *').fill('This description is long enough.');
  await page.getByLabel('Category *').selectOption('KIRTASIYE');
  await page.getByRole('button', { name: 'Submit Request' }).click();
  await expect(page.getByText('Title must be at least 3 characters.')).toBeVisible();
});

test('EN onay ve red akisi', async ({ page, request }, testInfo) => {
  const onayBaslik = `i18n approve ${testInfo.project.name} ${Date.now()}`;
  const redBaslik = `i18n reject ${testInfo.project.name} ${Date.now()}`;
  const onayId = await talepOlustur(request, onayBaslik);
  const redId = await talepOlustur(request, redBaslik);

  await girisYap(page, AMIR.email, AMIR.sifre, 'EN');

  await page.goto(`/talep/${onayId}`);
  await expect(page.getByRole('button', { name: 'Approve' })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Reject' })).toBeVisible();
  await page.getByLabel('Approval note (optional)').fill('Approved in i18n test');
  await page.getByRole('button', { name: 'Approve' }).click();

  const onayPenceresi = page.getByRole('dialog');
  await expect(onayPenceresi.getByRole('heading', { name: 'Approve request' })).toBeVisible();
  await onayPenceresi.getByRole('button', { name: 'Approve', exact: true }).click();

  await expect(page.getByText('Request approved.')).toBeVisible();
  await expect(page.locator('.durum-etiketi')).toHaveText('Approved');

  await page.goto(`/talep/${redId}`);
  await page.getByRole('button', { name: 'Reject' }).click();
  await expect(page.getByText('Rejection reason must be at least 5 characters.')).toBeVisible();
  await expect(page.getByRole('dialog')).toHaveCount(0);
  await page.getByLabel('Rejection reason *').fill('Budget exceeded');
  await page.getByRole('button', { name: 'Reject' }).click();

  const redPenceresi = page.getByRole('dialog');
  await expect(redPenceresi.getByRole('heading', { name: 'Reject request' })).toBeVisible();
  await redPenceresi.getByRole('button', { name: 'Reject', exact: true }).click();

  await expect(page.getByText('Request rejected.')).toBeVisible();
  await expect(page.locator('.durum-etiketi')).toHaveText('Rejected');
  await expect(page.getByText('Budget exceeded')).toBeVisible();

  await talepSil(request, onayId);
  await talepSil(request, redId);
});

test('EN silme dialogu ve 404 ekrani', async ({ page, request }, testInfo) => {
  const baslik = `i18n delete ${testInfo.project.name} ${Date.now()}`;
  const id = await talepOlustur(request, baslik);

  await girisYap(page, ELIF.email, ELIF.sifre, 'EN');
  await page.goto(`/talep/${id}`);
  await expect(page.getByRole('heading', { name: baslik })).toBeVisible();

  await page.getByRole('button', { name: 'Delete Request' }).click();
  await expect(page.getByRole('heading', { name: 'Delete request' })).toBeVisible();
  await expect(
    page.getByText('Are you sure you want to delete this request? This removes it from the list.'),
  ).toBeVisible();
  await page.getByRole('button', { name: 'Cancel' }).click();
  await expect(page.getByRole('dialog')).toHaveCount(0);

  await page.getByRole('button', { name: 'Delete Request' }).click();
  await page.getByRole('button', { name: 'Delete', exact: true }).click();
  await expect(page).toHaveURL(/\/$/);
  await expect(page.getByText('Request deleted.')).toBeVisible();

  await page.goto(`/talep/${id}`);
  await expect(page.getByRole('heading', { name: 'Request could not be opened' })).toBeVisible();
  await expect(page.getByText('Request not found.')).toBeVisible();
});

test('cogul metinler TR ve EN icin 1, 2, 3 kayit', async ({ page, request }, testInfo) => {
  const onek = `i18n plural ${testInfo.project.name} ${Date.now()}`;
  const idler: number[] = [];

  for (const adet of [1, 2, 3]) {
    for (let sira = 0; sira < adet; sira += 1) {
      idler.push(await talepOlustur(request, `${onek} ${adet} ${sira}`));
    }
  }

  await girisYap(page, ELIF.email, ELIF.sifre);
  let arama = page.getByRole('searchbox');

  for (const adet of [1, 2, 3]) {
    await arama.fill(`${onek} ${adet}`);
    await expect(page.getByText(`${adet} talep listeleniyor`)).toBeVisible();
  }

  await diliSec(page, 'EN');
  arama = page.getByRole('searchbox');
  for (const adet of [1, 2, 3]) {
    await arama.fill(`${onek} ${adet}`);
    const beklenen = adet === 1 ? '1 request listed' : `${adet} requests listed`;
    await expect(page.getByText(beklenen)).toBeVisible();
  }

  for (const id of idler) {
    await talepSil(request, id);
  }
});

test('tutar secilen dile gore bicimlenir', async ({ page, request }, testInfo) => {
  const baslik = `i18n amount ${testInfo.project.name} ${Date.now()}`;
  const id = await talepOlustur(request, baslik, '1234.5');

  await girisYap(page, ELIF.email, ELIF.sifre);
  await page.goto(`/talep/${id}`);
  await expect(page.getByText(/1\.234,50/)).toBeVisible();

  await diliSec(page, 'EN');
  await expect(page.getByText(/1,234\.50/)).toBeVisible();

  await talepSil(request, id);
});
