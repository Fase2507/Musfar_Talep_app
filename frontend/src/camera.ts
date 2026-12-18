export const IZINLI_FOTO_TURLERI = ['image/jpeg', 'image/png', 'image/webp'];
export const MAKS_FOTO_BOYUTU = 5 * 1024 * 1024;

const MAKS_KENAR = 1920;
const SIKISTIRMA_KALITESI = 0.8;

export type FotoHazirlamaSonucu =
  | { durum: 'basarili'; dosya: File }
  | { durum: 'hata'; mesaj: 'foto.turHata' | 'foto.boyutHata' };

export function mobilMi(): boolean {
  if (typeof navigator === 'undefined' || typeof window === 'undefined') {
    return false;
  }
  const tarayici = navigator.userAgent ?? '';
  const mobilTarayici = /Android|iPhone|iPad|iPod|Windows Phone/i.test(tarayici);
  const dokunmatik = navigator.maxTouchPoints > 0;
  const kabaIsaretci =
    typeof window.matchMedia === 'function' &&
    window.matchMedia('(pointer: coarse)').matches;
  return mobilTarayici || (dokunmatik && kabaIsaretci);
}

export async function fotoyuHazirla(dosya: File): Promise<FotoHazirlamaSonucu> {
  const tur = dosya.type.toLowerCase();
  if (!IZINLI_FOTO_TURLERI.includes(tur)) {
    return { durum: 'hata', mesaj: 'foto.turHata' };
  }
  if (dosya.size <= MAKS_FOTO_BOYUTU) {
    return { durum: 'basarili', dosya };
  }

  const kucultulmus = await kucult(dosya);
  if (!kucultulmus) {
    return { durum: 'hata', mesaj: 'foto.boyutHata' };
  }
  if (kucultulmus.size > MAKS_FOTO_BOYUTU) {
    return { durum: 'hata', mesaj: 'foto.boyutHata' };
  }
  return { durum: 'basarili', dosya: kucultulmus };
}

async function kucult(dosya: File): Promise<File | null> {
  let gorsel: ImageBitmap | HTMLImageElement | null = null;
  try {
    gorsel = await gorselCoz(dosya);
    const genislik = 'naturalWidth' in gorsel ? gorsel.naturalWidth : gorsel.width;
    const yukseklik = 'naturalHeight' in gorsel ? gorsel.naturalHeight : gorsel.height;
    const uzunKenar = Math.max(genislik, yukseklik);
    const oran = uzunKenar > MAKS_KENAR ? MAKS_KENAR / uzunKenar : 1;
    const hedefGenislik = Math.max(1, Math.round(genislik * oran));
    const hedefYukseklik = Math.max(1, Math.round(yukseklik * oran));

    const tuval = document.createElement('canvas');
    tuval.width = hedefGenislik;
    tuval.height = hedefYukseklik;
    const baglam = tuval.getContext('2d');
    if (!baglam) {
      return null;
    }
    baglam.drawImage(gorsel, 0, 0, hedefGenislik, hedefYukseklik);

    const blob = await new Promise<Blob | null>((coz) =>
      tuval.toBlob(coz, 'image/jpeg', SIKISTIRMA_KALITESI),
    );
    if (!blob) {
      return null;
    }
    const ad = dosya.name.replace(/\.[^.]+$/, '') || 'fotograf';
    return new File([blob], `${ad}.jpg`, {
      type: 'image/jpeg',
      lastModified: Date.now(),
    });
  } catch {
    return null;
  } finally {
    if (gorsel && 'close' in gorsel) {
      gorsel.close();
    }
  }
}

async function gorselCoz(dosya: File): Promise<ImageBitmap | HTMLImageElement> {
  if (typeof createImageBitmap === 'function') {
    return createImageBitmap(dosya, { imageOrientation: 'from-image' });
  }
  const url = URL.createObjectURL(dosya);
  try {
    return await new Promise<HTMLImageElement>((coz, ret) => {
      const gorsel = new Image();
      gorsel.onload = () => coz(gorsel);
      gorsel.onerror = () => ret(new Error('Gorsel cozulemedi'));
      gorsel.src = url;
    });
  } finally {
    URL.revokeObjectURL(url);
  }
}
