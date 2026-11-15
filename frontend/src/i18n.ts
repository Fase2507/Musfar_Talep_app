import i18n from 'i18next';
import LanguageDetector from 'i18next-browser-languagedetector';
import { initReactI18next } from 'react-i18next';
import en from './locales/en.json';
import tr from './locales/tr.json';

export const DESTEKLENEN_DILLER = ['tr', 'en'] as const;
export type Dil = (typeof DESTEKLENEN_DILLER)[number];

export const DIL_DEPOLAMA_ANAHTARI = 'musfar.dil';
export const VARSAYILAN_DIL: Dil = 'tr';

function temelDil(dil: string | undefined): Dil {
  return dil?.toLowerCase().startsWith('en') ? 'en' : 'tr';
}

void i18n
  .use(LanguageDetector)
  .use(initReactI18next)
  .init({
    resources: {
      tr: { translation: tr },
      en: { translation: en },
    },
    fallbackLng: VARSAYILAN_DIL,
    supportedLngs: [...DESTEKLENEN_DILLER],
    nonExplicitSupportedLngs: true,
    initAsync: false,
    interpolation: { escapeValue: false },
    react: { useSuspense: false },
    detection: {
      order: ['localStorage'],
      lookupLocalStorage: DIL_DEPOLAMA_ANAHTARI,
      caches: ['localStorage'],
    },
  });

function dilUygula(dil: string | undefined) {
  const secili = temelDil(dil);
  localStorage.setItem(DIL_DEPOLAMA_ANAHTARI, secili);
  document.documentElement.lang = secili;
  document.title = i18n.t('uygulama.baslik');
}

i18n.on('languageChanged', dilUygula);
dilUygula(i18n.resolvedLanguage ?? i18n.language);

export default i18n;
