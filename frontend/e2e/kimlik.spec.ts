import { expect, test } from '@playwright/test';
import type { APIRequestContext, Page } from '@playwright/test';
import { girisTokenAl } from './helpers';

test.setTimeout(90_000);

const SELIN = { email: 'selin@musfar.local', sifre: '1234' };
const ELIF = { email: 'elif@musfar.local', sifre: '1234' };

const PNG_1PX = Buffer.from(
  'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==',
  'base64',
);

async function girisYap(page: Page, email: string, sifre: string) {
  await page.goto('/giris');
  await page.getByLabel('E-posta').fill(email);
  await page.getByLabel('Şifre').fill(sifre);
  await page.getByRole('button', { name: 'Giriş Yap' }).click();
}

async function girisBekle(page: Page) {
  await expect(page.getByRole('heading', { name: 'Talepler', exact: true })).toBeVisible();
}

async function cikisYap(page: Page) {
  await page.getByRole('button', { name: 'Çıkış' }).click();
  await expect(page.getByRole('heading', { name: 'İhtiyaçlarınızı tek yerden bildirin.' })).toBeVisible();
}

test('kayit formu hatalari ve e-posta akisi TR/EN', async ({ page }, testInfo) => {
  await page.goto('/kayit');
  await expect(page.getByRole('heading', { name: 'Kayıt ol' })).toBeVisible();

  await page.getByLabel('Ad soyad').fill('E2E Kayım');
  await page.getByLabel('E-posta').fill(`e2e-kayit-${Date.now()}@musfar.local`);
  await page.getByLabel('Birim').fill('E2E');
  await page.getByLabel('Şifre', { exact: true }).fill('Deneme1234');
  await page.getByLabel('Şifre tekrar').fill('deneme1234');
  await page.getByRole('button', { name: 'Kayıt ol' }).click();
  await expect(page.getByText('Şifreler eşleşmiyor.')).toBeVisible();

  await page.getByLabel('Şifre tekrar').fill('Deneme1234');
  await page.getByLabel('E-posta').fill(ELIF.email);
  await page.getByRole('button', { name: 'Kayıt ol' }).click();
  await expect(page.getByText('Bu e-posta zaten kayıtlı.')).toBeVisible();

  await page.addInitScript(() => localStorage.setItem('musfar.dil', 'en'));
  await page.reload();
  await expect(page.getByRole('heading', { name: 'Sign up' })).toBeVisible();
  await expect(page.getByLabel('Email')).toBeVisible();
  await page.getByLabel('Full name').fill('E2E Kayim');
  await page.getByLabel('Email').fill(ELIF.email);
  await page.getByLabel('Department').fill('E2E');
  await page.getByLabel('Password', { exact: true }).fill('Deneme1234');
  await page.getByLabel('Password repeat').fill('Deneme1234');
  await page.getByRole('button', { name: 'Sign up' }).click();
  await expect(page.getByText('Email already registered.')).toBeVisible();
  await page.screenshot({
    path: `../docs/feedback/ekranlar/${testInfo.project.name}-11-kayit.png`,
    fullPage: true,
  });
});

test('kod dogrulama sayfasi yanlis kod ve cooldown', async ({ page }, testInfo) => {
  const yalinEmail = `e2e-dogrula-${Date.now()}@musfar.local`;
  await page.goto(`/kayit/dogrula?email=${encodeURIComponent(yalinEmail)}`);
  await expect(page.getByRole('heading', { name: 'Kodu doğrula' })).toBeVisible();
  await expect(page.getByText('15 dakika geçerlidir')).toBeVisible();

  await page.getByLabel('Doğrulama kodu').fill('000000');
  await page.getByRole('button', { name: 'Doğrula', exact: true }).click();
  await expect(page.getByText('Geçersiz kod.')).toBeVisible();

  const yeniden = page.getByRole('button', { name: 'Kodu yeniden gönder' });
  await yeniden.click();
  const geriSayim = page.getByRole('button', { name: /^\d+s$/ });
  await expect(geriSayim).toBeVisible({ timeout: 15_000 });
  await expect(geriSayim).toBeDisabled();
  await page.screenshot({
    path: `../docs/feedback/ekranlar/${testInfo.project.name}-12-dogrula-hata.png`,
    fullPage: true,
  });
});

test('sifremi unuttum genel mesaj ve sifre sirfirla hatalari', async ({ page }, testInfo) => {
  const yalinEmail = `e2e-unuttum-${Date.now()}@musfar.local`;
  await page.goto('/sifremi-unuttum');
  await expect(page.getByRole('heading', { name: 'Şifremi unuttum' })).toBeVisible();

  await page.getByLabel('E-posta').fill(yalinEmail);
  await page.getByRole('button', { name: 'Gönder', exact: true }).click();
  await expect(page.getByText('E-posta gönderildi.')).toBeVisible({ timeout: 15_000 });
  await expect(page).toHaveURL(/\/sifre-sifirla\?email=/, { timeout: 15_000 });

  await expect(page.getByRole('heading', { name: 'Şifre sıfırla' })).toBeVisible();
  await page.getByLabel('Doğrulama kodu').fill('000000');
  await page.getByLabel('Yeni şifre', { exact: true }).fill('YeniParola9x');
  await page.getByLabel('Şifre tekrar').fill('YeniParola9x');
  await page.getByRole('button', { name: 'Kaydet' }).click();
  await expect(page.getByText('Geçersiz kod.')).toBeVisible();

  await page.getByLabel('Yeni şifre', { exact: true }).fill('1234');
  await page.getByLabel('Şifre tekrar').fill('1234');
  await page.getByRole('button', { name: 'Kaydet' }).click();
  await expect(page.getByText('Şifre en az 8 karakter, bir harf ve bir rakam içermelidir.')).toBeVisible();
  await page.screenshot({
    path: `../docs/feedback/ekranlar/${testInfo.project.name}-13-sifre-sifirla.png`,
    fullPage: true,
  });
});

test('admin kullanici olusturur, kullanici giris yapar, duzenlenir, pasiflestirilir ve aktiflestirilir', async ({
  page,
}, testInfo) => {
  const eposta = `e2e-admin-${Date.now()}@musfar.local`;
  const sifre = 'Deneme1234';

  await girisYap(page, SELIN.email, SELIN.sifre);
  await girisBekle(page);
  await page.getByRole('link', { name: 'Kullanıcılar' }).click();
  await expect(page.getByRole('heading', { name: 'Kullanıcı yönetimi' })).toBeVisible();
  await expect(page.getByRole('cell', { name: 'Elif Yılmaz' })).toBeVisible();

  await page.getByRole('button', { name: 'Yeni kullanıcı' }).click();
  const dalog = page.getByRole('dialog');
  await expect(dalog.getByRole('heading', { name: 'Yeni kullanıcı' })).toBeVisible();
  await dalog.getByLabel('Ad soyad').fill('E2E Denemeci');
  await dalog.getByLabel('E-posta').fill(eposta);
  await dalog.getByLabel('Rol').selectOption('CALISAN');
  await dalog.getByLabel('Birim', { exact: true }).fill('E2E');
  await dalog.getByLabel('Şifre (isteğe bağlı)').fill(sifre);
  await dalog.getByRole('button', { name: 'Oluştur' }).click();
  await expect(page.getByText('Kullanıcı oluşturuldu.')).toBeVisible();
  await expect(dalog).toHaveCount(0);
  const satir = page.locator('tr', { hasText: eposta });
  await expect(satir.getByRole('cell', { name: 'E2E Denemeci', exact: true })).toBeVisible();
  await expect(satir.getByRole('cell', { name: eposta })).toBeVisible();
  await page.screenshot({
    path: `../docs/feedback/ekranlar/${testInfo.project.name}-14-admin-kullanici.png`,
    fullPage: true,
  });

  await cikisYap(page);
  await girisYap(page, eposta, sifre);
  await girisBekle(page);

  await cikisYap(page);
  await girisYap(page, SELIN.email, SELIN.sifre);
  await girisBekle(page);
  await page.getByRole('link', { name: 'Kullanıcılar' }).click();
  await expect(page.getByRole('heading', { name: 'Kullanıcı yönetimi' })).toBeVisible();

  const satirGuncel = page.locator('tr', { hasText: eposta });
  await satirGuncel.getByRole('button', { name: 'Düzenle' }).click();
  await expect(page.getByRole('dialog').getByRole('heading', { name: 'Kullanıcıyı düzenle' })).toBeVisible();
  await page.getByRole('dialog').getByLabel('Ad soyad').fill('E2E Denemeci Yeni');
  await page.getByRole('dialog').getByRole('button', { name: 'Kaydet' }).click();
  await expect(page.getByText('Kullanıcı güncellendi.')).toBeVisible();
  await expect(satirGuncel.getByRole('cell', { name: 'E2E Denemeci Yeni', exact: true })).toBeVisible();

  await satirGuncel.getByRole('button', { name: 'Pasifleştir' }).click();
  await expect(page.getByText('Kullanıcı pasifleştirildi.')).toBeVisible();
  await expect(satirGuncel).toBeVisible();

  await cikisYap(page);
  await girisYap(page, eposta, sifre);
  await expect(page.getByText('Hesap pasif.')).toBeVisible();
  await page.screenshot({
    path: `../docs/feedback/ekranlar/${testInfo.project.name}-15-pasif-hesap.png`,
    fullPage: false,
  });

  await girisYap(page, SELIN.email, SELIN.sifre);
  await girisBekle(page);
  await page.getByRole('link', { name: 'Kullanıcılar' }).click();
  const satirSon = page.locator('tr', { hasText: eposta });
  await satirSon.getByRole('button', { name: 'Aktifleştir' }).click();
  await expect(page.getByText('Kullanıcı aktifleştirildi.')).toBeVisible();
  await expect(satirSon.getByRole('button', { name: 'Pasifleştir' })).toBeVisible();

  await satirSon.getByRole('button', { name: 'Pasifleştir' }).click();
  await expect(page.getByText('Kullanıcı pasifleştirildi.')).toBeVisible();
});

test('calisan yonetim kullanici sayfasna erisemez ve API 403 doner', async ({ page, request }) => {
  const token = await girisTokenAl(request, ELIF.email, ELIF.sifre);
  await girisYap(page, ELIF.email, ELIF.sifre);
  await girisBekle(page);
  await expect(page.getByRole('link', { name: 'Kullanıcılar' })).toHaveCount(0);

  await page.goto('/yonetim/kullanicilar');
  await expect(page.getByText('Bu işlem için yetkiniz yok.')).toBeVisible();

  const erisim = await request.get('/api/admin/kullanicilar', {
    headers: { Authorization: `Bearer ${token}` },
  });
  expect(erisim.status()).toBe(403);

  const anonim = await request.get('/api/admin/kullanicilar');
  expect(anonim.status()).toBe(401);
});

test('foto akisi token ile gorunur, tokensiz 401 ve temizlik yapilir', async ({
  page,
  request,
}, testInfo) => {
  const elifToken = await girisTokenAl(request, ELIF.email, ELIF.sifre);
  const adminToken = await girisTokenAl(request, SELIN.email, SELIN.sifre);
  const baslik = `Foto prova ${Date.now()}`;

  const olusturma = await request.post('/api/talepler', {
    headers: { Authorization: `Bearer ${elifToken}` },
    multipart: {
      baslik,
      aciklama: 'Fotoğraflı talep prova akışı için oluşturuldu.',
      kategori: 'KIRTASIYE',
      foto: { name: 'prova.png', mimeType: 'image/png', buffer: PNG_1PX },
    },
  });
  expect(olusturma.ok()).toBeTruthy();
  const talep = (await olusturma.json()) as { id: number };

  const tokenlessiz = await request.get(`/api/talepler/${talep.id}/foto`);
  expect(tokenlessiz.status()).toBe(401);

  const tokenle = await request.get(`/api/talepler/${talep.id}/foto`, {
    headers: { Authorization: `Bearer ${elifToken}` },
  });
  expect(tokenle.status()).toBe(200);
  expect(tokenle.headers()['content-type']).toContain('image/');

  await girisYap(page, ELIF.email, ELIF.sifre);
  await girisBekle(page);
  const kartim = page.locator('.talep-kart').filter({ hasText: baslik });
  await expect(kartim).toBeVisible();
  await expect(kartim.getByRole('img', { name: 'prova.png' })).toBeVisible();

  await page.goto(`/talep/${talep.id}`);
  await expect(page.getByRole('heading', { name: baslik })).toBeVisible();
  await expect(page.getByRole('img', { name: 'prova.png' })).toBeVisible();
  await page.screenshot({
    path: `../docs/feedback/ekranlar/${testInfo.project.name}-16-foto-detay.png`,
    fullPage: true,
  });

  const silme = await request.delete(`/api/talepler/${talep.id}`, {
    headers: { Authorization: `Bearer ${elifToken}` },
  });
  expect(silme.status()).toBe(204);
  const kalicisil = await request.delete(`/api/talepler/${talep.id}/kalici`, {
    headers: { Authorization: `Bearer ${adminToken}` },
  });
  expect(kalicisil.status()).toBe(204);
});
