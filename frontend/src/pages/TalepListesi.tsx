import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { satinAlmaEsigiGetir, talepleriCopeTasima, talepleriGetir } from '../api';
import { useTalepDegisimSayaci } from '../talepDegisimleri';
import { useKimlik } from '../auth';
import { DurumEtiketi } from '../components/DurumEtiketi';
import { TokyleGorsel } from '../components/TokyleGorsel';
import { hataMetni } from '../hata';
import {
  aciliyetSinifi,
  DURUM_KODLARI,
  KATEGORI_KODLARI,
  tarihBicimle,
  tutarBicimle,
  VARSAYILAN_SATIN_ALMA_ESIGI,
} from '../types';
import type { Talep, TalepFiltresi, TopluCopeTasimaSonucu } from '../types';

type Kapsam = 'varsayilan' | 'tumu';
type ZamanAraligi = '30gun' | 'tumu';

export function TalepListesi() {
  const { t, i18n } = useTranslation();
  const { kullanici } = useKimlik();
  const konum = useLocation();
  const navigate = useNavigate();
  const [basariKodu, setBasariKodu] = useState<string | null>(
    (konum.state as { basari?: string } | null)?.basari ?? null,
  );
  const [basariBaslik, setBasariBaslik] = useState<string | null>(
    (konum.state as { baslik?: string } | null)?.baslik ?? null,
  );
  const degisimSayaci = useTalepDegisimSayaci();
  const dil = i18n.resolvedLanguage ?? i18n.language;
  const [talepler, setTalepler] = useState<Talep[]>([]);
  const [durum, setDurum] = useState('');
  const [kategori, setKategori] = useState('');
  const [arama, setArama] = useState('');
  const [kapsam, setKapsam] = useState<Kapsam>(
    kullanici?.rol === 'CALISAN' || kullanici?.rol === 'BIRIM_AMIRI' ? 'varsayilan' : 'tumu',
  );
  const [siralama, setSiralama] = useState<'yeni' | 'aciliyet' | 'tutar'>('yeni');
  const [zamanAraligi, setZamanAraligi] = useState<ZamanAraligi>('30gun');
  const [aciliyet, setAciliyet] = useState('');
  const [ikinciOnay, setIkinciOnay] = useState(false);
  const [esik, setEsik] = useState(VARSAYILAN_SATIN_ALMA_ESIGI);
  const [yukleniyor, setYukleniyor] = useState(true);
  const [hata, setHata] = useState<unknown>(null);
  const [seciliIdler, setSeciliIdler] = useState<Set<number>>(new Set());
  const [yenilemeSayaci, setYenilemeSayaci] = useState(0);
  const [copOnayAcik, setCopOnayAcik] = useState(false);
  const [copIslemde, setCopIslemde] = useState(false);
  const [tasimaSonucu, setTasimaSonucu] = useState<TopluCopeTasimaSonucu | null>(null);
  const [tasimaHatasi, setTasimaHatasi] = useState<unknown>(null);

  useEffect(() => {
    satinAlmaEsigiGetir()
      .then((sonuc) => setEsik(sonuc.deger))
      .catch(() => setEsik(VARSAYILAN_SATIN_ALMA_ESIGI));
  }, []);

  useEffect(() => {
    const gelenDurum = konum.state as { basari?: string; baslik?: string } | null;
    if (gelenDurum?.basari) {
      setBasariKodu(gelenDurum.basari);
    }
    if (gelenDurum?.baslik) {
      setBasariBaslik(gelenDurum.baslik);
    }
    if (konum.state) {
      navigate(konum.pathname + konum.search, { replace: true, state: null });
    }
  }, [konum, navigate]);

  useEffect(() => {
    if (!kullanici) {
      return;
    }
    let iptal = false;
    const zamanlayici = setTimeout(async () => {
      setYukleniyor(true);
      setHata(null);
      try {
        const temelFiltre: TalepFiltresi = { kategori, arama };
        if (kapsam === 'varsayilan') {
          if (kullanici.rol === 'CALISAN') {
            temelFiltre.talepEdenId = kullanici.id;
          }
          if (kullanici.rol === 'BIRIM_AMIRI') {
            temelFiltre.birim = kullanici.birim;
          }
        }
        const durumlar =
          kapsam === 'varsayilan' && kullanici.rol === 'BIRIM_AMIRI' && !durum
            ? ['YENI', 'ONAY_BEKLIYOR']
            : [durum];
        const gruplar = await Promise.all(
          durumlar.map((seciliDurum) =>
            talepleriGetir(seciliDurum ? { ...temelFiltre, durum: seciliDurum } : temelFiltre),
          ),
        );
        const birlesik = new Map<number, Talep>();
        gruplar.flat().forEach((talep) => birlesik.set(talep.id, talep));
        let sonuc = [...birlesik.values()];
        if (aciliyet) {
          sonuc = sonuc.filter((t) => t.aciliyet === aciliyet);
        }
        if (ikinciOnay) {
          sonuc = sonuc.filter((t) => (t.tutarTahmini ?? 0) >= esik);
        }
        if (zamanAraligi === '30gun') {
          const sinir = Date.now() - 30 * 24 * 60 * 60 * 1000;
          sonuc = sonuc.filter((t) => new Date(t.createdAt).getTime() >= sinir);
        }
        sonuc = sonuc.sort((a, b) => {
          if (siralama === 'aciliyet') {
            const siralamaAciliyet = (t: Talep) =>
              t.aciliyet === 'YUKSEK' ? 3 : t.aciliyet === 'ORTA' ? 2 : 1;
            return siralamaAciliyet(b) - siralamaAciliyet(a) || b.id - a.id;
          }
          if (siralama === 'tutar') {
            return (b.tutarTahmini ?? 0) - (a.tutarTahmini ?? 0) || b.id - a.id;
          }
          return b.createdAt.localeCompare(a.createdAt) || b.id - a.id;
        });
        if (!iptal) {
          setTalepler(sonuc);
        }
      } catch (e) {
        if (!iptal) {
          setHata(e);
        }
      } finally {
        if (!iptal) {
          setYukleniyor(false);
        }
      }
    }, 250);

    return () => {
      iptal = true;
      clearTimeout(zamanlayici);
    };
  }, [durum, kategori, arama, kapsam, kullanici, siralama, zamanAraligi, aciliyet, ikinciOnay, esik, degisimSayaci, yenilemeSayaci]);

  useEffect(() => {
    setSeciliIdler(new Set());
    setTasimaSonucu(null);
    setTasimaHatasi(null);
  }, [durum, kategori, arama, kapsam, aciliyet, ikinciOnay, zamanAraligi, siralama, esik, degisimSayaci]);

  function tasinabilirMi(talep: Talep): boolean {
    if (talep.durum !== 'YENI') {
      return false;
    }
    if (!kullanici) {
      return false;
    }
    if (kullanici.rol === 'ADMIN' || kullanici.rol === 'SATIN_ALMA') {
      return true;
    }
    return talep.talepEdenId === kullanici.id;
  }

  function tasimaNedeni(talep: Talep): string | null {
    if (!kullanici) {
      return t('liste.tasimaNedenYetki');
    }
    if (kullanici.rol === 'ADMIN' || kullanici.rol === 'SATIN_ALMA') {
      return null;
    }
    if (talep.durum !== 'YENI') {
      if (talep.durum === 'REDDEDILDI') {
        return t('liste.tasimaNedenReddedildi');
      }
      if (talep.durum === 'SATIN_ALINDI' || talep.durum === 'TESLIM_EDILDI') {
        return t('liste.tasimaNedenTamamlandi');
      }
      return t('liste.tasimaNedenDurum');
    }
    if (talep.talepEdenId !== kullanici.id) {
      return t('liste.tasimaNedenYetki');
    }
    return null;
  }

  const tasinabilirTalepler = talepler.filter(tasinabilirMi);
  const seciliTalepler = talepler.filter((talep) => seciliIdler.has(talep.id));
  const tumSecili =
    tasinabilirTalepler.length > 0 &&
    tasinabilirTalepler.every((talep) => seciliIdler.has(talep.id));

  function secimDegistir(talep: Talep) {
    if (!tasinabilirMi(talep)) {
      return;
    }
    setSeciliIdler((onceki) => {
      const yeni = new Set(onceki);
      if (yeni.has(talep.id)) {
        yeni.delete(talep.id);
      } else {
        yeni.add(talep.id);
      }
      return yeni;
    });
  }

  function tumunuDegistir() {
    setSeciliIdler((onceki) => {
      if (tumSecili) {
        const yeni = new Set(onceki);
        tasinabilirTalepler.forEach((talep) => yeni.delete(talep.id));
        return yeni;
      }
      const yeni = new Set(onceki);
      tasinabilirTalepler.forEach((talep) => yeni.add(talep.id));
      return yeni;
    });
  }

  async function secilenleriTasima() {
    if (copIslemde || seciliTalepler.length === 0) {
      return;
    }
    setCopIslemde(true);
    setTasimaHatasi(null);
    setTasimaSonucu(null);
    try {
      const sonuc = await talepleriCopeTasima(seciliTalepler.map((talep) => talep.id));
      setTasimaSonucu(sonuc);
      setCopOnayAcik(false);
      if (sonuc.tasinan === 0) {
        setSeciliIdler(new Set(seciliTalepler.map((talep) => talep.id)));
      } else {
        const tasinamayanIdler = new Set(sonuc.atlananlar.map((atlanan) => atlanan.id));
        setSeciliIdler(new Set(seciliTalepler.filter((talep) => tasinamayanIdler.has(talep.id)).map((talep) => talep.id)));
      }
      setYenilemeSayaci((onceki) => onceki + 1);
    } catch (e) {
      setTasimaHatasi(e);
      setCopOnayAcik(false);
    } finally {
      setCopIslemde(false);
    }
  }

  const varsayilanKapsamEtiketi =
    kullanici?.rol === 'CALISAN' ? t('liste.kendiTaleplerim') : t('liste.birimim');
  const yeniTalepGorunur = true;
  const kapsamSecilebilir = kullanici?.rol === 'CALISAN' || kullanici?.rol === 'BIRIM_AMIRI';

  return (
    <div className="sayfa">
      <div className="sayfa-baslik">
        <div>
          <h1>{t('liste.baslik')}</h1>
          <p className="soluk">{t('liste.altBaslik')}</p>
        </div>
        {yeniTalepGorunur && (
          <Link to="/yeni" className="dugme">
            {t('liste.yeniTalep')}
          </Link>
        )}
      </div>

      <div className="filtreler">
        <input
          type="search"
          value={arama}
          onChange={(e) => setArama(e.target.value)}
          placeholder={t('liste.aramaPlaceholder')}
          aria-label={t('liste.aramaAria')}
        />
        <select value={durum} onChange={(e) => setDurum(e.target.value)} aria-label={t('liste.durumAria')}>
          <option value="">{t('liste.tumDurumlar')}</option>
          {DURUM_KODLARI.map((d) => (
            <option key={d} value={d}>
              {t(`durum.${d}`)}
            </option>
          ))}
        </select>
        <select
          value={kategori}
          onChange={(e) => setKategori(e.target.value)}
          aria-label={t('liste.kategoriAria')}
        >
          <option value="">{t('liste.tumKategoriler')}</option>
          {KATEGORI_KODLARI.map((k) => (
            <option key={k} value={k}>
              {t(`kategori.${k}`)}
            </option>
          ))}
        </select>
        <select
          value={aciliyet}
          onChange={(e) => setAciliyet(e.target.value)}
          aria-label={t('liste.aciliyetAria')}
        >
          <option value="">{t('liste.tumAciliyetler')}</option>
          {['DUSUK', 'ORTA', 'YUKSEK'].map((a) => (
            <option key={a} value={a}>
              {t(`aciliyet.${a}`)}
            </option>
          ))}
        </select>
        <select
          value={zamanAraligi}
          onChange={(e) => setZamanAraligi(e.target.value as ZamanAraligi)}
          aria-label={t('liste.zamanAria')}
        >
          <option value="30gun">{t('liste.zaman30gun')}</option>
          <option value="tumu">{t('liste.zamanTumu')}</option>
        </select>
        <select
          value={siralama}
          onChange={(e) => setSiralama(e.target.value as 'yeni' | 'aciliyet' | 'tutar')}
          aria-label={t('liste.siralamaAria')}
        >
          <option value="yeni">{t('liste.siralamaYeni')}</option>
          <option value="aciliyet">{t('liste.siralamaAciliyet')}</option>
          <option value="tutar">{t('liste.siralamaTutar')}</option>
        </select>
        {kullanici?.rol !== 'CALISAN' && (
          <button
            type="button"
            className={`dugme kucuk ${ikinciOnay ? '' : 'ikincil'}`}
            onClick={() => setIkinciOnay((v) => !v)}
            aria-pressed={ikinciOnay}
          >
            {t('liste.ikinciOnayChip', { esik: tutarBicimle(esik, dil) ?? '' })}
          </button>
        )}
        {kapsamSecilebilir ? (
          <select
            value={kapsam}
            onChange={(e) => setKapsam(e.target.value as Kapsam)}
            aria-label={t('liste.gorunumAria')}
          >
            <option value="varsayilan">{varsayilanKapsamEtiketi}</option>
            <option value="tumu">{t('liste.tumTalepler')}</option>
          </select>
        ) : (
          <select value="tumu" onChange={() => undefined} aria-label={t('liste.gorunumAria')}>
            <option value="tumu">{t('liste.tumTalepler')}</option>
          </select>
        )}
      </div>

      <p className="sonuc-sayisi">
        {yukleniyor ? t('liste.yukleniyor') : t('liste.sonuc', { count: talepler.length })}
      </p>

      <div className="liste-islem-cubugu">
        <label className="secim-etiketi">
          <input
            type="checkbox"
            checked={tumSecili}
            onChange={tumunuDegistir}
            aria-label={t('liste.tumunuSec')}
          />
          {t('liste.tumunuSec')}
        </label>
        <span className="secim-sayisi">{t('liste.seciliSayi', { count: seciliTalepler.length })}</span>
        {seciliTalepler.length > 0 && (
          <button
            type="button"
            className="dugme ikincil"
            disabled={copIslemde}
            onClick={() => setCopOnayAcik(true)}
          >
            {t('liste.secilenleriCopeTasima')}
          </button>
        )}
      </div>

      {tasimaSonucu && (
        <div
          className={`uyari ${
            tasimaSonucu.tasinan === 0 || tasimaSonucu.atlananlar.length > 0
              ? 'uyari-uyari'
              : 'uyari-basari'
          }`}
        >
          <div>
            {tasimaSonucu.tasinan === 0
              ? t('liste.tasimaHicbirsey')
              : t('liste.tasimaBasari', { count: tasimaSonucu.tasinan })}
          </div>
          {tasimaSonucu.atlananlar.length > 0 && (
            <div className="tasima-atlananlar">
              <strong>{t('liste.tasimaAtlanan', { count: tasimaSonucu.atlananlar.length })}</strong>
              <ul>
                {tasimaSonucu.atlananlar.map((atlanan) => (
                  <li key={atlanan.id}>
                    {atlanan.baslik ?? `#${atlanan.id}`}: {atlanan.neden}
                  </li>
                ))}
              </ul>
            </div>
          )}
        </div>
      )}
      {tasimaHatasi !== null && <div className="uyari uyari-hata">{hataMetni(tasimaHatasi, t)}</div>}

      {basariKodu && (
        <div className="uyari uyari-basari">
          {t(basariKodu, basariBaslik ? { baslik: basariBaslik } : undefined)}
        </div>
      )}

      {hata !== null && <div className="uyari uyari-hata">{hataMetni(hata, t)}</div>}

      {!yukleniyor && hata === null && talepler.length === 0 && (
        <div className="bos-durum">
          <h2>{t('liste.bulunamadi')}</h2>
          <p>{t('liste.filtreDegistir')}</p>
          {yeniTalepGorunur && (
            <Link to="/yeni" className="dugme">
              {t('liste.talepOlustur')}
            </Link>
          )}
        </div>
      )}

      <div className="talep-izgara">
        {talepler.map((talep) => {
          const tasinabilir = tasinabilirMi(talep);
          const neden = tasimaNedeni(talep);
          const durumNedeni = !tasinabilir && !!neden && neden !== t('liste.tasimaNedenYetki');
          return (
          <article key={talep.id} className={`talep-kart ${aciliyetSinifi(talep.aciliyet)}`}>
            {tasinabilir || durumNedeni ? (
              <label className="kart-secim">
                {tasinabilir && (
                  <input
                    type="checkbox"
                    checked={seciliIdler.has(talep.id)}
                    onChange={() => secimDegistir(talep)}
                    aria-label={t('liste.talebiSec', { baslik: talep.baslik })}
                  />
                )}
                {durumNedeni && <span className="kart-secim-neden">{neden}</span>}
              </label>
            ) : null}
            <div className="kart-ust">
              <span className={`kategori-etiketi kategori-${talep.kategori.toLowerCase()}`}>
                {t(`kategori.${talep.kategori}`, { defaultValue: talep.kategori })}
              </span>
              {talep.aciliyet && (
                <span className={`aciliyet-rozeti aciliyet-${talep.aciliyet.toLowerCase()}`}>
                  {t('detay.aciliyet')}: {t(`aciliyet.${talep.aciliyet}`, { defaultValue: talep.aciliyet })}
                </span>
              )}
              <DurumEtiketi durum={talep.durum} />
            </div>
            <h2>
              <Link to={`/talep/${talep.id}`}>{talep.baslik}</Link>
            </h2>
            <p className="kart-aciklama">{talep.aciklama}</p>
            {talep.fotoUrl && (
              <TokyleGorsel
                className="kart-foto"
                url={talep.fotoUrl}
                alt={talep.fotoAdi ?? t('liste.fotoAlt')}
              />
            )}
            <div className="kart-alt">
              <span>
                {talep.talepEdenAd} • {talep.birim}
              </span>
              <span>{tarihBicimle(talep.createdAt, dil)}</span>
            </div>
            {talep.tutarTahmini !== null && (
              <div className="kart-tutar">
                {t('liste.tahmini')} {tutarBicimle(talep.tutarTahmini, dil)}
              </div>
            )}
          </article>
          );
        })}
      </div>

      {copOnayAcik && (
        <div
          className="silme-dialog-arka"
          role="presentation"
          onClick={() => {
            if (!copIslemde) {
              setCopOnayAcik(false);
            }
          }}
        >
          <div
            className="silme-dialog"
            role="dialog"
            aria-modal="true"
            aria-labelledby="toplu-cope-dialog-basligi"
            onClick={(e) => e.stopPropagation()}
          >
            <h2 id="toplu-cope-dialog-basligi">{t('liste.copeOnayBaslik')}</h2>
            <p>{t('liste.copeOnayMetin', { count: seciliTalepler.length })}</p>
            <ul className="toplu-baslik-listesi">
              {seciliTalepler.slice(0, 5).map((talep) => (
                <li key={talep.id}>{talep.baslik}</li>
              ))}
            </ul>
            <p className="tasima-bilgi-notu">{t('liste.copeOnayGeriYuklenebilir')}</p>
            <div className="silme-dialog-aksiyonlari">
              <button
                type="button"
                className="dugme ikincil"
                disabled={copIslemde}
                onClick={() => setCopOnayAcik(false)}
              >
                {t('detay.vazgec')}
              </button>
              <button
                type="button"
                className="dugme"
                disabled={copIslemde}
                onClick={secilenleriTasima}
              >
                {copIslemde ? t('detay.isleniyor') : t('liste.secilenleriCopeTasima')}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
