import { useEffect, useState } from 'react';
import type { ChangeEvent, FormEvent } from 'react';
import { useTranslation } from 'react-i18next';
import { Link, useNavigate } from 'react-router-dom';
import { talepOlustur } from '../api';
import { useKimlik } from '../auth';
import { hataMetni } from '../hata';
import { ACILIYET_KODLARI, KATEGORI_KODLARI } from '../types';

const ACILIYETLER = ACILIYET_KODLARI.map((deger) => ({
  deger,
  etiket: `aciliyet.${deger}`,
}));

export function YeniTalep() {
  const { t } = useTranslation();
  const { kullanici } = useKimlik();
  const navigate = useNavigate();

  const [baslik, setBaslik] = useState('');
  const [aciklama, setAciklama] = useState('');
  const [kategori, setKategori] = useState('');
  const [tutar, setTutar] = useState('');
  const [miktar, setMiktar] = useState('1');
  const [aciliyet, setAciliyet] = useState('');
  const [tedarikciButce, setTedarikciButce] = useState('');
  const [yorumEksikBilgi, setYorumEksikBilgi] = useState('');
  const [foto, setFoto] = useState<File | null>(null);
  const [onizleme, setOnizleme] = useState<string | null>(null);
  const [hata, setHata] = useState<unknown>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [gonderiliyor, setGonderiliyor] = useState(false);

  useEffect(() => {
    if (!foto) {
      setOnizleme(null);
      return;
    }
    const url = URL.createObjectURL(foto);
    setOnizleme(url);
    return () => URL.revokeObjectURL(url);
  }, [foto]);

  function fotoSec(olay: ChangeEvent<HTMLInputElement>) {
    const secilen = olay.target.files?.[0] ?? null;
    setHata(null);
    if (secilen && secilen.size > 5 * 1024 * 1024) {
      setHata('yeni.hataFotoBoyut');
      setFoto(null);
      return;
    }
    setFoto(secilen);
  }

  function dogrula(): boolean {
    const yeni: Record<string, string> = {};
    if (baslik.trim().length < 3) {
      yeni.baslik = 'yeni.hataBaslikKisa';
    }
    if (aciklama.trim().length < 5) {
      yeni.aciklama = 'yeni.hataAciklamaKisa';
    }
    if (!kategori) {
      yeni.kategori = 'yeni.hataKategori';
    }
    if (!aciliyet) {
      yeni.aciliyet = 'yeni.hataAciliyet';
    }
    const miktarSayi = Number(miktar);
    if (!Number.isFinite(miktarSayi) || miktarSayi < 1) {
      yeni.miktar = 'yeni.hataMiktar';
    }
    setFieldErrors(yeni);
    return Object.keys(yeni).length === 0;
  }

  function alanHatasiniTemizle(alan: string) {
    setFieldErrors((onceki) => {
      if (!(alan in onceki)) {
        return onceki;
      }
      const yeni = { ...onceki };
      delete yeni[alan];
      return yeni;
    });
  }

  async function gonder(olay: FormEvent) {
    olay.preventDefault();
    setHata(null);

    if (!dogrula()) {
      return;
    }
    if (!kullanici) {
      setHata('yeni.hataGiris');
      return;
    }

    const veri = new FormData();
    veri.append('baslik', baslik.trim());
    veri.append('aciklama', aciklama.trim());
    veri.append('kategori', kategori);
    if (tutar.trim()) {
      veri.append('tutarTahmini', tutar.trim());
    }
    veri.append('miktar', miktar);
    veri.append('aciliyet', aciliyet);
    if (tedarikciButce.trim()) {
      veri.append('tedarikciButce', tedarikciButce.trim());
    }
    if (yorumEksikBilgi.trim()) {
      veri.append('yorumEksikBilgi', yorumEksikBilgi.trim());
    }
    if (foto) {
      veri.append('foto', foto);
    }

    setGonderiliyor(true);
    try {
      const olusan = await talepOlustur(veri);
      navigate(`/talep/${olusan.id}`, {
        state: {
          basari: 'yeni.olusturuldu',
          mukerrer: olusan.mukerrerTalep === true,
        },
      });
    } catch (e) {
      setHata(e);
    } finally {
      setGonderiliyor(false);
    }
  }

  return (
    <div className="sayfa dar">
      <div className="sayfa-baslik">
        <div>
          <Link to="/" className="geri-baglanti">
            {t('yeni.geri')}
          </Link>
          <h1>{t('yeni.baslik')}</h1>
          <p className="soluk">{t('yeni.altBaslik')}</p>
        </div>
      </div>

      <form onSubmit={gonder} className="form kart-form">
        <label className="alan">
          <span>{t('yeni.baslikEtiket')}</span>
          <input
            type="text"
            value={baslik}
            onChange={(e) => {
              setBaslik(e.target.value);
              alanHatasiniTemizle('baslik');
            }}
            maxLength={120}
            placeholder={t('yeni.baslikPlaceholder')}
          />
          <small>{baslik.length}/120</small>
          {fieldErrors.baslik && <span className="hata">{t(fieldErrors.baslik)}</span>}
        </label>

        <label className="alan">
          <span>{t('yeni.aciklamaEtiket')}</span>
          <textarea
            value={aciklama}
            onChange={(e) => {
              setAciklama(e.target.value);
              alanHatasiniTemizle('aciklama');
            }}
            maxLength={1000}
            rows={5}
            placeholder={t('yeni.aciklamaPlaceholder')}
          />
          <small>{aciklama.length}/1000</small>
          {fieldErrors.aciklama && <span className="hata">{t(fieldErrors.aciklama)}</span>}
        </label>

        <div className="alan-ikili">
          <label className="alan">
            <span>{t('yeni.kategoriEtiket')}</span>
            <select
              value={kategori}
              onChange={(e) => {
                setKategori(e.target.value);
                alanHatasiniTemizle('kategori');
              }}
            >
              <option value="">{t('yeni.kategoriSeciniz')}</option>
              {KATEGORI_KODLARI.map((k) => (
                <option key={k} value={k}>
                  {t(`kategori.${k}`)}
                </option>
              ))}
            </select>
            {fieldErrors.kategori && <span className="hata">{t(fieldErrors.kategori)}</span>}
          </label>

          <label className="alan">
            <span>{t('yeni.miktarEtiket')}</span>
            <input
              type="number"
              value={miktar}
              onChange={(e) => {
                setMiktar(e.target.value);
                alanHatasiniTemizle('miktar');
              }}
              placeholder={t('yeni.miktarPlaceholder')}
            />
            {fieldErrors.miktar && <span className="hata">{t(fieldErrors.miktar)}</span>}
          </label>
        </div>

        <div className="alan-ikili">
          <label className="alan">
            <span>{t('yeni.aciliyetEtiket')}</span>
            <select value={aciliyet} onChange={(e) => setAciliyet(e.target.value)}>
              <option value="">{t('yeni.aciliyetSeciniz')}</option>
              {ACILIYETLER.map((a) => (
                <option key={a.deger} value={a.deger}>
                  {t(a.etiket)}
                </option>
              ))}
            </select>
            {fieldErrors.aciliyet && <span className="hata">{t(fieldErrors.aciliyet)}</span>}
          </label>

          <label className="alan">
            <span>{t('yeni.tutarEtiket')}</span>
            <input
              type="number"
              min="0"
              step="0.01"
              value={tutar}
              onChange={(e) => setTutar(e.target.value)}
              placeholder={t('yeni.tutarPlaceholder')}
            />
          </label>
        </div>

        <label className="alan">
          <span>{t('yeni.tedarikciButceEtiket')}</span>
          <input
            type="text"
            value={tedarikciButce}
            onChange={(e) => setTedarikciButce(e.target.value)}
            placeholder={t('yeni.tedarikciButcePlaceholder')}
          />
        </label>

        <label className="alan">
          <span>{t('yeni.yorumEksikBilgiEtiket')}</span>
          <textarea
            value={yorumEksikBilgi}
            onChange={(e) => setYorumEksikBilgi(e.target.value)}
            rows={3}
            placeholder={t('yeni.yorumEksikBilgiPlaceholder')}
          />
        </label>

        <label className="alan">
          <span>{t('yeni.fotoEtiket')}</span>
          <input type="file" accept="image/jpeg,image/png,image/webp" onChange={fotoSec} />
          <small>{t('yeni.fotoIpucu')}</small>
        </label>

        {onizleme && (
          <div className="foto-onizleme">
            <img src={onizleme} alt={t('yeni.fotoOnizlemeAlt')} />
          </div>
        )}

        {hata !== null && <div className="uyari uyari-hata">{hataMetni(hata, t)}</div>}

        <div className="form-alt">
          <Link to="/" className="dugme ikincil">
            {t('yeni.vazgec')}
          </Link>
          <button type="submit" className="dugme" disabled={gonderiliyor}>
            {gonderiliyor ? t('yeni.kaydediliyor') : t('yeni.gonder')}
          </button>
        </div>
      </form>
    </div>
  );
}
