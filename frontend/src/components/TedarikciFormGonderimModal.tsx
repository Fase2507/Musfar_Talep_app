import { useCallback, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link } from 'react-router-dom';
import { satinalmaFormuGonder, tedarikciFormlariGetir, tedarikciFormuDosyaIndir, tedarikciFormuYukle } from '../api';
import { hataMetni } from '../hata';
import { tarihBicimle } from '../types';
import type { Talep, TalepTedarikciFormu, TedarikciFormYazisma } from '../types';

interface Props {
  talep: Talep;
  acik: boolean;
  onKapat: () => void;
  onUploaded: (talepId: number) => void;
}

export function TedarikciFormGonderimModal({ talep, acik, onKapat, onUploaded }: Props) {
  const { t, i18n } = useTranslation();
  const dil = i18n.resolvedLanguage ?? i18n.language;

  const [yazismalar, setYazismalar] = useState<TedarikciFormYazisma[]>([]);
  const [yukleniyor, setYukleniyor] = useState(false);
  const [gonderilen, setGonderilen] = useState<number | null>(null);
  const [yukleniyorTedId, setYukleniyorTedId] = useState<number | null>(null);
  const [yuklemePaneli, setYuklemePaneli] = useState<number | null>(null);
  const [yuklemeNotu, setYuklemeNotu] = useState('');
  const [secilenDosya, setSecilenDosya] = useState<File | null>(null);
  const [hata, setHata] = useState<unknown>(null);

  const yukle = useCallback(async () => {
    setYukleniyor(true);
    setHata(null);
    try {
      setYazismalar(await tedarikciFormlariGetir(talep.id));
    } catch (e) {
      setHata(e);
    } finally {
      setYukleniyor(false);
    }
  }, [talep.id]);

  useEffect(() => {
    if (acik) {
      yukle();
    }
  }, [acik, yukle]);

  const gonder = async (tedarikciId: number) => {
    setGonderilen(tedarikciId);
    setHata(null);
    try {
      await satinalmaFormuGonder(talep.id, [tedarikciId]);
      await yukle();
      yuklemePaneliniAc(tedarikciId);
    } catch (e) {
      setHata(e);
    } finally {
      setGonderilen(null);
    }
  };

  const yuklemePaneliniAc = (tedarikciId: number) => {
    setYuklemePaneli(tedarikciId);
    setSecilenDosya(null);
    setYuklemeNotu('');
    setHata(null);
  };

  const gelenFormuYukle = async (tedarikciId: number) => {
    if (!secilenDosya) {
      setHata('talep.formDosyaBos');
      return;
    }
    if (secilenDosya.size > 5 * 1024 * 1024) {
      setHata('dosya.boyut');
      return;
    }
    setYukleniyorTedId(tedarikciId);
    setHata(null);
    try {
      await tedarikciFormuYukle(talep.id, tedarikciId, secilenDosya, yuklemeNotu);
      setYuklemePaneli(null);
      setSecilenDosya(null);
      setYuklemeNotu('');
      await yukle();
      onUploaded(talep.id);
    } catch (e) {
      setHata(e);
    } finally {
      setYukleniyorTedId(null);
    }
  };

  if (!acik) {
    return null;
  }

  return (
    <div className="silme-dialog-arka" onClick={onKapat}>
      <div className="silme-dialog form-gonderim-dialog" onClick={(e) => e.stopPropagation()}>
        <h2>{t('formGonderim.baslik')}</h2>
        <p className="soluk">{talep.baslik}</p>
        <p className="soluk">{t('formGonderim.akisAciklama')}</p>

        {hata !== null && <div className="uyari uyari-hata">{hataMetni(hata, t)}</div>}

        {yukleniyor && <p className="soluk">{t('formGonderim.yukleniyor')}</p>}

        {!yukleniyor && yazismalar.length > 0 && yazismalar[0].simulasyon && (
          <div className="uyari uyari-bilgi">{t('formGonderim.simulasyonNotu')}</div>
        )}

        {yazismalar.map((y) => (
          <div key={y.tedarikciId} className="form-gonderim-satir">
            <div className="form-gonderim-baslik">
              <strong>{y.tedarikciAdi}</strong>
              <span className="soluk">{y.ePosta ?? t('formGonderim.ePostaYok')}</span>
            </div>

            <section className="form-bolum">
              <h3 className="form-bolum-baslik">{t('formGonderim.gonderilenForm')}</h3>
              {y.formGonderildiMi && !y.formHataMesaji && (
                <span className="uyari uyari-basari gonderim-durum">
                  {t('formGonderim.gonderildi', {
                    tarih: tarihBicimle(y.formGonderimTarihi, dil) ?? '-',
                  })}
                </span>
              )}
              {!y.formGonderildiMi && y.formHataMesaji && (
                <span className="uyari uyari-hata gonderim-durum">{y.formHataMesaji}</span>
              )}
              {!y.formGonderildiMi && !y.formHataMesaji && (
                <span className="soluk gonderim-durum">{t('formGonderim.gonderilmedi')}</span>
              )}

              <div className="form-alt">
                {y.ePosta ? (
                  <button
                    type="button"
                    className="dugme kucuk"
                    onClick={() => gonder(y.tedarikciId)}
                    disabled={gonderilen != null || yukleniyorTedId != null}
                  >
                    {gonderilen === y.tedarikciId
                      ? t('formGonderim.gonderiliyor')
                      : y.formHataMesaji || y.formGonderildiMi
                        ? t('formGonderim.yenidenDene')
                        : t('formGonderim.gonder')}
                  </button>
                ) : (
                  <>
                    <span className="soluk">{t('formGonderim.ePostaEksik')}</span>
                    <Link
                      to={`/tedarikciler?duzenle=${y.tedarikciId}`}
                      className="dugme kucuk ikincil"
                      onClick={onKapat}
                    >
                      {t('formGonderim.tedarikciyiDuzenle')}
                    </Link>
                  </>
                )}
              </div>
            </section>

            <section className="form-bolum">
              <h3 className="form-bolum-baslik">{t('formGonderim.gelenForm')}</h3>
              <div className="form-alt">
                <button
                  type="button"
                  className="dugme kucuk ikincil"
                  onClick={() => yuklemePaneliniAc(y.tedarikciId)}
                  disabled={gonderilen != null || yukleniyorTedId != null}
                >
                  {t('formGonderim.gelenFormuYukle')}
                </button>
              </div>

              {yuklemePaneli === y.tedarikciId && (
                <div className="gelen-form-paneli">
                  <div className="alan">
                    <span>{t('formGonderim.dosyaSec')}</span>
                    <input
                      type="file"
                      accept=".pdf,.jpg,.jpeg,.png,.webp,application/pdf,image/jpeg,image/png,image/webp"
                      onChange={(e) => setSecilenDosya(e.target.files?.[0] ?? null)}
                    />
                    <small className="soluk">{t('formGonderim.dosyaIpucu')}</small>
                  </div>
                  <div className="alan">
                    <span>{t('formGonderim.iletimNotu')}</span>
                    <textarea
                      value={yuklemeNotu}
                      onChange={(e) => setYuklemeNotu(e.target.value)}
                      placeholder={t('formGonderim.iletimNotuPlaceholder')}
                    />
                  </div>
                  <div className="form-alt">
                    <button
                      type="button"
                      className="dugme kucuk ikincil"
                      onClick={() => setYuklemePaneli(null)}
                    >
                      {t('formGonderim.vazgec')}
                    </button>
                    <button
                      type="button"
                      className="dugme kucuk"
                      onClick={() => gelenFormuYukle(y.tedarikciId)}
                      disabled={yukleniyorTedId != null || !secilenDosya}
                    >
                      {yukleniyorTedId === y.tedarikciId
                        ? t('formGonderim.yukleniyor')
                        : t('formGonderim.yukle')}
                    </button>
                  </div>
                </div>
              )}

              {y.formlar.length > 0 && (
                <div className="form-gonderim-formlar">
                  {y.formlar.map((form) => (
                    <GelenFormSatiri key={form.id} form={form} talepId={talep.id} onHata={setHata} />
                  ))}
                </div>
              )}
            </section>
          </div>
        ))}

        <div className="form-alt" style={{ marginTop: 12 }}>
          <button type="button" className="dugme ikincil" onClick={onKapat}>
            {t('formGonderim.kapat')}
          </button>
        </div>
      </div>
    </div>
  );
}

function GelenFormSatiri({
  form,
  talepId,
  onHata,
}: {
  form: TalepTedarikciFormu;
  talepId: number;
  onHata: (hata: unknown) => void;
}) {
  const { t, i18n } = useTranslation();
  const dil = i18n.resolvedLanguage ?? i18n.language;
  const [indiriliyor, setIndiriliyor] = useState(false);

  const indir = async (olay: React.MouseEvent) => {
    olay.stopPropagation();
    if (indiriliyor) {
      return;
    }
    setIndiriliyor(true);
    onHata(null);
    try {
      await tedarikciFormuDosyaIndir(talepId, form.id, form.dosyaAdi ?? `tedarikci-formu-${form.id}.pdf`);
    } catch (e) {
      onHata(e);
    } finally {
      setIndiriliyor(false);
    }
  };

  return (
    <div className="gelen-form-satir">
      {form.dosyaAdi ? (
        <button type="button" className="baglanti" onClick={indir} disabled={indiriliyor}>
          {form.dosyaAdi} — {t('formGonderim.dosyaIndir')}
        </button>
      ) : (
        <span>{t('formGonderim.dosya')}</span>
      )}
      <span className="soluk">
        {tarihBicimle(form.yuklenmeTarihi, dil) ?? '-'}
        {' • '}
        {t(`amirFormDurumu.${form.amirDurumu}`, { defaultValue: form.amirDurumu })}
      </span>
    </div>
  );
}
