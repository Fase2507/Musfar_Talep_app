import { useCallback, useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link } from 'react-router-dom';
import { ApiHatasi, satinalmaFormuGonder, tedarikciFormlariGetir, tedarikciFormuDosyaIndir, tedarikciFormuYukle } from '../api';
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
  const [disTanim, setDisTanim] = useState(talep.baslik ?? '');
  const [ozelDosyalar, setOzelDosyalar] = useState<Record<number, File | null>>({});
  const [dosyaGirisSurumleri, setDosyaGirisSurumleri] = useState<Record<number, number>>({});
  const denemeKimlikleri = useRef<Record<number, string>>({});

  const yeniDenemeKimligi = () => {
    if (typeof crypto !== 'undefined' && 'randomUUID' in crypto) {
      return crypto.randomUUID();
    }
    return `${Date.now()}-${Math.random().toString(36).slice(2)}-${Math.random().toString(36).slice(2)}`;
  };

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
      setDisTanim(talep.baslik ?? '');
      setOzelDosyalar({});
      setDosyaGirisSurumleri({});
      denemeKimlikleri.current = {};
      yukle();
    }
  }, [acik, talep.baslik, yukle]);

  const ozelDosyaSec = (tedarikciId: number, dosya: File | null) => {
    setHata(null);
    if (!dosya) {
      setOzelDosyalar((onceki) => ({ ...onceki, [tedarikciId]: null }));
      return;
    }
    if (!dosya.name.toLowerCase().endsWith('.xlsx')) {
      setHata('talep.formDosyaTuru');
      setOzelDosyalar((onceki) => ({ ...onceki, [tedarikciId]: null }));
      setDosyaGirisSurumleri((onceki) => ({ ...onceki, [tedarikciId]: (onceki[tedarikciId] ?? 0) + 1 }));
      return;
    }
    if (dosya.size > 5 * 1024 * 1024) {
      setHata('dosya.boyut');
      setOzelDosyalar((onceki) => ({ ...onceki, [tedarikciId]: null }));
      setDosyaGirisSurumleri((onceki) => ({ ...onceki, [tedarikciId]: (onceki[tedarikciId] ?? 0) + 1 }));
      return;
    }
    setOzelDosyalar((onceki) => ({ ...onceki, [tedarikciId]: dosya }));
  };

  const ozelDosyaTemizle = (tedarikciId: number) => {
    setHata(null);
    setOzelDosyalar((onceki) => ({ ...onceki, [tedarikciId]: null }));
    setDosyaGirisSurumleri((onceki) => ({ ...onceki, [tedarikciId]: (onceki[tedarikciId] ?? 0) + 1 }));
  };

  const gonder = async (tedarikciId: number) => {
    const temizDisTanim = disTanim.trim();
    if (!temizDisTanim) {
      setHata('talep.disTanimZorunlu');
      return;
    }
    if (disTanim.includes('\n') || disTanim.includes('\r') || temizDisTanim.length > 80) {
      setHata('talep.disTanimGecersiz');
      return;
    }
    const ozelDosya = ozelDosyalar[tedarikciId] ?? null;
    if (ozelDosya && !ozelDosya.name.toLowerCase().endsWith('.xlsx')) {
      setHata('talep.formDosyaTuru');
      return;
    }
    if (ozelDosya && ozelDosya.size > 5 * 1024 * 1024) {
      setHata('dosya.boyut');
      return;
    }
    const denemeKimligi = denemeKimlikleri.current[tedarikciId] ?? yeniDenemeKimligi();
    denemeKimlikleri.current[tedarikciId] = denemeKimligi;
    setGonderilen(tedarikciId);
    setHata(null);
    try {
      await satinalmaFormuGonder(talep.id, tedarikciId, temizDisTanim, denemeKimligi, ozelDosya);
      denemeKimlikleri.current[tedarikciId] = yeniDenemeKimligi();
      await yukle();
      yuklemePaneliniAc(tedarikciId);
    } catch (e) {
      setHata(e);
      const yanitsiz = e instanceof ApiHatasi && e.durumKodu === undefined;
      if (!yanitsiz) {
        denemeKimlikleri.current[tedarikciId] = yeniDenemeKimligi();
      }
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

              <div className="alan">
                <span>{t('formGonderim.ozelForm')}</span>
                <div className="form-alt">
                  <input
                    key={dosyaGirisSurumleri[y.tedarikciId] ?? 0}
                    type="file"
                    accept=".xlsx"
                    onChange={(e) => ozelDosyaSec(y.tedarikciId, e.target.files?.[0] ?? null)}
                    disabled={gonderilen === y.tedarikciId || yukleniyorTedId != null}
                  />
                  <span className="soluk">{(ozelDosyalar[y.tedarikciId] ?? null)?.name ?? t('formGonderim.dosyaYok')}</span>
                  <button
                    type="button"
                    className="dugme kucuk ikincil"
                    onClick={() => ozelDosyaTemizle(y.tedarikciId)}
                    disabled={!ozelDosyalar[y.tedarikciId] || gonderilen === y.tedarikciId}
                  >
                    {t('formGonderim.temizle')}
                  </button>
                </div>
                <small className="soluk">
                  {t('formGonderim.dosyaIpucu')}{' — '}
                  {(ozelDosyalar[y.tedarikciId] ?? null)
                    ? t('formGonderim.ozelFormEtiketi')
                    : t('formGonderim.sistemVarsayilani')}
                </small>
              </div>

              <div className="form-onizleme">
                <strong>{t('formGonderim.onizleme')}</strong>
                <div>
                  {t('formGonderim.alici')}: {y.ePosta ?? '-'}
                </div>
                <div className="alan">
                  <label htmlFor={`dis-tanim-${y.tedarikciId}`}>{t('formGonderim.disTanimEtiket')}</label>
                  <input
                    id={`dis-tanim-${y.tedarikciId}`}
                    type="text"
                    value={disTanim}
                    onChange={(e) => setDisTanim(e.target.value)}
                    disabled={gonderilen === y.tedarikciId}
                  />
                </div>
                <div>{t('formGonderim.konu')}: {`Musfar Satın Alma Teklif Formu – ${disTanim.trim()}`}</div>
                <div>{t('formGonderim.govde')}:</div>
                <div className="onizleme-govde">
                  {`Sayın İlgili,\n\n${disTanim.trim()} için ekteki fiyat talep formunu doldurup geri göndermenizi rica ederiz.\n\nMiktar: ${talep.miktar ?? '-'}\n\nSaygılarımızla,\nMusfar Satın Alma`}
                </div>
                <div>{t('formGonderim.ekAdi')}: Musfar-Fiyat-Teklif-Formu.xlsx</div>
                <div>
                  {t('formGonderim.dosyaKaynagi')}: {(ozelDosyalar[y.tedarikciId] ?? null)
                    ? t('formGonderim.ozelFormEtiketi')
                    : t('formGonderim.sistemVarsayilani')}
                </div>
              </div>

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
                      accept=".xlsx"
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
      await tedarikciFormuDosyaIndir(talepId, form.id, form.dosyaAdi ?? `tedarikci-formu-${form.id}.xlsx`);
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
