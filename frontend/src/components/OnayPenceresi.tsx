import type { ReactNode } from 'react';
import { useTranslation } from 'react-i18next';

interface OnayPenceresiProps {
  baslik: string;
  talepBasligi: string;
  tutar: string;
  miktar?: number | null;
  aciklama?: ReactNode;
  onayEtiket: string;
  tehlike?: boolean;
  isleniyor?: boolean;
  onVazgec: () => void;
  onOnayla: () => void;
}

export function OnayPenceresi({
  baslik,
  talepBasligi,
  tutar,
  miktar,
  aciklama,
  onayEtiket,
  tehlike = false,
  isleniyor = false,
  onVazgec,
  onOnayla,
}: OnayPenceresiProps) {
  const { t } = useTranslation();

  return (
    <div
      className="silme-dialog-arka"
      role="presentation"
      onClick={() => {
        if (!isleniyor) {
          onVazgec();
        }
      }}
    >
      <div
        className="silme-dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="onay-penceresi-basligi"
        onClick={(e) => e.stopPropagation()}
      >
        <h2 id="onay-penceresi-basligi">{baslik}</h2>
        <div className="uyari uyari-bilgi karar-baglam">
          <strong>{talepBasligi}</strong>
          <span>
            {t('satinAlmaPazarArastirma.tabloTutar')}: {tutar}
            {miktar != null && (
              <>{' • '}{t('satinAlmaPazarArastirma.adetKisa', { miktar })}</>
            )}
          </span>
          {aciklama}
        </div>
        <p className="cop-tehlike-uyari">{t('onayPenceresi.geriAlinamaz')}</p>
        <div className="silme-dialog-aksiyonlari">
          <button
            type="button"
            className="dugme ikincil"
            disabled={isleniyor}
            onClick={onVazgec}
          >
            {t('detay.vazgec')}
          </button>
          <button
            type="button"
            className={`dugme ${tehlike ? 'tehlike' : ''}`}
            disabled={isleniyor}
            onClick={onOnayla}
          >
            {isleniyor ? t('detay.isleniyor') : onayEtiket}
          </button>
        </div>
      </div>
    </div>
  );
}
