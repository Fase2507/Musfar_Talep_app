import { useCallback, useEffect, useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link, useNavigate } from 'react-router-dom';
import { useKimlik } from '../auth';
import {
  amirOnay,
  ApiHatasi,
  kuyrukListele,
  pazarArastirmaBaslat,
  satinalmaFormuIndir,
  satinalmaFormuOlustur,
  talepTedarikcileri,
  tedarikciFormlariGetir,
  teklifKaydet,
} from '../api';
import { DurumEtiketi } from '../components/DurumEtiketi';
import { TedarikciSecimModal } from '../components/TedarikciSecimModal';
import { TedarikciFormGonderimModal } from '../components/TedarikciFormGonderimModal';
import { TedarikciFormuIndirmeModal } from '../components/TedarikciFormuIndirmeModal';
import { hataMetni } from '../hata';
import { tarihBicimle, tutarBicimle } from '../types';
import { SATIN_ALMA_FORMU_DURUM_KODLARI } from '../types';
import type { Talep, TedarikciFormYazisma, TedarikciSecim } from '../types';

interface TeklifFormu {
  fiyat: string;
  teslimSuresi: string;
  not: string;
}

const BOS_TEKLIF: TeklifFormu = { fiyat: '', teslimSuresi: '', not: '' };

function teklifFormlariOlustur(secimler: TedarikciSecim[]): Record<number, TeklifFormu> {
  return Object.fromEntries(
    secimler.map((secim) => [
      secim.id,
      {
        fiyat: secim.teklifFiyati != null ? String(secim.teklifFiyati) : '',
        teslimSuresi: secim.teslimSuresi ?? '',
        not: secim.teklifNotu ?? '',
      },
    ]),
  );
}

function enDusukTeklif(secimler: TedarikciSecim[]): number | null {
  const fiyatlar = secimler
    .map((secim) => secim.teklifFiyati)
    .filter((fiyat): fiyat is number => fiyat != null);
  return fiyatlar.length > 0 ? Math.min(...fiyatlar) : null;
}

export function SatinAlmaPazarArastirma() {
  const { t, i18n } = useTranslation();
  const { kullanici } = useKimlik();
  const navigate = useNavigate();
  const dil = i18n.resolvedLanguage ?? i18n.language;

  const yetkili =
    kullanici?.rol === 'ADMIN' || kullanici?.rol === 'SATIN_ALMA';
  const birimAmiri = kullanici?.rol === 'BIRIM_AMIRI';

  const [yukleniyor, setYukleniyor] = useState(true);
  const [hata, setHata] = useState<unknown>(null);
  const [oturumSonaErdi, setOturumSonaErdi] = useState(false);
  const [durumSecim, setDurumSecim] = useState('');
  const [birimSecim, setBirimSecim] = useState('');
  const [arama, setArama] = useState('');
  const [siralama, setSiralama] = useState<'yeni' | 'eski'>('yeni');
  const [talepler, setTalepler] = useState<Talep[]>([]);
  const [bildirim, setBildirim] = useState<string | null>(null);

  const [islemde, setIslemde] = useState<number | null>(null);
  const [onayDialog, setOnayDialog] = useState<{ talep: Talep; onay: boolean } | null>(null);
  const [onayYazismalar, setOnayYazismalar] = useState<TedarikciFormYazisma[]>([]);
  const [onayGerekce, setOnayGerekce] = useState('');

  const [secimTalepId, setSecimTalepId] = useState<number | null>(null);
  const [tedarikciAdlari, setTedarikciAdlari] = useState<Record<number, string>>({});
  const [tedarikciYuklenen, setTedarikciYuklenen] = useState<Set<number>>(new Set());
  const [formGonderimTalep, setFormGonderimTalep] = useState<Talep | null>(null);

  const [teklifTalep, setTeklifTalep] = useState<Talep | null>(null);
  const [teklifTedarikcileri, setTeklifTedarikcileri] = useState<TedarikciSecim[]>([]);
  const [teklifFormlari, setTeklifFormlari] = useState<Record<number, TeklifFormu>>({});
  const [teklifKaydedilen, setTeklifKaydedilen] = useState<number | null>(null);

  const [pdfDialog, setPdfDialog] = useState<{
    talep: Talep;
    tedarikciler: TedarikciSecim[];
    seciliId: number | null;
  } | null>(null);
  const [pdfIndiriliyor, setPdfIndiriliyor] = useState(false);

  const yukle = useCallback(async () => {
    if (!yetkili && !birimAmiri) {
      setYukleniyor(false);
      return;
    }
    setYukleniyor(true);
    setHata(null);
    setOturumSonaErdi(false);
    try {
      const liste = await kuyrukListele({
        durum: durumSecim || undefined,
        birim: birimSecim || undefined,
        arama: arama.trim() || undefined,
      });
      const filtreli = birimAmiri
        ? liste.filter((t) => t.birim === kullanici?.birim)
        : liste;
      setTalepler(filtreli);

      const bekleyen = filtreli.filter(
        (t) => t.satinAlmaFormuDurumu != null
          && t.satinAlmaFormuDurumu !== 'BEKLIYOR'
          && !tedarikciYuklenen.has(t.id),
      );
      if (bekleyen.length > 0) {
        const adlar = { ...tedarikciAdlari };
        const yeniler = new Set(tedarikciYuklenen);
        await Promise.all(
          bekleyen.map(async (talep) => {
            try {
              const secimler = await talepTedarikcileri(talep.id);
              adlar[talep.id] = secimler.map((s) => s.ad).join(', ');
            } catch {
              adlar[talep.id] = '-';
            }
            yeniler.add(talep.id);
          }),
        );
        setTedarikciAdlari(adlar);
        setTedarikciYuklenen(yeniler);
      }
    } catch (e) {
      if (e instanceof ApiHatasi && e.durumKodu === 401) {
        setOturumSonaErdi(true);
      }
      setHata(e);
    } finally {
      setYukleniyor(false);
    }
  }, [durumSecim, birimSecim, arama, yetkili, birimAmiri, kullanici?.birim, tedarikciYuklenen]);

  useEffect(() => {
    const oturumSonaErdiDinle = () => {
      setOturumSonaErdi(true);
      setYukleniyor(false);
    };
    window.addEventListener('musfar:oturum-suresi-doldu', oturumSonaErdiDinle);
    return () => window.removeEventListener('musfar:oturum-suresi-doldu', oturumSonaErdiDinle);
  }, []);

  useEffect(() => {
    if (!kullanici) {
      return;
    }
    yukle();
  }, [kullanici, yukle]);

  const siraliTalepler = useMemo(() => {
    const zamanAl = (talep: Talep): number | null => {
      if (!talep.createdAt) {
        return null;
      }
      const zaman = new Date(talep.createdAt).getTime();
      return Number.isNaN(zaman) ? null : zaman;
    };
    const idKarsilastir = (a: Talep, b: Talep) =>
      (siralama === 'yeni' ? b.id - a.id : a.id - b.id);
    const yon = siralama === 'yeni' ? -1 : 1;
    return [...talepler].sort((a, b) => {
      const aZaman = zamanAl(a);
      const bZaman = zamanAl(b);
      if (aZaman === null && bZaman === null) {
        return idKarsilastir(a, b);
      }
      if (aZaman === null) {
        return 1;
      }
      if (bZaman === null) {
        return -1;
      }
      if (aZaman !== bZaman) {
        return (aZaman - bZaman) * yon;
      }
      return idKarsilastir(a, b);
    });
  }, [talepler, siralama]);

  const birimler = [...new Set(talepler.map((talep) => talep.birim))].sort();

  const teklifDurumu = (talep: Talep): string => {
    const d = talep.satinAlmaFormuDurumu;
    if (!d) {
      return t('satinAlmaFormuDurumu.BEKLIYOR');
    }
    return t(`satinAlmaFormuDurumu.${d}`, { defaultValue: d });
  };

  const baslatPazarArastirmasi = (talep: Talep) => {
    setSecimTalepId(talep.id);
    setHata(null);
  };

  const onTedarikcilerSecili = async (idler: number[]) => {
    if (!secimTalepId) {
      return;
    }
    setIslemde(secimTalepId);
    setHata(null);
    try {
      await pazarArastirmaBaslat(secimTalepId, {
        tedarikciIdList: idler,
      });
      setBildirim(t('satinAlmaPazarArastirma.baslatildi'));
      setSecimTalepId(null);
      yukle();
    } catch (e) {
      setSecimTalepId(null);
      setHata(e);
    } finally {
      setIslemde(null);
    }
  };

  const kaydetTeklif = async (talep: Talep) => {
    setTeklifTalep(talep);
    setTeklifTedarikcileri([]);
    setTeklifFormlari({});
    setIslemde(talep.id);
    setHata(null);
    try {
      const secimler = await talepTedarikcileri(talep.id);
      setTeklifTedarikcileri(secimler);
      setTeklifFormlari(teklifFormlariOlustur(secimler));
    } catch (e) {
      setTeklifTalep(null);
      setHata(e);
    } finally {
      setIslemde(null);
    }
  };

  const teklifAlaniGuncelle = (tedarikciId: number, alan: keyof TeklifFormu, deger: string) => {
    setTeklifFormlari((mevcut) => ({
      ...mevcut,
      [tedarikciId]: { ...(mevcut[tedarikciId] ?? BOS_TEKLIF), [alan]: deger },
    }));
  };

  const teklifKaydetIslem = async (tedarikciId: number) => {
    if (!teklifTalep) {
      return;
    }
    const form = teklifFormlari[tedarikciId] ?? BOS_TEKLIF;
    const fiyat = Number(form.fiyat);
    if (!fiyat || fiyat <= 0) {
      setHata(t('satinAlmaPazarArastirma.hataFiyat'));
      return;
    }
    setTeklifKaydedilen(tedarikciId);
    setHata(null);
    try {
      await teklifKaydet(teklifTalep.id, {
        tedarikciId,
        fiyat,
        teslimSuresi: form.teslimSuresi.trim(),
        not: form.not.trim(),
      });
      const guncel = await talepTedarikcileri(teklifTalep.id);
      const kaydedilen = guncel.find((secim) => secim.id === tedarikciId);
      setTeklifTedarikcileri(guncel);
      setTeklifFormlari((mevcut) => {
        const sonraki = { ...mevcut };
        if (kaydedilen) {
          sonraki[tedarikciId] = {
            fiyat: kaydedilen.teklifFiyati != null ? String(kaydedilen.teklifFiyati) : form.fiyat,
            teslimSuresi: kaydedilen.teslimSuresi ?? form.teslimSuresi,
            not: kaydedilen.teklifNotu ?? form.not,
          };
        }
        return sonraki;
      });
      setBildirim(t('satinAlmaPazarArastirma.teklifKaydedildi'));
      yukle();
    } catch (e) {
      setHata(e);
    } finally {
      setTeklifKaydedilen(null);
    }
  };

  const formuOlustur = async (talep: Talep) => {
    setIslemde(talep.id);
    setHata(null);
    try {
      await satinalmaFormuOlustur(talep.id);
      setBildirim(t('satinAlmaPazarArastirma.formOlusturuldu'));
      yukle();
    } catch (e) {
      setHata(e);
    } finally {
      setIslemde(null);
    }
  };

  const onayIste = (talep: Talep, onay: boolean) => {
    setOnayDialog({ talep, onay });
    setOnayGerekce('');
    setOnayYazismalar([]);
    tedarikciFormlariGetir(talep.id)
      .then((y) => setOnayYazismalar(y))
      .catch(() => setOnayYazismalar([]));
  };

  const amirOnayIslem = async () => {
    if (!onayDialog) {
      return;
    }
    if (!onayDialog.onay && onayGerekce.trim().length < 5) {
      setHata(t('satinAlmaPazarArastirma.hataGerekceKisa'));
      return;
    }
    setIslemde(onayDialog.talep.id);
    setHata(null);
    try {
      await amirOnay(onayDialog.talep.id, {
        onay: onayDialog.onay,
        gerekce: onayGerekce.trim(),
      });
      setBildirim(
        onayDialog.onay
          ? t('satinAlmaPazarArastirma.amirOnaylandi')
          : t('satinAlmaPazarArastirma.amirReddedildi'),
      );
      setOnayDialog(null);
      setTalepler((mevcut) =>
        mevcut.map((t) =>
          t.id === onayDialog.talep.id
            ? { ...t, satinAlmaFormuDurumu: onayDialog.onay ? 'ONAYLANDI' : 'REDDEDILDI' }
            : t,
        ),
      );
      yukle();
    } catch (e) {
      setOnayDialog(null);
      setHata(e);
    } finally {
      setIslemde(null);
    }
  };

  const pdfIndir = async (talep: Talep, tedarikciId: number) => {
    setHata(null);
    setBildirim(null);
    setPdfIndiriliyor(true);
    try {
      await satinalmaFormuIndir(talep.id, tedarikciId);
      setPdfDialog(null);
      setBildirim(t('satinAlmaPazarArastirma.pdfIndirildi'));
    } catch (e) {
      if (e && typeof e === 'object' && 'kod' in e) {
        setHata(e);
      } else {
        setHata('satinAlmaPazarArastirma.pdfIndirmeHatasi');
      }
    } finally {
      setPdfIndiriliyor(false);
    }
  };

  const indirPdf = async (talep: Talep) => {
    setHata(null);
    setBildirim(null);
    setIslemde(talep.id);
    try {
      const secimler = await talepTedarikcileri(talep.id);
      if (secimler.length === 0) {
        setHata(t('satinAlmaPazarArastirma.pdfTedarikciYok'));
        return;
      }
      if (secimler.length === 1) {
        await pdfIndir(talep, secimler[0].id);
        return;
      }
      setPdfDialog({ talep, tedarikciler: secimler, seciliId: null });
    } catch (e) {
      if (e && typeof e === 'object' && 'kod' in e) {
        setHata(e);
      } else {
        setHata('satinAlmaPazarArastirma.pdfIndirmeHatasi');
      }
    } finally {
      setIslemde(null);
    }
  };

  const eylemGorunur = (talep: Talep, eylem: string): boolean => {
    const d = talep.satinAlmaFormuDurumu;
    const anaDurum = talep.durum;
    switch (eylem) {
      case 'baslat':
        return anaDurum === 'ONAYLANDI' && (d == null || d === 'BEKLIYOR');
      case 'teklif':
        return d != null && d !== 'BEKLIYOR';
      case 'form':
        return d === 'TEKLIF_ALINDI';
      case 'mailGonder':
        return d === 'TEKLIF_GONDERILDI'
          || d === 'TEKLIF_ALINDI'
          || d === 'AMIR_ONAYI_BEKLIYOR'
          || d === 'ONAYLANDI'
          || d === 'REDDEDILDI';
      case 'amir':
        return d === 'AMIR_ONAYI_BEKLIYOR';
      case 'pdf':
        return d === 'ONAYLANDI';
      default:
        return false;
    }
  };

  if (!kullanici) {
    return null;
  }

  if (!yetkili && !birimAmiri) {
    return (
      <div className="sayfa">
        <div className="uyari uyari-hata">
          {t('satinAlmaPazarArastirma.yetkisiz')}
        </div>
      </div>
    );
  }

  const birimAmiriUyarisi = birimAmiri && !yetkili;
  const teklifDusukFiyat = enDusukTeklif(teklifTedarikcileri);

  return (
    <div className="sayfa">
      <div className="sayfa-baslik">
        <div>
          <h1>{t('satinAlmaPazarArastirma.baslik')}</h1>
          <p className="soluk">{t('satinAlmaPazarArastirma.altBaslik')}</p>
        </div>
      </div>

      {bildirim && <div className="uyari uyari-basari">{bildirim}</div>}
      {hata !== null && <div className="uyari uyari-hata">{hataMetni(hata, t)}</div>}
      {oturumSonaErdi && (
        <div className="uyari uyari-hata">{t('satinAlmaPazarArastirma.oturumSonaErdi')}</div>
      )}
      {birimAmiriUyarisi && (
        <div className="uyari uyari-bilgi">
          {t('satinAlmaPazarArastirma.birimAmiriUyari')}
        </div>
      )}

      <div className="filtreler">
        <input
          type="search"
          value={arama}
          onChange={(e) => setArama(e.target.value)}
          placeholder={t('satinAlmaPazarArastirma.aramaPlaceholder')}
          aria-label={t('satinAlmaPazarArastirma.aramaPlaceholder')}
        />
        <select value={durumSecim} onChange={(e) => setDurumSecim(e.target.value)} aria-label="Durum">
          <option value="">{t('liste.tumDurumlar')}</option>
          {SATIN_ALMA_FORMU_DURUM_KODLARI.map((d) => (
            <option key={d} value={d}>
              {t(`satinAlmaFormuDurumu.${d}`, { defaultValue: d })}
            </option>
          ))}
        </select>
        <select value={birimSecim} onChange={(e) => setBirimSecim(e.target.value)} aria-label="Birim">
          <option value="">{t('satinAlma.tumBirimler')}</option>
          {birimler.map((b) => (
            <option key={b} value={b}>{b}</option>
          ))}
        </select>
        <select
          value={siralama}
          onChange={(e) => setSiralama(e.target.value as 'yeni' | 'eski')}
          aria-label={t('satinAlmaPazarArastirma.siralamaAria')}
        >
          <option value="yeni">{t('satinAlmaPazarArastirma.siralamaYeni')}</option>
          <option value="eski">{t('satinAlmaPazarArastirma.siralamaEski')}</option>
        </select>
      </div>

      <p className="sonuc-sayisi">
        {yukleniyor ? t('liste.yukleniyor') : t('liste.sonuc', { count: talepler.length })}
      </p>

      {!yukleniyor && hata === null && talepler.length === 0 && (
        <div className="bos-durum">
          <h2>{t('satinAlmaPazarArastirma.bos')}</h2>
          <p>{t('satinAlmaPazarArastirma.bosMetin')}</p>
        </div>
      )}

      <div className="tablo-sarmal">
        <table className="kuyruk-tablo">
          <thead>
            <tr>
              <th>{t('satinAlmaPazarArastirma.tabloTalep')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloBirim')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloKategori')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloTutar')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloDurum')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloTeklifDurumu')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloTedarikciler')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloTarih')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloIslem')}</th>
            </tr>
          </thead>
          <tbody>
            {siraliTalepler.map((talep) => (
              <tr key={talep.id}>
                <td>
                  <Link to={`/talep/${talep.id}`} className="talep-baslik">
                    {talep.baslik}
                  </Link>
                </td>
                <td>{talep.birim}</td>
                <td>{t(`kategori.${talep.kategori}`, { defaultValue: talep.kategori })}</td>
                <td>
                  {tutarBicimle(talep.tutarTahmini, dil) ?? '-'}
                  {talep.miktar != null && (
                    <span className="soluk satir-miktar">
                      {' • '}{t('satinAlmaPazarArastirma.adetKisa', { miktar: talep.miktar })}
                    </span>
                  )}
                </td>
                <td>
                  <DurumEtiketi durum={talep.durum} />
                </td>
                <td>{teklifDurumu(talep)}</td>
                <td>
                  {talep.satinAlmaFormuDurumu == null || talep.satinAlmaFormuDurumu === 'BEKLIYOR'
                    ? '-'
                    : (tedarikciAdlari[talep.id] ?? '-')}
                </td>
                <td>{tarihBicimle(talep.createdAt, dil)}</td>
                <td>
                  <div className="eylem-gruplu">
                    {eylemGorunur(talep, 'baslat') && yetkili && (
                      <button
                        type="button"
                        className="dugme kucuk"
                        onClick={() => baslatPazarArastirmasi(talep)}
                        disabled={yukleniyor || islemde !== null}
                      >
                        {t('satinAlmaPazarArastirma.baslat')}
                      </button>
                    )}
                    {eylemGorunur(talep, 'teklif') && yetkili && (
                      <button
                        type="button"
                        className="dugme kucuk ikincil"
                        onClick={() => kaydetTeklif(talep)}
                        disabled={yukleniyor || islemde !== null}
                      >
                        {t('satinAlmaPazarArastirma.teklifKaydet')}
                      </button>
                    )}
                    {eylemGorunur(talep, 'mailGonder') && yetkili && (
                      <button
                        type="button"
                        className="dugme kucuk"
                        onClick={() => {
                          setHata(null);
                          setFormGonderimTalep(talep);
                        }}
                        disabled={yukleniyor || islemde !== null}
                       >
                          {t('satinAlmaPazarArastirma.teklifVeFormuIlet')}
                       </button>
                    )}
                    {eylemGorunur(talep, 'form') && yetkili && (
                      <button
                        type="button"
                        className="dugme kucuk ikincil"
                        onClick={() => formuOlustur(talep)}
                        disabled={yukleniyor || islemde !== null}
                      >
                        {t('satinAlmaPazarArastirma.formOlustur')}
                      </button>
                    )}
                    {eylemGorunur(talep, 'amir') && kullanici?.rol === 'ADMIN' && (
                      <button
                        type="button"
                        className="dugme kucuk ikincil"
                        onClick={() => onayIste(talep, true)}
                        disabled={yukleniyor || islemde !== null}
                      >
                        {t('satinAlmaPazarArastirma.amirOnay')}
                      </button>
                    )}
                    {eylemGorunur(talep, 'pdf') && yetkili && (
                      <button
                        type="button"
                        className="dugme kucuk ikincil"
                        onClick={() => void indirPdf(talep)}
                        disabled={yukleniyor || islemde !== null || pdfIndiriliyor}
                      >
                        {t('satinAlmaPazarArastirma.pdfIndir')}
                      </button>
                    )}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {secimTalepId != null && (
        <TedarikciSecimModal
          acik
          onKapat={() => setSecimTalepId(null)}
          onSecim={onTedarikcilerSecili}
        />
      )}

      {pdfDialog != null && (
        <TedarikciFormuIndirmeModal
          acik
          talepBaslik={pdfDialog.talep.baslik}
          tedarikciler={pdfDialog.tedarikciler}
          seciliId={pdfDialog.seciliId}
          indiriliyor={pdfIndiriliyor}
          onSecim={(id) => setPdfDialog((once) => (once == null ? once : { ...once, seciliId: id }))}
          onKapat={() => setPdfDialog(null)}
          onIndir={() => {
            if (pdfDialog.seciliId != null) {
              void pdfIndir(pdfDialog.talep, pdfDialog.seciliId);
            }
          }}
        />
      )}

      {formGonderimTalep != null && (
        <TedarikciFormGonderimModal
          talep={formGonderimTalep}
          acik
          onKapat={() => setFormGonderimTalep(null)}
          onUploaded={(talepId) => navigate('/form-onaylar', { state: { talepId } })}
        />
      )}

      {teklifTalep != null && (
        <div className="silme-dialog-arka" onClick={() => setTeklifTalep(null)}>
          <div className="silme-dialog teklif-dialog" onClick={(e) => e.stopPropagation()}>
            <h2>{t('satinAlmaPazarArastirma.teklifFormu')}</h2>
            <p className="soluk">{teklifTalep.baslik}</p>
            {teklifTedarikcileri.length === 0 ? (
              <p className="soluk">{t('liste.yukleniyor')}</p>
            ) : (
              <div className="tablo-sarmal">
                <table className="kuyruk-tablo karsilastirma-tablo teklif-tablo">
                  <thead>
                    <tr>
                      <th>{t('formOnay.tabloTedarikci')}</th>
                      <th>{t('formOnay.tabloTeklifFiyati')}</th>
                      <th>{t('formOnay.tabloTeslimSuresi')}</th>
                      <th>{t('satinAlmaPazarArastirma.not')}</th>
                      <th>{t('formOnay.tabloFormDurumu')}</th>
                      <th>{t('satinAlmaPazarArastirma.tabloIslem')}</th>
                    </tr>
                  </thead>
                  <tbody>
                    {teklifTedarikcileri.map((secim) => {
                      const form = teklifFormlari[secim.id] ?? BOS_TEKLIF;
                      const enUygun = teklifDusukFiyat != null && secim.teklifFiyati === teklifDusukFiyat;
                      return (
                        <tr key={secim.id}>
                          <td>
                            <strong>{secim.ad}</strong>
                            <span className="soluk yazisma-eposta">
                              {secim.ePosta ?? t('formGonderim.ePostaYok')}
                            </span>
                          </td>
                          <td>
                            <input
                              type="number"
                              min="0"
                              step="0.01"
                              className="teklif-girdi"
                              value={form.fiyat}
                              onChange={(e) => teklifAlaniGuncelle(secim.id, 'fiyat', e.target.value)}
                              placeholder={t('satinAlmaPazarArastirma.fiyatPlaceholder')}
                              aria-label={`${secim.ad} ${t('satinAlmaPazarArastirma.fiyat')}`}
                            />
                          </td>
                          <td>
                            <input
                              className="teklif-girdi"
                              value={form.teslimSuresi}
                              onChange={(e) => teklifAlaniGuncelle(secim.id, 'teslimSuresi', e.target.value)}
                              placeholder={t('satinAlmaPazarArastirma.teslimSuresiPlaceholder')}
                              aria-label={`${secim.ad} ${t('satinAlmaPazarArastirma.teslimSuresi')}`}
                            />
                          </td>
                          <td>
                            <input
                              className="teklif-girdi"
                              value={form.not}
                              onChange={(e) => teklifAlaniGuncelle(secim.id, 'not', e.target.value)}
                              placeholder={t('satinAlmaPazarArastirma.notPlaceholder')}
                              aria-label={`${secim.ad} ${t('satinAlmaPazarArastirma.not')}`}
                            />
                          </td>
                          <td>
                            {enUygun ? (
                              <span className="en-uygun-rozet">{t('formOnay.enUygunFiyat')}</span>
                            ) : secim.teklifFiyati == null ? (
                              <span className="soluk teklif-bekleniyor">{t('formOnay.teklifBekleniyor')}</span>
                            ) : (
                              <span className="soluk">{t('satinAlmaFormuDurumu.TEKLIF_ALINDI')}</span>
                            )}
                          </td>
                          <td>
                            <button
                              type="button"
                              className="dugme kucuk"
                              onClick={() => teklifKaydetIslem(secim.id)}
                              disabled={teklifKaydedilen !== null}
                            >
                              {teklifKaydedilen === secim.id
                                ? t('satinAlmaPazarArastirma.isleniyor')
                                : t('satinAlmaPazarArastirma.kaydet')}
                            </button>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            )}
            <div className="form-alt" style={{ marginTop: 12 }}>
              <button
                type="button"
                className="dugme ikincil"
                onClick={() => setTeklifTalep(null)}
                disabled={teklifKaydedilen !== null}
              >
                {t('detay.vazgec')}
              </button>
            </div>
          </div>
        </div>
      )}

      {onayDialog != null && (
        <div className="silme-dialog-arka" onClick={() => setOnayDialog(null)}>
          <div className="silme-dialog" onClick={(e) => e.stopPropagation()}>
            <h2>
              {onayDialog.onay
                ? t('satinAlmaPazarArastirma.onayOnay')
                : t('satinAlmaPazarArastirma.onayRed')}
            </h2>
            <div className="uyari uyari-bilgi karar-baglam">
              <strong>{t('satinAlmaPazarArastirma.kararBaglam')}</strong>
              <span>{onayDialog.talep.baslik}</span>
              <span>
                {t('satinAlmaPazarArastirma.tabloTutar')}: {tutarBicimle(onayDialog.talep.tutarTahmini, dil) ?? t('genel.bosDeger')}
                {onayDialog.talep.miktar != null && (
                  <>{' • '}{t('satinAlmaPazarArastirma.adetKisa', { miktar: onayDialog.talep.miktar })}</>
                )}
              </span>
              <span>
                {t('satinAlmaPazarArastirma.tabloTedarikciler')}: {
                  onayYazismalar.length > 0
                    ? onayYazismalar.map((y) => y.tedarikciAdi).join(', ')
                    : (tedarikciAdlari[onayDialog.talep.id] ?? t('genel.bosDeger'))
                }
              </span>
              {onayYazismalar.some((y) => y.formlar.length > 0) && (
                <span>
                  {t('satinAlmaPazarArastirma.gelenFormlar')}: {
                    onayYazismalar
                      .flatMap((y) => (y.formlar[0] ? [`${y.tedarikciAdi}: ${y.formlar[0].dosyaAdi ?? t('formGonderim.dosya')}`] : []))
                      .join(' • ') || t('formOnay.formYok')
                  }
                </span>
              )}
            </div>
            {!onayDialog.onay && (
              <div className="form">
                <div className="alan">
                  <span>{t('detay.redGerekcesiEtiket')}</span>
                  <textarea
                    value={onayGerekce}
                    onChange={(e) => setOnayGerekce(e.target.value)}
                    placeholder={t('detay.redGerekcesiPlaceholder')}
                  />
                </div>
              </div>
            )}
            <div className="form-alt" style={{ marginTop: 12 }}>
              <button
                type="button"
                className="dugme ikincil"
                onClick={() => setOnayDialog(null)}
                disabled={islemde === onayDialog.talep.id}
              >
                {t('detay.vazgec')}
              </button>
              <button
                type="button"
                className={`dugme ${onayDialog.onay ? '' : 'tehlike'}`}
                onClick={amirOnayIslem}
                disabled={islemde === onayDialog.talep.id}
              >
                {islemde === onayDialog.talep.id ? t('satinAlmaPazarArastirma.isleniyor') : onayDialog.onay ? t('detay.onayla') : t('detay.reddet')}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
