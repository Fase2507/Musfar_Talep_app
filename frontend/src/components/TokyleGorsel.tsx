import { useEffect, useState } from 'react';

interface Ozellikler {
  url: string;
  alt: string;
  className?: string;
}

const MAX_ONBELLEK_BOYUTU = 150;
const gorselOnbellegi = new Map<string, string>();
const devamEdenIstekler = new Map<string, Promise<string | null>>();

function onbellektenAl(url: string): string | null {
  const mevcut = gorselOnbellegi.get(url);
  if (!mevcut) {
    return null;
  }
  gorselOnbellegi.delete(url);
  gorselOnbellegi.set(url, mevcut);
  return mevcut;
}

function onbellegeEkle(url: string, objectUrl: string): void {
  const onceki = gorselOnbellegi.get(url);
  if (onceki && onceki !== objectUrl) {
    URL.revokeObjectURL(onceki);
    gorselOnbellegi.delete(url);
  }
  gorselOnbellegi.set(url, objectUrl);
  while (gorselOnbellegi.size > MAX_ONBELLEK_BOYUTU) {
    const enEski = gorselOnbellegi.entries().next().value;
    if (!enEski) {
      break;
    }
    const [enEskiAnahtar, enEskiDeger] = enEski;
    URL.revokeObjectURL(enEskiDeger);
    gorselOnbellegi.delete(enEskiAnahtar);
  }
}

export function gorselOnbellegiTemizle(): void {
  devamEdenIstekler.clear();
  for (const objectUrl of gorselOnbellegi.values()) {
    URL.revokeObjectURL(objectUrl);
  }
  gorselOnbellegi.clear();
}

function gorseliGetir(url: string): Promise<string | null> {
  const onbellekte = onbellektenAl(url);
  if (onbellekte) {
    return Promise.resolve(onbellekte);
  }
  const devamEden = devamEdenIstekler.get(url);
  if (devamEden) {
    return devamEden;
  }
  const token = localStorage.getItem('musfar.token');
  const istek = fetch(url, { headers: token ? { Authorization: `Bearer ${token}` } : {} })
    .then(async (yanit) => {
      if (!yanit.ok) {
        throw new Error(`gorsel-${yanit.status}`);
      }
      const blob = await yanit.blob();
      const objectUrl = URL.createObjectURL(blob);
      onbellegeEkle(url, objectUrl);
      return objectUrl;
    })
    .catch(() => null)
    .finally(() => {
      devamEdenIstekler.delete(url);
    });
  devamEdenIstekler.set(url, istek);
  return istek;
}

export function TokyleGorsel({ url, alt, className }: Ozellikler) {
  const [kaynak, setKaynak] = useState<string | null>(() => onbellektenAl(url));

  useEffect(() => {
    const onbellekte = onbellektenAl(url);
    if (onbellekte) {
      setKaynak(onbellekte);
      return;
    }
    let iptal = false;
    setKaynak(null);
    gorseliGetir(url).then((sonuc) => {
      if (!iptal) {
        setKaynak(sonuc);
      }
    });
    return () => {
      iptal = true;
    };
  }, [url]);

  if (!kaynak) {
    return null;
  }
  return <img src={kaynak} alt={alt} className={className} loading="lazy" decoding="async" />;
}
