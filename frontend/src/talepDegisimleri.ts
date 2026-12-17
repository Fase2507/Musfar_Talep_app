import { useEffect, useState } from 'react';

export type TalepDegisimTuru =
  | 'silme'
  | 'geriYukleme'
  | 'onay'
  | 'ikinciOnay'
  | 'red'
  | 'formKarari'
  | 'teklif';

export interface TalepDegisimi {
  tur: TalepDegisimTuru;
  ids: number[];
  zaman: number;
}

const DEPOLAMA_ANAHTARI = 'musfar.talep.degisimi';
const KANAL_ADI = 'musfar-talep-degisimi';

let paylasilanKanal: BroadcastChannel | null | undefined;
const yerelDinleyiciler = new Set<(degisim: TalepDegisimi) => void>();

function degisimKanal(): BroadcastChannel | null {
  if (paylasilanKanal === undefined) {
    paylasilanKanal = typeof BroadcastChannel === 'undefined' ? null : new BroadcastChannel(KANAL_ADI);
  }
  return paylasilanKanal;
}

export function talepDegisimiBildir(tur: TalepDegisimTuru, ids: number[] = []): void {
  const degisim: TalepDegisimi = { tur, ids, zaman: Date.now() };
  degisimKanal()?.postMessage(degisim);
  for (const dinleyici of [...yerelDinleyiciler]) {
    dinleyici(degisim);
  }
  try {
    localStorage.setItem(DEPOLAMA_ANAHTARI, JSON.stringify(degisim));
  } catch {
    return;
  }
}

export function talepDegisimiDinle(dinleyici: () => void): () => void {
  let sonZaman = 0;
  const al = (degisim: TalepDegisimi | null) => {
    if (!degisim || typeof degisim.zaman !== 'number' || degisim.zaman <= sonZaman) {
      return;
    }
    sonZaman = degisim.zaman;
    dinleyici();
  };
  const yerelDinleyici = (degisim: TalepDegisimi) => al(degisim);
  const kanalDinleyicisi = (olay: MessageEvent) => al((olay.data ?? null) as TalepDegisimi | null);
  const depolamaDinleyicisi = (olay: StorageEvent) => {
    if (olay.key !== DEPOLAMA_ANAHTARI || !olay.newValue) {
      return;
    }
    try {
      al(JSON.parse(olay.newValue) as TalepDegisimi);
    } catch {
      return;
    }
  };
  yerelDinleyiciler.add(yerelDinleyici);
  const kanal = degisimKanal();
  kanal?.addEventListener('message', kanalDinleyicisi);
  window.addEventListener('storage', depolamaDinleyicisi);
  return () => {
    yerelDinleyiciler.delete(yerelDinleyici);
    kanal?.removeEventListener('message', kanalDinleyicisi);
    window.removeEventListener('storage', depolamaDinleyicisi);
  };
}

export function useTalepDegisimSayaci(): number {
  const [sayac, setSayac] = useState(0);
  useEffect(() => talepDegisimiDinle(() => setSayac((onceki) => onceki + 1)), []);
  return sayac;
}
