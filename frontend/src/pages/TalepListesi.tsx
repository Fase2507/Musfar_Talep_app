import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link, useLocation } from 'react-router-dom';
import { satinAlmaEsigiGetir, talepleriGetir } from '../api';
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
} from '../types';
import type { Talep, TalepFiltresi } from '../types';

type Kapsam = 'varsayilan' | 'tumu';

export function TalepListesi() {
  const { t, i18n } = useTranslation();
  const { kullanici } = useKimlik();
  const konum = useLocation();
  const basariKodu = (konum.state as { basari?: string } | null)?.basari ?? null;
  const dil = i18n.resolvedLanguage ?? i18n.language;
  const [talepler, setTalepler] = useState<Talep[]>([]);
  const [durum, setDurum] = useState('');
  const [kategori, setKategori] = useState('');
  const [arama, setArama] = useState('');
  const [kapsam, setKapsam] = useState<Kapsam>(
    kullanici?.rol === 'CALISAN' || kullanici?.rol === 'BIRIM_AMIRI' ? 'varsayilan' : 'tumu',
  );
  const [siralama, setSiralama] = useState<'yeni' | 'aciliyet' | 'tutar'>('yeni');
  const [aciliyet, setAciliyet] = useState('');
  const [ikinciOnay, setIkinciOnay] = useState(false);
  const [esik, setEsik] = useState(5000);
  const [yukleniyor, setYukleniyor] = useState(true);
  const [hata, setHata] = useState<unknown>(null);

  useEffect(() => {
    satinAlmaEsigiGetir()
      .then((sonuc) => setEsik(sonuc.deger))
      .catch(() => setEsik(5000));
  }, []);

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
        sonuc = sonuc.sort((a, b) => {
          if (siralama === 'aciliyet') {
            const siralamaAciliyet = (t: Talep) =>
              t.aciliyet === 'YUKSEK' ? 3 : t.aciliyet === 'ORTA' ? 2 : 1;
            return siralamaAciliyet(b) - siralamaAciliyet(a);
          }
          if (siralama === 'tutar') {
            return (b.tutarTahmini ?? 0) - (a.tutarTahmini ?? 0);
          }
          return b.createdAt.localeCompare(a.createdAt);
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
  }, [durum, kategori, arama, kapsam, kullanici, siralama, aciliyet, ikinciOnay, esik]);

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
          value={siralama}
          onChange={(e) => setSiralama(e.target.value as 'yeni' | 'aciliyet' | 'tutar')}
          aria-label={t('liste.siralamaAria')}
        >
          <option value="yeni">{t('liste.siralamaYeni')}</option>
          <option value="aciliyet">{t('liste.siralamaAciliyet')}</option>
          <option value="tutar">{t('liste.siralamaTutar')}</option>
        </select>
        <button
          type="button"
          className={`dugme kucuk ${ikinciOnay ? '' : 'ikincil'}`}
          onClick={() => setIkinciOnay((v) => !v)}
          aria-pressed={ikinciOnay}
        >
          {t('liste.ikinciOnayChip', { esik: tutarBicimle(esik, dil) ?? '' })}
        </button>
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

      {basariKodu && <div className="uyari uyari-basari">{t(basariKodu)}</div>}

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
        {talepler.map((talep) => (
          <article key={talep.id} className={`talep-kart ${aciliyetSinifi(talep.aciliyet)}`}>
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
        ))}
      </div>
    </div>
  );
}
