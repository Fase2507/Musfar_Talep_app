import { expect, test } from '@playwright/test';
import type { Page } from '@playwright/test';

async function girisYap(page: Page, email: string) {
  await page.goto('/giris');
  await page.getByLabel('E-posta').fill(email);
  await page.getByLabel('Şifre').fill('1234');
  await page.getByRole('button', { name: 'Giriş Yap' }).click();
  await expect(page.getByRole('heading', { name: 'Talepler', exact: true })).toBeVisible();
}

test('çalışan varsayılan olarak kendi taleplerini görür', async ({ page }) => {
  await girisYap(page, 'elif@musfar.local');

  await expect(page.getByLabel('Görünüm')).toHaveValue('varsayilan');
  await expect(page.getByRole('option', { name: 'Kendi taleplerim' })).toBeAttached();
  await expect
    .poll(async () => {
      const sahipler = await page.locator('.kart-alt span:first-child').allTextContents();
      return sahipler.length > 0 && sahipler.every((sahip) => sahip.includes('Elif Yılmaz'));
    })
    .toBeTruthy();

  await page.getByLabel('Görünüm').selectOption('tumu');
  await expect
    .poll(async () => {
      const sahipler = await page.locator('.kart-alt span:first-child').allTextContents();
      return sahipler.some((sahip) => !sahip.includes('Elif Yılmaz'));
    })
    .toBeTruthy();
});

test('amir varsayılan olarak biriminin karar bekleyenlerini görür', async ({ page }) => {
  await girisYap(page, 'murat@musfar.local');

  await expect(page.getByLabel('Görünüm')).toHaveValue('varsayilan');
  await expect(page.getByRole('option', { name: 'Birimim (karar bekleyenler)' })).toBeAttached();
  await expect
    .poll(async () => {
      const birimler = await page.locator('.kart-alt span:first-child').allTextContents();
      const durumlar = await page.locator('.durum-etiketi').allTextContents();
      return (
        birimler.length > 0 &&
        birimler.every((birim) => birim.includes('İdari İşler')) &&
        durumlar.every((durum) => durum === 'Yeni' || durum === 'Onay Bekliyor')
      );
    })
    .toBeTruthy();
});

test('satın alma yeni talep oluşturabilir ve tüm talepleri görür', async ({ page }) => {
  await girisYap(page, 'zeynep@musfar.local');

  await expect(page.getByRole('link', { name: '+ Yeni Talep', exact: true })).toHaveCount(1);
  await expect(page.getByRole('link', { name: 'Yeni Talep', exact: true })).toHaveCount(1);
  await expect(page.getByLabel('Görünüm')).toHaveValue('tumu');
  await expect
    .poll(async () => (await page.locator('.talep-kart').count()) > 0)
    .toBeTruthy();
});

test('yönetici tüm birimlerin taleplerini görür', async ({ page }) => {
  await girisYap(page, 'selin@musfar.local');

  await expect(page.getByLabel('Görünüm')).toHaveValue('tumu');
  await expect
    .poll(async () => {
      const metin = await page.locator('.talep-izgara').innerText();
      return metin.includes('Elif Yılmaz') && metin.includes('Burak Şen');
    })
    .toBeTruthy();
});
