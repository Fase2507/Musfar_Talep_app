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
