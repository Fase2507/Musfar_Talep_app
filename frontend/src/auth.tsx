import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import type { ReactNode } from 'react';
import { cikisYap as apiCikisYap, girisYap as apiGirisYap } from './api';
import { gorselOnbellegiTemizle } from './components/TokyleGorsel';
import type { Kullanici } from './types';

const KULLANICI_ANAHTARI = 'musfar.kullanici';
const TOKEN_ANAHTARI = 'musfar.token';

interface KimlikBaglami {
  kullanici: Kullanici | null;
  token: string | null;
  girisYap: (email: string, sifre: string) => Promise<void>;
  oturumAc: (token: string, kullanici: Kullanici) => void;
  cikisYap: () => Promise<void>;
  oturumuTemizle: () => void;
}

const KimlikContext = createContext<KimlikBaglami | null>(null);

function kayitliKullanici(): Kullanici | null {
  const ham = localStorage.getItem(KULLANICI_ANAHTARI);
  if (!ham) return null;
  try { return JSON.parse(ham) as Kullanici; } catch { localStorage.removeItem(KULLANICI_ANAHTARI); return null; }
}

function kayitliToken(): string | null {
  return localStorage.getItem(TOKEN_ANAHTARI);
}

export function KimlikSaglayici({ children }: { children: ReactNode }) {
  const [kullanici, setKullanici] = useState<Kullanici | null>(kayitliKullanici);
  const [token, setToken] = useState<string | null>(kayitliToken);

  const girisYap = useCallback(async (email: string, sifre: string) => {
    const yanit = await apiGirisYap(email, sifre);
    localStorage.setItem(KULLANICI_ANAHTARI, JSON.stringify(yanit.kullanici));
    localStorage.setItem(TOKEN_ANAHTARI, yanit.token);
    setKullanici(yanit.kullanici);
    setToken(yanit.token);
  }, []);

  const oturumAc = useCallback((token: string, kullanici: Kullanici) => {
    localStorage.setItem(KULLANICI_ANAHTARI, JSON.stringify(kullanici));
    localStorage.setItem(TOKEN_ANAHTARI, token);
    setKullanici(kullanici);
    setToken(token);
  }, []);

  const oturumuTemizle = useCallback(() => {
    localStorage.removeItem(KULLANICI_ANAHTARI);
    localStorage.removeItem(TOKEN_ANAHTARI);
    gorselOnbellegiTemizle();
    setKullanici(null);
    setToken(null);
  }, []);

  useEffect(() => {
    const oturumSuresiDoldu = () => oturumuTemizle();
    window.addEventListener('musfar:oturum-suresi-doldu', oturumSuresiDoldu);
    return () => window.removeEventListener('musfar:oturum-suresi-doldu', oturumSuresiDoldu);
  }, [oturumuTemizle]);

  const cikisYap = useCallback(async () => {
    const t = localStorage.getItem(TOKEN_ANAHTARI);
    try { await apiCikisYap(t); } catch { /* ignore */ }
    oturumuTemizle();
  }, [oturumuTemizle]);

  const deger = useMemo(
    () => ({ kullanici, token, girisYap, oturumAc, cikisYap, oturumuTemizle }),
    [kullanici, token, girisYap, oturumAc, cikisYap, oturumuTemizle],
  );

  return <KimlikContext.Provider value={deger}>{children}</KimlikContext.Provider>;
}

export function useKimlik(): KimlikBaglami {
  const baglam = useContext(KimlikContext);
  if (!baglam) throw new Error('useKimlik must be used inside KimlikSaglayici.');
  return baglam;
}

export function tokenGetir(): string | null {
  return localStorage.getItem(TOKEN_ANAHTARI);
}
