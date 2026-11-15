import { useTranslation } from 'react-i18next';

export function DurumEtiketi({ durum }: { durum: string }) {
  const { t } = useTranslation();

  return (
    <span className={`durum-etiketi durum-${durum.toLowerCase()}`}>
      {t(`durum.${durum}`, { defaultValue: durum })}
    </span>
  );
}
