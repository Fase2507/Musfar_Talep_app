import { useCallback, useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { useTranslation } from 'react-i18next';
import { useLocation, useNavigate } from 'react-router-dom';
import { useKimlik } from '../auth';
import {
  fkfSofIndir,
  kuyrukListele,
  satinAlmaEsigiGetir,
  satinAlmaEsigiGuncelle,
  talepGetir,
  tedarikciFormlariGetir,
  tedarikciFormuDosyaIndir,
  tedarikciFormuAmirKarar,
} from '../api';
import { DurumEtiketi } from '../components/DurumEtiketi';
import { hataMetni } from '../hata';
import { talepDegisimiBildir, useTalepDegisimSayaci } from '../talepDegisimleri';
import { tarihBicimle, tutarBicimle, VARSAYILAN_SATIN_ALMA_ESIGI } from '../types';
import type { Talep, TalepTedarikciFormu, TedarikciFormYazisma } from '../types';

export function FormOnayYazismalar() {
  const { t, i18n } = useTranslation();
  const { kullanici } = useKimlik();
  const konum = useLocation();
  const navigate = useNavigate();
  const dil = i18n.resolvedLanguage ?? i18n.language;
  const hedefTalepId = (konum.state as { talepId?: number } | null)?.talepId ?? null;
  const degisimSayaci = useTalepDegisimSayaci();

  const yetkiliRol =
    kullanici?.rol === 'ADMIN' || kullanici?.rol === 'SATIN_ALMA';
  const amirYetkisi = kullanici?.rol === 'ADMIN';
  const satinAlmaYetkisi = kullanici?.rol === 'ADMIN' || kullanici?.rol === 'SATIN_ALMA';

  const [talepler, setTalepler] = useState<Talep[]>([]);
  const [seciliTalepId, setSeciliTalepId] = useState<number | null>(null);
  const [yazismalar, setYazismalar] = useState<TedarikciFormYazisma[]>([]);
  const [yukleniyor, setYukleniyor] = useState(true);
  const [islemde, setIslemde] = useState(false);
  const [fkfIndiriliyor, setFkfIndiriliyor] = useState(false);
  const [hata, setHata] = useState<unknown>(null);
  const [bildirim, setBildirim] = useState<string | null>(null);
  const [kararDialog, setKararDialog] = useState<{
    kayitId: number;
    onay: boolean;
    tedarikciAdi: string;
    teklifFiyati: number | null;
    form: TalepTedarikciFormu | null;
  } | null>(null);
  const [talepArama, setTalepArama] = useState('');
  const [kararNotu, setKararNotu] = useState('');
  const [esikDeger, setEsikDeger] = useState('');
  const [esikKaydediliyor, setEsikKaydediliyor] = useState(false);

  useEffect(() => {
    if (kullanici?.rol !== 'ADMIN') {
      return;
    }
    satinAlmaEsigiGetir()
      .then((sonuc) => setEsikDeger(String(sonuc.deger)))
      .catch(() => setEsikDeger(String(VARSAYILAN_SATIN_ALMA_ESIGI)));
  }, [kullanici?.rol]);

  useEffect(() => {
    if (!kullanici || !yetkiliRol) {
      return;
    }
    (async () => {
      setYukleniyor(true);
      setHata(null);
      try {
        const liste = await kuyrukListele({});
         const ilgili = liste.filter((talep) => {
           const d = talep.satinAlmaFormuDurumu;
           return d != null && d !== 'BEKLIYOR';
         });
         const sirali = [...ilgili].sort((a, b) => {
           const aForm = (a.bekleyenFormSayisi ?? 0) > 0 ? 1 : 0;
           const bForm = (b.bekleyenFormSayisi ?? 0) > 0 ? 1 : 0;
           if (aForm !== bForm) return bForm - aForm;
           return 0;
         });
         setTalepler(sirali);
          setSeciliTalepId((mevcut) => {
            if (hedefTalepId != null && sirali.some((t) => t.id === hedefTalepId)) {
              return hedefTalepId;
            }
            if (mevcut != null) return mevcut;
            const ilkBekleyen = sirali.find((t) => (t.bekleyenFormSayisi ?? 0) > 0);
            return (ilkBekleyen ?? sirali[0])?.id ?? null;
          });
      } catch (e) {
        setHata(e);
      } finally {
        setYukleniyor(false);
      }
    })();
  }, [kullanici, yetkiliRol, degisimSayaci]);

  useEffect(() => {
    if (konum.state != null) {
      navigate(`${konum.pathname}${konum.search}`, { replace: true, state: null });
    }
  }, [konum, navigate]);

  const yazismalariYukle = useCallback(async (talepId: number | null) => {
    if (talepId == null) {
      setYazismalar([]);
      return;
    }
    setYukleniyor(true);
    setHata(null);
    try {
      setYazismalar(await tedarikciFormlariGetir(talepId));
    } catch (e) {
      setHata(e);
    } finally {
      setYukleniyor(false);
    }
  }, []);

  useEffect(() => {
    if (seciliTalepId != null) {
      yazismalariYukle(seciliTalepId);
    }
  }, [seciliTalepId, yazismalariYukle, degisimSayaci]);

  const seciliTalep = talepler.find((talep) => talep.id === seciliTalepId) ?? null;
  const aramaMetni = talepArama.trim().toLocaleLowerCase('tr-TR');
  const filtreliTalepler = aramaMetni
    ? talepler.filter((talep) =>
        String(talep.id).includes(aramaMetni)
        || `#${talep.id}`.includes(aramaMetni)
        || talep.baslik.toLocaleLowerCase('tr-TR').includes(aramaMetni))
    : talepler;
  const gorunenTalepler = seciliTalep != null && !filtreliTalepler.some((t) => t.id === seciliTalep.id)
    ? [seciliTalep, ...filtreliTalepler]
    : filtreliTalepler;
  const bekleyenFormSayisi = yazismalar.reduce(
    (toplam, yazisma) =>
      toplam + yazisma.formlar.filter((form) => form.amirDurumu === 'BEKLIYOR').length,
    0,
  );
  const esikSayi = Number(esikDeger);
  const esikMetin = Number.isFinite(esikSayi) && esikSayi > 0
    ? tutarBicimle(esikSayi, dil)
    : tutarBicimle(VARSAYILAN_SATIN_ALMA_ESIGI, dil);

  const enDusukTeklif = (() => {
    const fiyatlar = yazismalar
      .map((y) => y.teklifFiyati)
      .filter((fiyat): fiyat is number => fiyat != null);
    return fiyatlar.length > 0 ? Math.min(...fiyatlar) : null;
  })();

  const kararVer = async () => {
    if (!kararDialog || !seciliTalepId) {
      return;
    }
    if (!kararDialog.onay && kararNotu.trim().length < 5) {
      setHata('satinAlmaPazarArastirma.hataGerekceKisa');
      return;
    }
    setIslemde(true);
    setHata(null);
    try {
      await tedarikciFormuAmirKarar(seciliTalepId, kararDialog.kayitId, {
        onay: kararDialog.onay,
        not: kararNotu.trim(),
      });
      const guncelTalep = await talepGetir(seciliTalepId);
      setTalepler((onceki) =>
        onceki.map((talep) => (talep.id === guncelTalep.id ? guncelTalep : talep)),
      );
      setBildirim(
        kararDialog.onay
          ? t('formOnay.kararVerildiOnay')
          : t('formOnay.kararVerildiRed'),
      );
      setKararDialog(null);
      setKararNotu('');
      await yazismalariYukle(seciliTalepId);
      talepDegisimiBildir('formKarari', [seciliTalepId]);
    } catch (e) {
      setHata(e);
      setKararDialog(null);
    } finally {
      setIslemde(false);
    }
  };

  const dosyaIndir = async (form: TalepTedarikciFormu) => {
    if (!seciliTalepId) {
      return;
    }
    setHata(null);
    try {
      await tedarikciFormuDosyaIndir(seciliTalepId, form.id, form.dosyaAdi ?? `tedarikci-formu-${form.id}.xlsx`);
    } catch (e) {
      setHata(e);
    }
  };

  const fkfSofIndirIslem = async () => {
    if (!seciliTalep) {
      return;
    }
    setHata(null);
    setBildirim(null);
    setFkfIndiriliyor(true);
    try {
      await fkfSofIndir(seciliTalep.id);
      setBildirim(t('formOnay.fkfSofIndirildi'));
    } catch (e) {
      if (e && typeof e === 'object' && 'kod' in e) {
        setHata(e);
      } else {
        setHata('formOnay.fkfSofIndirmeHatasi');
      }
    } finally {
      setFkfIndiriliyor(false);
    }
  };

  async function esikKaydet(olay: FormEvent) {
    olay.preventDefault();
    const deger = Number(esikDeger);
    if (!Number.isFinite(deger) || deger <= 0) {
      setHata('ayar.degerGecersiz');
      return;
    }
    setEsikKaydediliyor(true);
    setHata(null);
    setBildirim(null);
    try {
      const sonuc = await satinAlmaEsigiGuncelle(deger);
      setEsikDeger(String(sonuc.deger));
      setBildirim(t('yonetim.esikGuncellendi'));
    } catch (e) {
      setHata(e);
    } finally {
      setEsikKaydediliyor(false);
    }
  }

  if (!kullanici) {
    return null;
  }
  if (!yetkiliRol) {
    return (
      <div className="sayfa">
        <div className="uyari uyari-hata">{t('formOnay.yetkisiz')}</div>
      </div>
    );
  }

  return (
    <div className="sayfa">
      <div className="sayfa-baslik">
        <div>
          <h1>{t('formOnay.baslik')}</h1>
          <p className="soluk">{t('formOnay.altBaslik')}</p>
        </div>
      </div>

      {bildirim && <div className="uyari uyari-basari">{bildirim}</div>}
      {hata !== null && <div className="uyari uyari-hata">{hataMetni(hata, t)}</div>}

      {kullanici?.rol === 'ADMIN' && (
        <section className="ayar-kart detay-kart">
          <h2>{t('yonetim.esikBaslik')}</h2>
          <p className="soluk">{t('yonetim.esikAciklama', { esik: esikMetin ?? '' })}</p>
          <form className="ayar-form" onSubmit={esikKaydet}>
            <label className="alan">
              <span>{t('yonetim.esikEtiket')}</span>
              <input
                type="number"
                min="0.01"
                step="0.01"
                value={esikDeger}
                onChange={(e) => setEsikDeger(e.target.value)}
              />
            </label>
            <button type="submit" className="dugme" disabled={esikKaydediliyor}>
              {esikKaydediliyor ? t('yonetim.esikKaydediliyor') : t('yonetim.esikKaydet')}
            </button>
          </form>
        </section>
      )}

      <div className="filtreler">
        <input
          type="search"
          value={talepArama}
          onChange={(e) => setTalepArama(e.target.value)}
          placeholder={t('formOnay.talepAraPlaceholder')}
          aria-label={t('formOnay.talepAraPlaceholder')}
        />
        <select
          value={seciliTalepId ?? ''}
          onChange={(e) => setSeciliTalepId(Number(e.target.value))}
          aria-label={t('formOnay.talepSecimAria')}
        >
          <option value="" disabled>
            {t('formOnay.talepSecim')}
          </option>
           {gorunenTalepler.map((talep) => (
             <option key={talep.id} value={talep.id}>
               #{talep.id} — {talep.baslik}
               {(talep.bekleyenFormSayisi ?? 0) > 0 ? ` (${talep.bekleyenFormSayisi} ${t('menu.gelenForm')})` : ''}
             </option>
           ))}
        </select>
      </div>

      {yukleniyor && <p className="soluk">{t('liste.yukleniyor')}</p>}

      {!yukleniyor && seciliTalepId == null && (
        <div className="bos-durum">
          <h2>{t('formOnay.bos')}</h2>
          <p>{t('formOnay.bosMetin')}</p>
        </div>
      )}

      {seciliTalep && (
        <div className="form-onay-ust">
          <span className="talep-baslik">{seciliTalep.baslik}</span>
          <DurumEtiketi durum={seciliTalep.durum} />
          <span className="soluk">
            {t('formOnay.formDurumu')}: {t(`satinAlmaFormuDurumu.${seciliTalep.satinAlmaFormuDurumu}`, { defaultValue: seciliTalep.satinAlmaFormuDurumu ?? '' })}
            {bekleyenFormSayisi > 0 && (
              <> • {t('formOnay.bekleyenFormSayisi', { sayi: bekleyenFormSayisi })}</>
            )}
          </span>
          <button
            type="button"
            className="dugme kucuk ikincil"
            onClick={() => void fkfSofIndirIslem()}
            disabled={fkfIndiriliyor}
          >
            {fkfIndiriliyor ? t('formOnay.fkfSofIndiriliyor') : t('formOnay.fkfSofIndir')}
          </button>
        </div>
      )}

      {seciliTalep && yazismalar.length > 0 && (
        <div className="karsilastirma-sarmal">
          <h2>{t('formOnay.karsilastirma')}</h2>
          <div className="tablo-sarmal">
            <table className="kuyruk-tablo karsilastirma-tablo">
              <thead>
                <tr>
                  <th>{t('formOnay.tabloTedarikci')}</th>
                  <th>{t('formOnay.tabloTeklifFiyati')}</th>
                  <th>{t('formOnay.tabloTeslimSuresi')}</th>
                  <th>{t('formOnay.tabloGelenForm')}</th>
                  <th>{t('formOnay.tabloFormDurumu')}</th>
                </tr>
              </thead>
              <tbody>
                {yazismalar.map((y) => {
                  const sonForm = y.formlar[0] ?? null;
                  return (
                    <tr key={y.tedarikciId}>
                      <td>
                        <strong>{y.tedarikciAdi}</strong>
                        <span className="soluk yazisma-eposta">{y.ePosta ?? t('formGonderim.ePostaYok')}</span>
                      </td>
                      <td>
                        {y.teklifFiyati == null ? (
                          <span className="soluk teklif-bekleniyor">{t('formOnay.teklifBekleniyor')}</span>
                        ) : (
                          <span className="teklif-fiyat-hucre">
                            {tutarBicimle(y.teklifFiyati, dil) ?? t('genel.bosDeger')}
                            {enDusukTeklif != null && y.teklifFiyati === enDusukTeklif && (
                              <span className="en-uygun-rozet">{t('formOnay.enUygunFiyat')}</span>
                            )}
                          </span>
                        )}
                      </td>
                      <td>{y.teslimSuresi || t('genel.bosDeger')}</td>
                      <td>
                        {sonForm
                          ? `${sonForm.dosyaAdi ?? t('formGonderim.dosya')} — ${tarihBicimle(sonForm.yuklenmeTarihi, dil) ?? '-'}`
                          : t('formOnay.formYok')}
                      </td>
                      <td>
                        {sonForm
                          ? t(`amirFormDurumu.${sonForm.amirDurumu}`, { defaultValue: sonForm.amirDurumu })
                          : t('formOnay.henuzFormGelmedi')}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
          <p className="soluk karsilastirma-not">{t('formOnay.teklifTalepDuzeyi')}</p>
        </div>
      )}

      <div className="yazisma-liste">
        {yazismalar.map((y) => (
          <div key={y.tedarikciId} className="yazisma-kart">
            <div className="form-gonderim-baslik">
              <strong>{y.tedarikciAdi}</strong>
              <span className="soluk">{y.ePosta ?? t('formGonderim.ePostaYok')}</span>
            </div>

            <ol className="zaman-cizelgesi">
              <li className={y.formGonderildiMi ? 'zc-adim zc-tamam' : 'zc-adim zc-hata'}>
                <strong>{t('formOnay.adimGonderildi')}</strong>
                {y.formGonderildiMi && (
                  <span className="soluk">{tarihBicimle(y.formGonderimTarihi, dil) ?? '-'}</span>
                )}
                {!y.formGonderildiMi && y.formHataMesaji && (
                  <span className="soluk">{y.formHataMesaji}</span>
                )}
                {!y.formGonderildiMi && !y.formHataMesaji && (
                  <span className="soluk">{t('formOnay.henuzGonderilmedi')}</span>
                )}
              </li>
              {y.formlar.map((form) => (
                <li
                  key={form.id}
                  className={`zc-adim ${form.amirDurumu === 'BEKLIYOR' ? 'zc-bekliyor' : form.amirDurumu === 'ONAYLANDI' ? 'zc-tamam' : 'zc-hata'}`}
                >
                  <strong>{t('formOnay.adimFormAlindi')}</strong>
                  <span className="soluk">
                    {tarihBicimle(form.yuklenmeTarihi, dil) ?? '-'} • {form.yukleyenAd}
                  </span>
                  {form.dosyaAdi && (
                    <button type="button" className="baglanti" onClick={() => dosyaIndir(form)}>
                      {form.dosyaAdi} — {t('formOnay.dosyaIndir')}
                    </button>
                  )}
                  {form.satinAlmaNotu && (
                    <span className="soluk">
                      {t('formOnay.satinAlmaNotu')}: {form.satinAlmaNotu}
                    </span>
                  )}
                  {form.amirDurumu === 'BEKLIYOR' && (
                    <span>{t('formOnay.adimAmirBekliyor')}</span>
                  )}
                  {form.amirDurumu !== 'BEKLIYOR' && (
                    <span className={form.amirDurumu === 'ONAYLANDI' ? 'durum-tamam' : 'durum-hata'}>
                      {t(`amirFormDurumu.${form.amirDurumu}`, { defaultValue: form.amirDurumu })}
                      {tarihBicimle(form.amirKararTarihi, dil) ? ` — ${tarihBicimle(form.amirKararTarihi, dil)}` : ''}
                      {form.amirKararVerenAd ? ` — ${form.amirKararVerenAd}` : ''}
                    </span>
                  )}
                  {form.amirNotu && (
                    <span className="soluk">{t('formOnay.amirNotu')}: {form.amirNotu}</span>
                  )}
                  {amirYetkisi && form.amirDurumu === 'BEKLIYOR' && (
                    <div className="form-alt">
                      <button
                        type="button"
                        className="dugme kucuk"
                        onClick={() => {
                          setKararDialog({
                            kayitId: form.id,
                            onay: true,
                            tedarikciAdi: y.tedarikciAdi,
                            teklifFiyati: y.teklifFiyati,
                            form,
                          });
                          setKararNotu('');
                        }}
                        disabled={islemde}
                      >
                        {t('formOnay.onayla')}
                      </button>
                      <button
                        type="button"
                        className="dugme kucuk tehlike"
                        onClick={() => {
                          setKararDialog({
                            kayitId: form.id,
                            onay: false,
                            tedarikciAdi: y.tedarikciAdi,
                            teklifFiyati: y.teklifFiyati,
                            form,
                          });
                          setKararNotu('');
                        }}
                        disabled={islemde}
                      >
                        {t('formOnay.reddet')}
                      </button>
                    </div>
                  )}
                </li>
              ))}
              {y.formlar.length === 0 && (
                <li className="zc-adim">
                  <span className="soluk">{t('formOnay.henuzFormGelmedi')}</span>
                </li>
              )}
            </ol>
          </div>
        ))}
      </div>

      {satinAlmaYetkisi && seciliTalep && (
        <p className="soluk">{t('formOnay.yuklemeIpucu')}</p>
      )}

      {kararDialog != null && (
        <div className="silme-dialog-arka" onClick={() => setKararDialog(null)}>
          <div className="silme-dialog" onClick={(e) => e.stopPropagation()}>
            <h2>
              {kararDialog.onay
                ? t('formOnay.onaySoru')
                : t('formOnay.redSoru')}
            </h2>
            <div className="uyari uyari-bilgi karar-baglam">
              <strong>{seciliTalep?.baslik}</strong>
              <span>
                {t('formOnay.birimFiyat')}: {tutarBicimle(kararDialog.teklifFiyati, dil) ?? t('genel.bosDeger')}
                {' • '}{t('formOnay.toplamTutar')}: {
                  kararDialog.teklifFiyati != null && kararDialog.teklifFiyati > 0
                    && seciliTalep?.miktar != null && seciliTalep.miktar > 0
                    ? (tutarBicimle(kararDialog.teklifFiyati * seciliTalep.miktar, dil) ?? t('genel.bosDeger'))
                    : t('genel.bosDeger')
                }
                {seciliTalep?.miktar != null && (
                  <>{' • '}{t('satinAlmaPazarArastirma.adetKisa', { miktar: seciliTalep.miktar })}</>
                )}
              </span>
              <span>
                {t('satinAlmaPazarArastirma.tabloTedarikciler')}: {kararDialog.tedarikciAdi}
              </span>
              {kararDialog.form?.dosyaAdi && (
                <span>
                  {t('formGonderim.gelenForm')}: {kararDialog.form.dosyaAdi}{' '}
                  <button
                    type="button"
                    className="baglanti"
                    onClick={(e) => {
                      e.stopPropagation();
                      if (seciliTalepId && kararDialog.form) {
                        dosyaIndir(kararDialog.form);
                      }
                    }}
                  >
                    {t('formOnay.dosyaIndir')}
                  </button>
                </span>
              )}
            </div>
            <div className="form">
              <div className="alan">
                <span>{t('formOnay.kararNotu')}</span>
                <textarea
                  value={kararNotu}
                  onChange={(e) => setKararNotu(e.target.value)}
                  placeholder={
                    kararDialog.onay
                      ? t('formOnay.kararNotuPlaceholder')
                      : t('formOnay.redGerekcePlaceholder')
                  }
                />
              </div>
            </div>
            <div className="form-alt" style={{ marginTop: 12 }}>
              <button
                type="button"
                className="dugme ikincil"
                onClick={() => setKararDialog(null)}
                disabled={islemde}
              >
                {t('detay.vazgec')}
              </button>
              <button
                type="button"
                className={`dugme ${kararDialog.onay ? '' : 'tehlike'}`}
                onClick={kararVer}
                disabled={islemde}
              >
                {islemde
                  ? t('satinAlmaPazarArastirma.isleniyor')
                  : kararDialog.onay
                    ? t('formOnay.onayla')
                    : t('formOnay.reddet')}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
