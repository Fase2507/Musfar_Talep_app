import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useLocation, useNavigate } from 'react-router-dom';
import { useKimlik } from '../auth';
import {
  fkfSofDurumuGetir,
  fkfSofGonder,
  fkfSofIndir,
  fkfSofSatinAlmaDosyaIndir,
  fkfSofYoneticiDosyaIndir,
  fkfSofYoneticiYukle,
  kuyrukListele,
  talepGetir,
  tedarikciFormlariGetir,
  tedarikciFormuDosyaIndir,
  tedarikciFormuAmirKarar,
} from '../api';
import { DurumEtiketi } from '../components/DurumEtiketi';
import { hataMetni } from '../hata';
import { talepDegisimiBildir, useTalepDegisimSayaci } from '../talepDegisimleri';
import { tarihBicimle, tutarBicimle } from '../types';
import type {
  FkfSofBelgeDurumu,
  Talep,
  TalepTedarikciFormu,
  TedarikciFormYazisma,
} from '../types';

type FormOnaySekme = 'ONAY_BEKLEYEN' | 'YAZISMA' | 'ONAYLANDI' | 'REDDEDILDI' | 'TUMU';

function onayBekleyenMi(talep: Talep): boolean {
  return (talep.bekleyenFormSayisi ?? 0) > 0 || talep.satinAlmaFormuDurumu === 'AMIR_ONAYI_BEKLIYOR';
}

function sekmeEslesirMi(talep: Talep, sekme: FormOnaySekme): boolean {
  if (sekme === 'TUMU') {
    return true;
  }
  if (sekme === 'ONAY_BEKLEYEN') {
    return onayBekleyenMi(talep);
  }
  if (onayBekleyenMi(talep)) {
    return false;
  }
  if (sekme === 'ONAYLANDI') {
    return talep.satinAlmaFormuDurumu === 'ONAYLANDI';
  }
  if (sekme === 'REDDEDILDI') {
    return talep.satinAlmaFormuDurumu === 'REDDEDILDI';
  }
  return talep.satinAlmaFormuDurumu !== 'ONAYLANDI' && talep.satinAlmaFormuDurumu !== 'REDDEDILDI';
}

function talepSekmesiBul(talep: Talep): FormOnaySekme {
  if (onayBekleyenMi(talep)) {
    return 'ONAY_BEKLEYEN';
  }
  if (talep.satinAlmaFormuDurumu === 'ONAYLANDI') {
    return 'ONAYLANDI';
  }
  if (talep.satinAlmaFormuDurumu === 'REDDEDILDI') {
    return 'REDDEDILDI';
  }
  return 'YAZISMA';
}

export function FormOnayYazismalar() {
  const { t, i18n } = useTranslation();
  const { kullanici } = useKimlik();
  const konum = useLocation();
  const navigate = useNavigate();
  const dil = i18n.resolvedLanguage ?? i18n.language;
  const hedefTalepId = (konum.state as { talepId?: number } | null)?.talepId ?? null;
  const hedefTalepIdRef = useRef<number | null>(hedefTalepId);
  if (hedefTalepId != null) {
    hedefTalepIdRef.current = hedefTalepId;
  }
  const degisimSayaci = useTalepDegisimSayaci();

  const yetkiliRol =
    kullanici?.rol === 'ADMIN' || kullanici?.rol === 'SATIN_ALMA';
  const amirYetkisi = kullanici?.rol === 'ADMIN';
  const satinAlmaYetkisi = kullanici?.rol === 'SATIN_ALMA';

  const [talepler, setTalepler] = useState<Talep[]>([]);
  const [aktifSekme, setAktifSekme] = useState<FormOnaySekme>('ONAY_BEKLEYEN');
  const aktifSekmeRef = useRef<FormOnaySekme>(aktifSekme);
  aktifSekmeRef.current = aktifSekme;
  const [seciliTalepId, setSeciliTalepId] = useState<number | null>(null);
  const seciliTalepIdRef = useRef<number | null>(seciliTalepId);
  seciliTalepIdRef.current = seciliTalepId;
  const [yazismalar, setYazismalar] = useState<TedarikciFormYazisma[]>([]);
  const [fkfSofDurumu, setFkfSofDurumu] = useState<FkfSofBelgeDurumu | null>(null);
  const [satinAlmaDosya, setSatinAlmaDosya] = useState<File | null>(null);
  const [yoneticiDosya, setYoneticiDosya] = useState<File | null>(null);
  const [fkfYukleniyor, setFkfYukleniyor] = useState(false);
  const [fkfDosyaIndiriliyor, setFkfDosyaIndiriliyor] = useState<'satinAlma' | 'yonetici' | null>(null);
  const satinAlmaInputRef = useRef<HTMLInputElement | null>(null);
  const yoneticiInputRef = useRef<HTMLInputElement | null>(null);
  const [listeYukleniyor, setListeYukleniyor] = useState(true);
  const [detayYukleniyor, setDetayYukleniyor] = useState(false);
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

  useEffect(() => {
    if (!kullanici || !yetkiliRol) {
      return;
    }
    (async () => {
      setListeYukleniyor(true);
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
          return b.id - a.id;
        });
        setTalepler(sirali);
        const hedefId = hedefTalepIdRef.current;
        if (hedefId != null) {
          const hedefTalep = sirali.find((t) => t.id === hedefId);
          if (hedefTalep) {
            hedefTalepIdRef.current = null;
            const hedefSekme = talepSekmesiBul(hedefTalep);
            setAktifSekme(hedefSekme);
            setSeciliTalepId(hedefTalep.id);
            return;
          }
        }
        setSeciliTalepId((mevcut) => {
          const gecerliSekme = aktifSekmeRef.current;
          const sekmeListesi = sirali.filter((t) => sekmeEslesirMi(t, gecerliSekme));
          if (mevcut != null && sekmeListesi.some((t) => t.id === mevcut)) {
            return mevcut;
          }
          return sekmeListesi[0]?.id ?? null;
        });
      } catch (e) {
        setHata(e);
      } finally {
        setListeYukleniyor(false);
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
      setFkfSofDurumu(null);
      return;
    }
    setDetayYukleniyor(true);
    setHata(null);
    try {
      const [formListesi, fkfDurum] = await Promise.all([
        tedarikciFormlariGetir(talepId),
        fkfSofDurumuGetir(talepId),
      ]);
      if (seciliTalepIdRef.current !== talepId) {
        return;
      }
      setYazismalar(formListesi);
      setFkfSofDurumu(fkfDurum);
    } catch (e) {
      if (seciliTalepIdRef.current === talepId) {
        setHata(e);
      }
    } finally {
      if (seciliTalepIdRef.current === talepId) {
        setDetayYukleniyor(false);
      }
    }
  }, []);

  useEffect(() => {
    setSatinAlmaDosya(null);
    setYoneticiDosya(null);
    if (satinAlmaInputRef.current) {
      satinAlmaInputRef.current.value = '';
    }
    if (yoneticiInputRef.current) {
      yoneticiInputRef.current.value = '';
    }
  }, [seciliTalepId]);

  useEffect(() => {
    if (seciliTalepId != null) {
      yazismalariYukle(seciliTalepId);
    } else {
      setYazismalar([]);
      setFkfSofDurumu(null);
    }
  }, [seciliTalepId, yazismalariYukle, degisimSayaci]);

  const sekmeSayaclari = useMemo(() => {
    const sayac: Record<FormOnaySekme, number> = {
      ONAY_BEKLEYEN: 0,
      YAZISMA: 0,
      ONAYLANDI: 0,
      REDDEDILDI: 0,
      TUMU: talepler.length,
    };
    for (const talep of talepler) {
      if (sekmeEslesirMi(talep, 'ONAY_BEKLEYEN')) {
        sayac.ONAY_BEKLEYEN += 1;
      } else if (sekmeEslesirMi(talep, 'ONAYLANDI')) {
        sayac.ONAYLANDI += 1;
      } else if (sekmeEslesirMi(talep, 'REDDEDILDI')) {
        sayac.REDDEDILDI += 1;
      } else {
        sayac.YAZISMA += 1;
      }
    }
    return sayac;
  }, [talepler]);

  const sekmedekiTalepler = useMemo(
    () => talepler.filter((talep) => sekmeEslesirMi(talep, aktifSekme)),
    [talepler, aktifSekme],
  );

  const aramaMetni = talepArama.trim().toLocaleLowerCase('tr-TR');
  const gorunenTalepler = useMemo(
    () => (aramaMetni
      ? sekmedekiTalepler.filter((talep) =>
          String(talep.id).includes(aramaMetni)
          || `#${talep.id}`.includes(aramaMetni)
          || talep.baslik.toLocaleLowerCase('tr-TR').includes(aramaMetni))
      : sekmedekiTalepler),
    [sekmedekiTalepler, aramaMetni],
  );

  const seciliTalep = talepler.find((talep) => talep.id === seciliTalepId) ?? null;

  const sekmeDegistir = (yeniSekme: FormOnaySekme) => {
    setAktifSekme(yeniSekme);
    const yeniListe = talepler.filter((talep) => sekmeEslesirMi(talep, yeniSekme));
    if (seciliTalepId == null || !yeniListe.some((talep) => talep.id === seciliTalepId)) {
      setSeciliTalepId(yeniListe[0]?.id ?? null);
    }
  };
  const bekleyenFormSayisi = yazismalar.reduce(
    (toplam, yazisma) =>
      toplam + yazisma.formlar.filter((form) => form.amirDurumu === 'BEKLIYOR').length,
    0,
  );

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
      const guncelTalepler = talepler.map((talep) =>
        talep.id === guncelTalep.id ? guncelTalep : talep,
      );
      setTalepler(guncelTalepler);
      setBildirim(
        kararDialog.onay
          ? t('formOnay.kararVerildiOnay')
          : t('formOnay.kararVerildiRed'),
      );
      setKararDialog(null);
      setKararNotu('');
      if (!sekmeEslesirMi(guncelTalep, aktifSekme)) {
        const kalanlar = guncelTalepler.filter((talep) => sekmeEslesirMi(talep, aktifSekme));
        const sonrakiId = kalanlar[0]?.id ?? null;
        setSeciliTalepId(sonrakiId);
        if (sonrakiId == null) {
          setYazismalar([]);
          setFkfSofDurumu(null);
        }
      } else {
        await yazismalariYukle(seciliTalepId);
      }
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

  const belgeDogrula = (dosya: File | null): string | null => {
    if (!dosya) {
      return 'formOnay.fkfSofDosyaSeciniz';
    }
    const ad = dosya.name.toLowerCase();
    if (!ad.endsWith('.xlsx') && !ad.endsWith('.pdf')) {
      return 'formOnay.fkfSofDosyaTuruHata';
    }
    if (dosya.size > 5 * 1024 * 1024) {
      return 'formOnay.fkfSofDosyaBoyutHata';
    }
    return null;
  };

  const fkfSofGonderIslem = async () => {
    if (!seciliTalep) {
      return;
    }
    const dogrulamaHatasi = belgeDogrula(satinAlmaDosya);
    if (dogrulamaHatasi) {
      setHata(dogrulamaHatasi);
      return;
    }
    if (fkfSofDurumu?.durum === 'ONAYLANDI' && !window.confirm(t('formOnay.fkfSofSifirlamaOnay'))) {
      return;
    }
    setHata(null);
    setBildirim(null);
    setFkfYukleniyor(true);
    try {
      const guncel = await fkfSofGonder(seciliTalep.id, satinAlmaDosya!);
      setFkfSofDurumu(guncel);
      setSatinAlmaDosya(null);
      if (satinAlmaInputRef.current) {
        satinAlmaInputRef.current.value = '';
      }
      setBildirim(t('formOnay.fkfSofGonderildi'));
      talepDegisimiBildir('fkfSof', [seciliTalep.id]);
    } catch (e) {
      setHata(e);
    } finally {
      setFkfYukleniyor(false);
    }
  };

  const fkfSofYoneticiYukleIslem = async () => {
    if (!seciliTalep) {
      return;
    }
    const dogrulamaHatasi = belgeDogrula(yoneticiDosya);
    if (dogrulamaHatasi) {
      setHata(dogrulamaHatasi);
      return;
    }
    setHata(null);
    setBildirim(null);
    setFkfYukleniyor(true);
    try {
      const guncel = await fkfSofYoneticiYukle(seciliTalep.id, yoneticiDosya!);
      setFkfSofDurumu(guncel);
      setYoneticiDosya(null);
      if (yoneticiInputRef.current) {
        yoneticiInputRef.current.value = '';
      }
      setBildirim(t('formOnay.fkfSofOnayliYuklendi'));
      talepDegisimiBildir('fkfSof', [seciliTalep.id]);
    } catch (e) {
      setHata(e);
    } finally {
      setFkfYukleniyor(false);
    }
  };

  const fkfSofBelgeIndirIslem = async (tip: 'satinAlma' | 'yonetici') => {
    if (!seciliTalep || !fkfSofDurumu) {
      return;
    }
    setHata(null);
    setFkfDosyaIndiriliyor(tip);
    try {
      if (tip === 'satinAlma') {
        await fkfSofSatinAlmaDosyaIndir(seciliTalep.id, fkfSofDurumu.gonderilenDosyaAdi);
      } else {
        await fkfSofYoneticiDosyaIndir(seciliTalep.id, fkfSofDurumu.onayliDosyaAdi);
      }
    } catch (e) {
      if (e && typeof e === 'object' && 'kod' in e) {
        setHata(e);
      } else {
        setHata('formOnay.fkfSofIndirmeHatasi');
      }
    } finally {
      setFkfDosyaIndiriliyor(null);
    }
  };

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

      <div className="form-onay-sekmeler" role="tablist" aria-label={t('formOnay.baslik')}>
        {(
          [
            ['ONAY_BEKLEYEN', t('formOnay.sekmeOnayBekleyenler')],
            ['YAZISMA', t('formOnay.sekmeYazismaSurecinde')],
            ['ONAYLANDI', t('formOnay.sekmeOnaylananlar')],
            ['REDDEDILDI', t('formOnay.sekmeReddedilenler')],
            ['TUMU', t('formOnay.sekmeTumu')],
          ] as [FormOnaySekme, string][]
        ).map(([anahtar, etiket]) => {
          const aktif = aktifSekme === anahtar;
          return (
            <button
              key={anahtar}
              type="button"
              role="tab"
              aria-selected={aktif}
              className={`pazar-sekme form-onay-sekme${aktif ? ' aktif' : ''}`}
              onClick={() => sekmeDegistir(anahtar)}
            >
              <span>{etiket}</span>
              <span className="form-onay-sekme-sayac">{sekmeSayaclari[anahtar]}</span>
            </button>
          );
        })}
      </div>

      {listeYukleniyor && <p className="soluk">{t('liste.yukleniyor')}</p>}

      {!listeYukleniyor && (
        <div className="form-onay-duzen">
          <aside className="form-onay-liste-panel">
            <input
              type="search"
              className="form-onay-arama"
              value={talepArama}
              onChange={(e) => setTalepArama(e.target.value)}
              placeholder={t('formOnay.talepAraPlaceholder')}
              aria-label={t('formOnay.talepAraPlaceholder')}
            />
            {gorunenTalepler.length === 0 ? (
              <p className="soluk form-onay-liste-bos">{t('formOnay.sekmeBos')}</p>
            ) : (
              <div className="form-onay-liste" role="listbox" aria-label={t('formOnay.talepSecimAria')}>
                {gorunenTalepler.map((talep) => {
                  const secili = talep.id === seciliTalepId;
                  const bekleyenSayi = talep.bekleyenFormSayisi ?? 0;
                  return (
                    <button
                      key={talep.id}
                      type="button"
                      role="option"
                      aria-selected={secili}
                      className={`form-onay-liste-ogesi${secili ? ' aktif' : ''}`}
                      onClick={() => setSeciliTalepId(talep.id)}
                    >
                      <div className="form-onay-liste-ust">
                        <span className="form-onay-liste-no">#{talep.id}</span>
                        <DurumEtiketi durum={talep.durum} />
                      </div>
                      <strong className="form-onay-liste-baslik">{talep.baslik}</strong>
                      <div className="form-onay-liste-alt">
                        <span className="soluk">{talep.birim}</span>
                        {bekleyenSayi > 0 && (
                          <span className="form-onay-bekleyen-rozet">
                            {t('formOnay.formBekliyorRozet', { sayi: bekleyenSayi })}
                          </span>
                        )}
                      </div>
                    </button>
                  );
                })}
              </div>
            )}
          </aside>

          <section className="form-onay-detay-panel">
            {seciliTalep == null && (
              <div className="bos-durum">
                <h2>{talepler.length === 0 ? t('formOnay.bos') : t('formOnay.sekmeBos')}</h2>
                <p>{talepler.length === 0 ? t('formOnay.bosMetin') : t('formOnay.sekmeBosMetin')}</p>
              </div>
            )}

            {seciliTalep && (
              <>
                <div className="form-onay-ust">
                  <span className="talep-baslik">#{seciliTalep.id} — {seciliTalep.baslik}</span>
                  <DurumEtiketi durum={seciliTalep.durum} />
                  <span className="soluk">
                    {t('formOnay.formDurumu')}: {t(`satinAlmaFormuDurumu.${seciliTalep.satinAlmaFormuDurumu}`, { defaultValue: seciliTalep.satinAlmaFormuDurumu ?? '' })}
                    {bekleyenFormSayisi > 0 && (
                      <> • {t('formOnay.bekleyenFormSayisi', { sayi: bekleyenFormSayisi })}</>
                    )}
                  </span>
                </div>

                {!detayYukleniyor && fkfSofDurumu && (
                  <section className="fkf-sof-kart" aria-label={t('formOnay.fkfSofBaslik')}>
                    <div className="fkf-sof-kart-baslik">
                      <div>
                        <h2>{t('formOnay.fkfSofBaslik')}</h2>
                        <p className="soluk">{t('formOnay.fkfSofAltBaslik')}</p>
                      </div>
                      <span
                        className={`fkf-sof-rozet${fkfSofDurumu.durum === 'ONAYLANDI' ? ' onaylandi' : fkfSofDurumu.durum === 'YONETICIDE' ? ' yoneticide' : ''}`}
                      >
                        {fkfSofDurumu.durum === 'ONAYLANDI'
                          ? t('formOnay.fkfSofDurumOnaylandi')
                          : fkfSofDurumu.durum === 'YONETICIDE'
                            ? t('formOnay.fkfSofDurumYoneticide')
                            : t('formOnay.fkfSofDurumYok')}
                      </span>
                    </div>

                    <div className="fkf-sof-adimlar">
                      <div className={`fkf-sof-adim${fkfSofDurumu.gonderilenDosyaAdi ? ' tamam' : ''}`}>
                        <div className="fkf-sof-adim-ust">
                          <strong>{t('formOnay.fkfSofAdim1Baslik')}</strong>
                          {satinAlmaYetkisi && (
                            <button
                              type="button"
                              className="baglanti fkf-sof-sablon-baglanti"
                              onClick={() => void fkfSofIndirIslem()}
                              disabled={fkfIndiriliyor}
                            >
                              {fkfIndiriliyor ? t('formOnay.fkfSofIndiriliyor') : t('formOnay.fkfSofSablonIndir')}
                            </button>
                          )}
                        </div>

                        {fkfSofDurumu.gonderilenDosyaAdi ? (
                          <div className="fkf-sof-dosya-kutu">
                            <span className="fkf-sof-dosya-adi">{fkfSofDurumu.gonderilenDosyaAdi}</span>
                            <span className="soluk fkf-sof-dosya-meta">
                              {fkfSofDurumu.gonderenAd ? t('formOnay.fkfSofGonderenBilgi', { ad: fkfSofDurumu.gonderenAd }) : ''}
                              {fkfSofDurumu.gonderenAd && fkfSofDurumu.gonderimTarihi ? ' • ' : ''}
                              {tarihBicimle(fkfSofDurumu.gonderimTarihi, dil) ?? ''}
                            </span>
                            <div className="fkf-sof-aksiyonlar">
                              <button
                                type="button"
                                className={amirYetkisi ? 'dugme kucuk' : 'dugme kucuk ikincil'}
                                onClick={() => void fkfSofBelgeIndirIslem('satinAlma')}
                                disabled={fkfDosyaIndiriliyor === 'satinAlma'}
                              >
                                {fkfDosyaIndiriliyor === 'satinAlma'
                                  ? t('formOnay.fkfSofIndiriliyor')
                                  : amirYetkisi
                                    ? t('formOnay.fkfSofYoneticiIndirDugme')
                                    : t('formOnay.fkfSofIndirDugme')}
                              </button>
                            </div>
                          </div>
                        ) : (
                          amirYetkisi && (
                            <p className="soluk fkf-sof-durum-metin">{t('formOnay.fkfSofYoneticiBekliyor')}</p>
                          )
                        )}

                        {satinAlmaYetkisi && (
                          <div className="fkf-sof-yukleme">
                            <input
                              ref={satinAlmaInputRef}
                              type="file"
                              accept=".xlsx,.pdf"
                              className="fkf-sof-dosya-input"
                              aria-label={t('formOnay.fkfSofDosyaSec')}
                              onChange={(e) => setSatinAlmaDosya(e.target.files?.[0] ?? null)}
                              disabled={fkfYukleniyor}
                            />
                            {satinAlmaDosya && (
                              <span className="soluk fkf-sof-dosya-meta">
                                {t('formOnay.fkfSofSeciliDosya', { ad: satinAlmaDosya.name })}
                              </span>
                            )}
                            {fkfSofDurumu.durum === 'ONAYLANDI' && (
                              <p className="fkf-sof-uyari">{t('formOnay.fkfSofSifirlamaUyari')}</p>
                            )}
                            <div className="fkf-sof-aksiyonlar">
                              <button
                                type="button"
                                className="dugme kucuk"
                                onClick={() => void fkfSofGonderIslem()}
                                disabled={fkfYukleniyor || !satinAlmaDosya}
                              >
                                {fkfYukleniyor
                                  ? t('formOnay.fkfSofYukleniyor')
                                  : fkfSofDurumu.gonderilenDosyaAdi
                                    ? t('formOnay.fkfSofYenisiniGonder')
                                    : t('formOnay.fkfSofGonderDugme')}
                              </button>
                            </div>
                          </div>
                        )}
                      </div>

                      <div className={`fkf-sof-adim${fkfSofDurumu.onayliDosyaAdi ? ' tamam' : fkfSofDurumu.durum === 'YONETICIDE' ? ' bekliyor' : ''}`}>
                        <div className="fkf-sof-adim-ust">
                          <strong>{t('formOnay.fkfSofAdim2Baslik')}</strong>
                          {fkfSofDurumu.onayliDosyaAdi && (
                            <span className="fkf-sof-rozet onaylandi">
                              {amirYetkisi
                                ? t('formOnay.fkfSofOnayliYuklendiRozet')
                                : t('formOnay.fkfSofOnayliHazirRozet')}
                            </span>
                          )}
                        </div>

                        {fkfSofDurumu.onayliDosyaAdi ? (
                          <div className="fkf-sof-dosya-kutu">
                            <span className="fkf-sof-dosya-adi">{fkfSofDurumu.onayliDosyaAdi}</span>
                            <span className="soluk fkf-sof-dosya-meta">
                              {fkfSofDurumu.onaylayanAd ? t('formOnay.fkfSofOnaylayanBilgi', { ad: fkfSofDurumu.onaylayanAd }) : ''}
                              {fkfSofDurumu.onaylayanAd && fkfSofDurumu.onayTarihi ? ' • ' : ''}
                              {tarihBicimle(fkfSofDurumu.onayTarihi, dil) ?? ''}
                            </span>
                            <div className="fkf-sof-aksiyonlar">
                              <button
                                type="button"
                                className={satinAlmaYetkisi ? 'dugme kucuk' : 'dugme kucuk ikincil'}
                                onClick={() => void fkfSofBelgeIndirIslem('yonetici')}
                                disabled={fkfDosyaIndiriliyor === 'yonetici'}
                              >
                                {fkfDosyaIndiriliyor === 'yonetici'
                                  ? t('formOnay.fkfSofIndiriliyor')
                                  : satinAlmaYetkisi
                                    ? t('formOnay.fkfSofOnayliIndirDugme')
                                    : t('formOnay.fkfSofIndirDugme')}
                              </button>
                            </div>
                          </div>
                        ) : (
                          satinAlmaYetkisi && (
                            <p className="soluk fkf-sof-durum-metin">
                              {fkfSofDurumu.durum === 'YONETICIDE'
                                ? t('formOnay.fkfSofAdim2YoneticiBekleniyor')
                                : t('formOnay.fkfSofAdim2SatinAlmaOnce')}
                            </p>
                          )
                        )}

                        {amirYetkisi && (
                          fkfSofDurumu.gonderilenDosyaAdi ? (
                            <div className="fkf-sof-yukleme">
                              <input
                                ref={yoneticiInputRef}
                                type="file"
                                accept=".xlsx,.pdf"
                                className="fkf-sof-dosya-input"
                                aria-label={t('formOnay.fkfSofDosyaSec')}
                                onChange={(e) => setYoneticiDosya(e.target.files?.[0] ?? null)}
                                disabled={fkfYukleniyor}
                              />
                              {yoneticiDosya && (
                                <span className="soluk fkf-sof-dosya-meta">
                                  {t('formOnay.fkfSofSeciliDosya', { ad: yoneticiDosya.name })}
                                </span>
                              )}
                              <div className="fkf-sof-aksiyonlar">
                                <button
                                  type="button"
                                  className="dugme kucuk"
                                  onClick={() => void fkfSofYoneticiYukleIslem()}
                                  disabled={fkfYukleniyor || !yoneticiDosya}
                                >
                                  {fkfYukleniyor
                                    ? t('formOnay.fkfSofYukleniyor')
                                    : fkfSofDurumu.onayliDosyaAdi
                                      ? t('formOnay.fkfSofGuncelleDugme')
                                      : t('formOnay.fkfSofOnayliYukleDugme')}
                                </button>
                              </div>
                            </div>
                          ) : (
                            <p className="soluk fkf-sof-durum-metin">{t('formOnay.fkfSofAdim2OnceGonder')}</p>
                          )
                        )}
                      </div>
                    </div>
                  </section>
                )}

                {detayYukleniyor && <p className="soluk">{t('liste.yukleniyor')}</p>}

                {!detayYukleniyor && yazismalar.length > 0 && (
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

                {!detayYukleniyor && (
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
                )}

                {kullanici?.rol === 'SATIN_ALMA' && (
                  <p className="soluk">{t('formOnay.yuklemeIpucu')}</p>
                )}
              </>
            )}
          </section>
        </div>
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
