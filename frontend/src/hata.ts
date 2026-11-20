import type { TFunction } from 'i18next';
import { ApiHatasi } from './api';

export function hataMetni(hata: unknown, t: TFunction): string {
  if (hata instanceof ApiHatasi) {
    const mesaj = hata.mesaj?.trim();
    if (mesaj && mesaj !== hata.kod) {
      return mesaj;
    }
    const ceviri = t(hata.kod, { defaultValue: '' });
    if (ceviri) {
      return ceviri;
    }
    return t('hata.bilinmeyen');
  }
  if (typeof hata === 'string') {
    return t(hata);
  }
  if (hata instanceof Error && hata.message) {
    return hata.message;
  }
  return t('hata.bilinmeyen');
}
