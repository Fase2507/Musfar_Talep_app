import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link, useLocation } from 'react-router-dom';
import { talepleriGetir } from '../api';
import { useKimlik } from '../auth';
import { DurumEtiketi } from '../components/DurumEtiketi';
import { TokyleGorsel } from '../components/TokyleGorsel';
import { hataMetni } from '../hata';
import {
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
  const [yukleniyor, setYukleniyor] = useState(true);
  const [hata, setHata] = useState<unknown>(null);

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
        const sonuc = [...birlesik.values()].sort((a, b) =>
          b.createdAt.localeCompare(a.createdAt),
        );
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
  }, [durum, kategori, arama, kapsam, kullanici]);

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
          <article key={talep.id} className="talep-kart">
            <div className="kart-ust">
              <span className={`kategori-etiketi kategori-${talep.kategori.toLowerCase()}`}>
                {t(`kategori.${talep.kategori}`, { defaultValue: talep.kategori })}
              </span>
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
