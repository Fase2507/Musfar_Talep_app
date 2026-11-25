import type { APIRequestContext } from '@playwright/test';

export async function girisTokenAl(
  request: APIRequestContext,
  email: string,
  sifre: string,
): Promise<string> {
  const yanit = await request.post('/api/auth/login', {
    headers: { 'Content-Type': 'application/json' },
    data: { email, sifre },
  });
  if (!yanit.ok()) {
    throw new Error(`Giriş başarısız: ${yanit.status()}`);
  }
  const govde = (await yanit.json()) as { token: string };
  return govde.token;
}

export async function apiTalepOlustur(
  request: APIRequestContext,
  token: string,
  baslik: string,
  aciklama: string,
): Promise<number> {
  const yanit = await request.post('/api/talepler', {
    headers: { Authorization: `Bearer ${token}` },
    multipart: {
      baslik,
      aciklama,
      kategori: 'KIRTASIYE',
    },
  });
  if (!yanit.ok()) {
    throw new Error(`Talep oluşturulamadı: ${yanit.status()}`);
  }
  const govde = (await yanit.json()) as { id: number };
  return govde.id;
}

export async function apiTalepSil(
  request: APIRequestContext,
  token: string,
  id: number,
): Promise<void> {
  await request.delete(`/api/talepler/${id}`, {
    headers: { Authorization: `Bearer ${token}` },
  });
}
