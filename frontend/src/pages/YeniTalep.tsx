import { useEffect, useState } from 'react';
import type { ChangeEvent, FormEvent } from 'react';
import { useTranslation } from 'react-i18next';
import { Link, useNavigate } from 'react-router-dom';
import { talepOlustur } from '../api';
import { useKimlik } from '../auth';
import { fotoyuHazirla, mobilMi } from '../camera';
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
  const mobil = mobilMi();

  const [baslik, setBaslik] = useState('');
  const [aciklama, setAciklama] = useState('');
  const [kategori, setKategori] = useState('');
  const [miktar, setMiktar] = useState('1');
  const [aciliyet, setAciliyet] = useState('');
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
    void fotoHazirla(olay);
  }

  async function fotoHazirla(olay: ChangeEvent<HTMLInputElement>) {
    const secilen = olay.target.files?.[0] ?? null;
    setHata(null);
    if (!secilen) {
      setFoto(null);
      return;
    }
    const sonuc = await fotoyuHazirla(secilen);
    if (sonuc.durum === 'hata') {
      setHata(sonuc.mesaj);
      setFoto(null);
      olay.target.value = '';
      return;
    }
    setFoto(sonuc.dosya);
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
    if (!Number.isFinite(Number(miktar)) || Number(miktar) < 1) {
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
    veri.append('miktar', miktar);
    veri.append('aciliyet', aciliyet);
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

        <div className="alan">
          <span>{t('yeni.fotoEtiket')}</span>
          {mobil ? (
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              <label className="dugme ikincil" style={{ cursor: 'pointer' }}>
                {t('foto.kameraylaCek')}
                <input
                  type="file"
                  accept="image/*"
                  capture="environment"
                  onChange={fotoSec}
                  hidden
                />
              </label>
              <label className="dugme ikincil" style={{ cursor: 'pointer' }}>
                {t('foto.galeridenSec')}
                <input
                  type="file"
                  accept="image/jpeg,image/png,image/webp"
                  onChange={fotoSec}
                  hidden
                />
              </label>
            </div>
          ) : (
            <input type="file" accept="image/jpeg,image/png,image/webp" onChange={fotoSec} />
          )}
          <small>{t('yeni.fotoIpucu')}</small>
        </div>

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
