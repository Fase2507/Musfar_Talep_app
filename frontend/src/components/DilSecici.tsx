import { useTranslation } from 'react-i18next';
import { DESTEKLENEN_DILLER } from '../i18n';
import type { Dil } from '../i18n';

export function DilSecici({ koyu = false }: { koyu?: boolean }) {
  const { i18n, t } = useTranslation();
  const aktif = (i18n.resolvedLanguage ?? i18n.language ?? 'tr').toLowerCase().startsWith('en')
    ? 'en'
    : 'tr';

  return (
    <div
      className={`dil-secici${koyu ? ' koyu' : ''}`}
      role="group"
      aria-label={t('uygulama.dilSec')}
    >
      {DESTEKLENEN_DILLER.map((dil: Dil) => (
        <button
          key={dil}
          type="button"
          className={aktif === dil ? 'aktif' : undefined}
          aria-pressed={aktif === dil}
          onClick={() => {
            void i18n.changeLanguage(dil);
          }}
        >
          {dil.toUpperCase()}
        </button>
      ))}
    </div>
  );
}
