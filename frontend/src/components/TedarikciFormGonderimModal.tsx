import { useCallback, useEffect, useRef, useState } from 'react';
import type { ClipboardEvent } from 'react';
import { useTranslation } from 'react-i18next';
import { Link } from 'react-router-dom';
import { ApiHatasi, satinalmaFormuGonder, tedarikciFormlariGetir, tedarikciFormuDosyaIndir, tedarikciFormuYukle } from '../api';
import { hataMetni } from '../hata';
import { tarihBicimle } from '../types';
import type { Talep, TalepTedarikciFormu, TedarikciFormGonderimSonucu, TedarikciFormYazisma } from '../types';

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
  const [gonderilenler, setGonderilenler] = useState<Set<number>>(new Set());
  const [topluGonderim, setTopluGonderim] = useState<{ toplam: number; tamamlanan: number } | null>(null);
  const [yukleniyorTedId, setYukleniyorTedId] = useState<number | null>(null);
  const [yuklemePaneli, setYuklemePaneli] = useState<number | null>(null);
  const [yuklemeNotu, setYuklemeNotu] = useState('');
  const [secilenDosya, setSecilenDosya] = useState<File | null>(null);
  const [hata, setHata] = useState<unknown>(null);
  const [basari, setBasari] = useState<string | null>(null);
  const [disTanim, setDisTanim] = useState(talep.baslik ?? '');
  const [disTanimYapistirmaUyarisi, setDisTanimYapistirmaUyarisi] = useState(false);
  const [ozelDosyalar, setOzelDosyalar] = useState<Record<number, File | null>>({});
  const [dosyaGirisSurumleri, setDosyaGirisSurumleri] = useState<Record<number, number>>({});
  const denemeKimlikleri = useRef<Record<number, string>>({});

  const yeniDenemeKimligi = () => {
    if (typeof crypto !== 'undefined' && 'randomUUID' in crypto) {
      return crypto.randomUUID();
    }
    return `${Date.now()}-${Math.random().toString(36).slice(2)}-${Math.random().toString(36).slice(2)}`;
  };

  const gonderimdeMi = (tedarikciId: number) => gonderilenler.has(tedarikciId);

  const gonderimBaslat = (tedarikciId: number) => {
    setGonderilenler((onceki) => new Set(onceki).add(tedarikciId));
  };

  const gonderimBitir = (tedarikciId: number) => {
    setGonderilenler((onceki) => {
      const sonraki = new Set(onceki);
      sonraki.delete(tedarikciId);
      return sonraki;
    });
  };

  const satirGuncelle = (tedarikciId: number, sonuc: TedarikciFormGonderimSonucu) => {
    setYazismalar((onceki) =>
      onceki.map((y) =>
        y.tedarikciId === tedarikciId
          ? {
              ...y,
              formGonderildiMi: sonuc.gonderildiMi,
              formGonderimTarihi: sonuc.gonderimTarihi,
              formHataMesaji: sonuc.hataMesaji,
            }
          : y,
      ),
    );
  };

  const satirHata = (tedarikciId: number, mesaj: string) => {
    setYazismalar((onceki) =>
      onceki.map((y) =>
        y.tedarikciId === tedarikciId
          ? { ...y, formGonderildiMi: false, formGonderimTarihi: null, formHataMesaji: mesaj }
          : y,
      ),
    );
  };

  const disTanimTemiz = disTanim.trim();
  const disTanimSayaci = `${disTanimTemiz.length}/80`;
  const disTanimUyarisi = disTanim.includes('\n') || disTanim.includes('\r')
    ? t('formGonderim.disTanimSatirSonu')
    : !disTanimTemiz
      ? t('formGonderim.disTanimBos')
      : disTanimTemiz.length > 80
        ? t('formGonderim.disTanimUzun')
        : null;

  const disTanimDegistir = (deger: string) => {
    setDisTanim(deger);
    setDisTanimYapistirmaUyarisi(false);
  };

  const disTanimYapistir = (e: ClipboardEvent<HTMLInputElement>) => {
    const metin = e.clipboardData.getData('text');
    if (!metin.includes('\n') && !metin.includes('\r')) {
      return;
    }
    e.preventDefault();
    const tekSatir = metin.replace(/[\r\n]+/g, ' ');
    const bas = e.currentTarget.selectionStart ?? disTanim.length;
    const son = e.currentTarget.selectionEnd ?? disTanim.length;
    setDisTanim(`${disTanim.slice(0, bas)}${tekSatir}${disTanim.slice(son)}`);
    setDisTanimYapistirmaUyarisi(true);
  };

  const disTanimKontrol = (): string | null => {
    const temizDisTanim = disTanim.trim();
    if (!temizDisTanim) {
      setHata('talep.disTanimZorunlu');
      return null;
    }
    if (disTanim.includes('\n') || disTanim.includes('\r') || temizDisTanim.length > 80) {
      setHata('talep.disTanimGecersiz');
      return null;
    }
    return temizDisTanim;
  };

  const ozelDosyaKontrol = (tedarikciId: number): File | null | undefined => {
    const ozelDosya = ozelDosyalar[tedarikciId] ?? null;
    if (ozelDosya && !ozelDosya.name.toLowerCase().endsWith('.xlsx')) {
      setHata('talep.formDosyaTuru');
      return undefined;
    }
    if (ozelDosya && ozelDosya.size > 5 * 1024 * 1024) {
      setHata('dosya.boyut');
      return undefined;
    }
    return ozelDosya;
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
      setBasari(null);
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
    const temizDisTanim = disTanimKontrol();
    if (temizDisTanim === null) {
      return;
    }
    const ozelDosya = ozelDosyaKontrol(tedarikciId);
    if (ozelDosya === undefined) {
      return;
    }
    const denemeKimligi = denemeKimlikleri.current[tedarikciId] ?? yeniDenemeKimligi();
    denemeKimlikleri.current[tedarikciId] = denemeKimligi;
    gonderimBaslat(tedarikciId);
    setHata(null);
    setBasari(null);
    try {
      const sonuclar = await satinalmaFormuGonder(talep.id, tedarikciId, temizDisTanim, denemeKimligi, ozelDosya);
      denemeKimlikleri.current[tedarikciId] = yeniDenemeKimligi();
      const sonuc = sonuclar.find((s) => s.tedarikciId === tedarikciId) ?? sonuclar[0];
      if (sonuc) {
        satirGuncelle(tedarikciId, sonuc);
      }
      yuklemePaneliniAc(tedarikciId);
    } catch (e) {
      setHata(e);
      const yanitsiz = e instanceof ApiHatasi && e.durumKodu === undefined;
      if (!yanitsiz) {
        denemeKimlikleri.current[tedarikciId] = yeniDenemeKimligi();
      }
    } finally {
      gonderimBitir(tedarikciId);
    }
  };

  const hepsineGonder = async () => {
    if (topluGonderim) {
      return;
    }
    const temizDisTanim = disTanimKontrol();
    if (temizDisTanim === null) {
      return;
    }
    const hedefler = yazismalar.filter((y) => y.ePosta && (!y.formGonderildiMi || Boolean(y.formHataMesaji)));
    if (hedefler.length === 0) {
      return;
    }
    const dosyalar = new Map<number, File | null>();
    for (const y of hedefler) {
      const ozelDosya = ozelDosyaKontrol(y.tedarikciId);
      if (ozelDosya === undefined) {
        return;
      }
      dosyalar.set(y.tedarikciId, ozelDosya);
    }
    setHata(null);
    setBasari(null);
    setTopluGonderim({ toplam: hedefler.length, tamamlanan: 0 });
    let basarili = 0;
    let hatali = 0;
    for (const y of hedefler) {
      const denemeKimligi = denemeKimlikleri.current[y.tedarikciId] ?? yeniDenemeKimligi();
      denemeKimlikleri.current[y.tedarikciId] = denemeKimligi;
      try {
        const sonuclar = await satinalmaFormuGonder(
          talep.id,
          y.tedarikciId,
          temizDisTanim,
          denemeKimligi,
          dosyalar.get(y.tedarikciId) ?? null,
        );
        const sonuc = sonuclar.find((s) => s.tedarikciId === y.tedarikciId) ?? sonuclar[0];
        if (sonuc) {
          satirGuncelle(y.tedarikciId, sonuc);
          if (sonuc.gonderildiMi && !sonuc.hataMesaji) {
            basarili++;
          } else {
            hatali++;
          }
        } else {
          hatali++;
          satirHata(y.tedarikciId, t('hata.bilinmeyen'));
        }
        denemeKimlikleri.current[y.tedarikciId] = yeniDenemeKimligi();
      } catch (e) {
        hatali++;
        satirHata(y.tedarikciId, hataMetni(e, t));
        const yanitsiz = e instanceof ApiHatasi && e.durumKodu === undefined;
        if (!yanitsiz) {
          denemeKimlikleri.current[y.tedarikciId] = yeniDenemeKimligi();
        }
      } finally {
        setTopluGonderim((onceki) =>
          onceki ? { ...onceki, tamamlanan: onceki.tamamlanan + 1 } : onceki,
        );
      }
    }
    await yukle();
    setTopluGonderim(null);
    setBasari(
      hatali > 0
        ? t('formGonderim.topluOzetKismi', { gonderilen: basarili, hatali })
        : t('formGonderim.topluOzetBasarili', { sayi: basarili }),
    );
  };

  const yuklemePaneliniAc = (tedarikciId: number) => {
    setYuklemePaneli(tedarikciId);
    setSecilenDosya(null);
    setYuklemeNotu('');
    setHata(null);
    setBasari(null);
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
    setBasari(null);
    try {
      await tedarikciFormuYukle(talep.id, tedarikciId, secilenDosya, yuklemeNotu);
      setYuklemePaneli(null);
      setSecilenDosya(null);
      setYuklemeNotu('');
      await yukle();
      setBasari(t('formGonderim.yuklendiMesaj'));
      onUploaded(talep.id);
    } catch (e) {
      setHata(e);
    } finally {
      setYukleniyorTedId(null);
    }
  };

  const hedefSayisi = yazismalar.filter((y) => y.ePosta && (!y.formGonderildiMi || Boolean(y.formHataMesaji))).length;

  if (!acik) {
    return null;
  }

  return (
    <div className="silme-dialog-arka" onClick={onKapat}>
      <div className="silme-dialog form-gonderim-dialog" onClick={(e) => e.stopPropagation()}>
        <h2>{t('formGonderim.baslik')}</h2>
        <div className="form-gonderim-govde">
        <p className="soluk">{talep.baslik}</p>
        <p className="soluk">{t('formGonderim.akisAciklama')}</p>

        {hata !== null && <div className="uyari uyari-hata">{hataMetni(hata, t)}</div>}
        {basari !== null && <div className="uyari uyari-basari">{basari}</div>}

        {yukleniyor && <p className="soluk">{t('formGonderim.yukleniyor')}</p>}

        {!yukleniyor && yazismalar.length > 0 && yazismalar[0].simulasyon && (
          <div className="uyari uyari-bilgi">{t('formGonderim.simulasyonNotu')}</div>
        )}

        {hedefSayisi > 0 && (
          <div className="form-alt form-gonderim-toplu">
            <button
              type="button"
              className="dugme kucuk"
              onClick={hepsineGonder}
              disabled={topluGonderim != null || gonderilenler.size > 0 || yukleniyorTedId != null}
            >
              {topluGonderim
                ? t('formGonderim.topluGonderiliyor', {
                    tamamlanan: Math.min(topluGonderim.tamamlanan + 1, topluGonderim.toplam),
                    toplam: topluGonderim.toplam,
                  })
                : t('formGonderim.hepsineGonder', { sayi: hedefSayisi })}
            </button>
          </div>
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
                    disabled={topluGonderim != null || gonderimdeMi(y.tedarikciId) || yukleniyorTedId != null}
                  />
                  <span className="soluk">{(ozelDosyalar[y.tedarikciId] ?? null)?.name ?? t('formGonderim.dosyaYok')}</span>
                  <button
                    type="button"
                    className="dugme kucuk ikincil"
                    onClick={() => ozelDosyaTemizle(y.tedarikciId)}
                    disabled={topluGonderim != null || !ozelDosyalar[y.tedarikciId] || gonderimdeMi(y.tedarikciId)}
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
                    className={disTanimUyarisi ? 'hata-giris' : undefined}
                    value={disTanim}
                    onChange={(e) => disTanimDegistir(e.target.value)}
                    onPaste={disTanimYapistir}
                    disabled={topluGonderim != null || gonderimdeMi(y.tedarikciId)}
                  />
                  <small className="soluk">{disTanimSayaci}</small>
                  {disTanimUyarisi && <div className="hata">{disTanimUyarisi}</div>}
                  {disTanimYapistirmaUyarisi && (
                    <div className="hata">{t('formGonderim.disTanimSatirSonuYapistirma')}</div>
                  )}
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
                    disabled={topluGonderim != null || gonderimdeMi(y.tedarikciId) || yukleniyorTedId != null}
                  >
                    {gonderimdeMi(y.tedarikciId)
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
                  disabled={topluGonderim != null || gonderimdeMi(y.tedarikciId) || yukleniyorTedId != null}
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
                      disabled={topluGonderim != null || yukleniyorTedId != null || !secilenDosya}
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
        </div>

        <div className="form-alt form-gonderim-alt">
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
