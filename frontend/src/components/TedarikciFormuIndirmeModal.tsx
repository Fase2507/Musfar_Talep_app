import { useCallback } from 'react';
import type { KeyboardEvent } from 'react';
import { useTranslation } from 'react-i18next';
import type { TedarikciSecim } from '../types';

interface TedarikciFormuIndirmeModalProps {
  acik: boolean;
  talepBaslik: string;
  tedarikciler: TedarikciSecim[];
  seciliId: number | null;
  indiriliyor: boolean;
  onSecim: (id: number) => void;
  onKapat: () => void;
  onIndir: () => void;
}

export function TedarikciFormuIndirmeModal({
  acik,
  talepBaslik,
  tedarikciler,
  seciliId,
  indiriliyor,
  onSecim,
  onKapat,
  onIndir,
}: TedarikciFormuIndirmeModalProps) {
  const { t } = useTranslation();

  const tusBasi = useCallback(
    (olay: KeyboardEvent<HTMLDivElement>) => {
      if (olay.key === 'Escape') {
        olay.preventDefault();
        onKapat();
      }
    },
    [onKapat],
  );

  if (!acik) {
    return null;
  }

  return (
    <div className="silme-dialog-arka" role="presentation" onClick={onKapat} onKeyDown={tusBasi}>
      <div
        className="silme-dialog kullanici-diyalog tedarikci-secim-dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="pdf-tedarikci-secim-baslik"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="tedarikci-secim-govde">
          <h2 id="pdf-tedarikci-secim-baslik">{t('satinAlmaPazarArastirma.pdfSecimBaslik')}</h2>
          <p className="soluk">{talepBaslik}</p>
          <p className="soluk">{t('satinAlmaPazarArastirma.pdfSecimAciklama')}</p>
          <div className="tablo-sarmal tedarikci-secim-liste">
            <table className="kullanici-tablo">
              <thead>
                <tr>
                  <th style={{ width: 36 }}>{t('tedarikciSecim.secim')}</th>
                  <th>{t('tedarikciYonetimi.tabloAd')}</th>
                  <th>{t('tedarikciYonetimi.tabloSektor')}</th>
                  <th>{t('tedarikciYonetimi.tabloIletisim')}</th>
                </tr>
              </thead>
              <tbody>
                {tedarikciler.map((tedarikci) => (
                  <tr key={tedarikci.id}>
                    <td>
                      <input
                        type="radio"
                        name="pdf-tedarikci-secim"
                        checked={seciliId === tedarikci.id}
                        onChange={() => onSecim(tedarikci.id)}
                        aria-label={tedarikci.ad}
                      />
                    </td>
                    <td>{tedarikci.ad}</td>
                    <td>{tedarikci.sektor}</td>
                    <td>{tedarikci.iletisimBilgisi}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
        <div className="silme-dialog-aksiyonlari tedarikci-secim-aksiyonlar">
          <button type="button" className="dugme ikincil" disabled={indiriliyor} onClick={onKapat}>
            {t('detay.vazgec')}
          </button>
          <button
            type="button"
            className="dugme"
            disabled={indiriliyor || seciliId === null}
            onClick={onIndir}
          >
            {indiriliyor
              ? t('satinAlmaPazarArastirma.pdfIndiriliyor')
              : t('satinAlmaPazarArastirma.pdfSecVeIndir')}
          </button>
        </div>
      </div>
    </div>
  );
}
