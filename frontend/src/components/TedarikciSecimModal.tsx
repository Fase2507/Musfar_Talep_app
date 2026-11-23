import { useCallback, useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { tedarikciOlustur, tedarikcileriGetir } from '../api';
import { hataMetni } from '../hata';
import type { Tedarikci } from '../types';

interface TedarikciSecimModalProps {
  acik: boolean;
  onKapat: () => void;
  onSecim: (idler: number[]) => void;
}

export function TedarikciSecimModal({ acik, onKapat, onSecim }: TedarikciSecimModalProps) {
  const { t } = useTranslation();
  const dialogRef = useRef<HTMLDivElement>(null);
  const calisiyorRef = useRef(false);

  const [liste, setListe] = useState<Tedarikci[]>([]);
  const [sektorler, setSektorler] = useState<string[]>([]);
  const [sektorSecim, setSektorSecim] = useState('');
  const [arama, setArama] = useState('');
  const [gercekleriGoster, setGercekleriGoster] = useState(false);
  const [secili, setSecili] = useState<Set<number>>(new Set());
  const [yeniAcik, setYeniAcik] = useState(false);
  const [yeniAd, setYeniAd] = useState('');
  const [yeniSektor, setYeniSektor] = useState('');
  const [yeniYetkili, setYeniYetkili] = useState('');
  const [yeniIletisim, setYeniIletisim] = useState('');
  const [yeniEposta, setYeniEposta] = useState('');
  const [yukleniyor, setYukleniyor] = useState(false);
  const [calisiyor, setCalisiyor] = useState(false);
  const [hata, setHata] = useState<unknown>(null);

  useEffect(() => {
    calisiyorRef.current = calisiyor;
  }, [calisiyor]);

  useEffect(() => {
    if (!acik) {
      return;
    }
    let iptal = false;
    setYukleniyor(true);
    setHata(null);
    setSecili(new Set());
    tedarikcileriGetir({ aktif: true })
      .then((sonuc) => {
        if (!iptal) {
          setListe(sonuc);
          setSektorler([...new Set(sonuc.map((t) => t.sektor))].sort());
        }
      })
      .catch((e) => {
        if (!iptal) {
          setHata(e);
        }
      })
      .finally(() => {
        if (!iptal) {
          setYukleniyor(false);
        }
      });
    return () => {
      iptal = true;
    };
  }, [acik]);

  const provaMi = (tedarikci: Tedarikci) =>
    (tedarikci.ePosta ?? '').toLowerCase().endsWith('@musfar.local');

  const filtreli = liste.filter((t) => {
    if (provaMi(t) === gercekleriGoster) {
      return false;
    }
    if (sektorSecim && t.sektor !== sektorSecim) {
      return false;
    }
    const sorgu = arama.trim().toLowerCase();
    if (!sorgu) {
      return true;
    }
    const metin = (t.ad + ' ' + t.sektor + ' ' + (t.yetkiliKisi ?? '')).toLowerCase();
    return metin.includes(sorgu);
  });

  const seciliMi = (id: number) => secili.has(id);

  const secimDegistir = (id: number) => {
    setSecili((once) => {
      const yeni = new Set(once);
      if (yeni.has(id)) {
        yeni.delete(id);
      } else {
        yeni.add(id);
      }
      return yeni;
    });
  };

  const hepsiniSec = () => {
    setSecili(new Set(filtreli.map((t) => t.id)));
  };

  const hepsiniKaldir = () => setSecili(new Set());

  const tusBasi = useCallback(
    (olay: React.KeyboardEvent<HTMLDivElement>) => {
      if (olay.key === 'Escape') {
        olay.preventDefault();
        onKapat();
      }
    },
    [onKapat]
  );

  const yeniKaydet = async (e: React.FormEvent) => {
    e.preventDefault();
    if (calisiyorRef.current) {
      return;
    }
    setCalisiyor(true);
    setHata(null);
    const ad = yeniAd.trim();
    const sektor = yeniSektor.trim();
    const iletisim = yeniIletisim.trim();
    if (!ad || !sektor || !iletisim) {
      setHata(t('tedarikciSecim.hataEksikAlan'));
      setCalisiyor(false);
      return;
    }
    try {
      const olusan = await tedarikciOlustur({
        ad,
        sektor,
        yetkiliKisi: yeniYetkili.trim() || null,
        iletisimBilgisi: iletisim,
        ePosta: yeniEposta.trim() || null,
      });
      const guncel = await tedarikcileriGetir({ aktif: true });
      setListe(guncel);
      setSektorler([...new Set(guncel.map((t) => t.sektor))].sort());
      setSecili((once) => new Set(once).add(olusan.id));
      setYeniAd('');
      setYeniSektor('');
      setYeniYetkili('');
      setYeniIletisim('');
      setYeniEposta('');
      setYeniAcik(false);
    } catch (err) {
      setHata(err);
    } finally {
      setCalisiyor(false);
    }
  };

  const baslat = () => {
    if (secili.size === 0) {
      setHata(t('tedarikciSecim.secimZorunlu'));
      return;
    }
    setHata(null);
    onSecim([...secili]);
  };

  if (!acik) {
    return null;
  }

  return (
    <div className="silme-dialog-arka" role="presentation" onClick={onKapat} onKeyDown={tusBasi}>
      <div ref={dialogRef} className="silme-dialog kullanici-diyalog tedarikci-secim-dialog" role="dialog" aria-modal="true"
           aria-labelledby="tedarikci-secim-baslik" onClick={(e) => e.stopPropagation()}>
        <div className="tedarikci-secim-govde">
          <h2 id="tedarikci-secim-baslik">{t('tedarikciSecim.baslik')}</h2>
          <div className="form">
            <div className="alan-ikili tedarikci-secim-filtre">
              <div className="alan">
                <span>{t('tedarikciSecim.sektorEtiket')}</span>
                <select
                  value={sektorSecim}
                  onChange={(e) => setSektorSecim(e.target.value)}
                  aria-label={t('tedarikciSecim.sektorAria')}
                >
                  <option value="">{t('tedarikciSecim.tumu')}</option>
                  {sektorler.map((s) => (
                    <option key={s} value={s}>
                      {s}
                    </option>
                  ))}
                </select>
              </div>
              <div className="alan">
                <span>{t('tedarikciSecim.ara')}</span>
                <input
                  type="search"
                  value={arama}
                  onChange={(e) => setArama(e.target.value)}
                  placeholder={t('tedarikciSecim.aramaPlaceholder')}
                  aria-label={t('tedarikciSecim.aramaAria')}
                />
              </div>
              <label className="alan tedarikci-secim-kapsam">
                <span>{t('tedarikciSecim.ortamEtiket')}</span>
                <span className="kapsam-secimi">
                  <input
                    type="checkbox"
                    checked={gercekleriGoster}
                    onChange={(e) => setGercekleriGoster(e.target.checked)}
                  />
                  {t('tedarikciSecim.gercekGoster')}
                </span>
              </label>
            </div>
            <p className="soluk kapsam-aciklama">
              {t(gercekleriGoster ? 'tedarikciSecim.gercekAciklama' : 'tedarikciSecim.provaAciklama')}
            </p>
            {hata !== null && <div className="uyari uyari-hata">{hataMetni(hata, t)}</div>}
            {yukleniyor && <p className="soluk">{t('liste.yukleniyor')}</p>}
            {!yukleniyor && filtreli.length === 0 && (
              <div className="bos-durum">
                <p>{t('tedarikciSecim.bosListe')}</p>
              </div>
            )}
            {!yukleniyor && filtreli.length > 0 && (
              <div className="tablo-sarmal tedarikci-secim-liste">
                <table className="kullanici-tablo">
                  <thead>
                    <tr>
                      <th style={{ width: 36 }}>{t('tedarikciSecim.secim')}</th>
                      <th>{t('tedarikciYonetimi.tabloAd')}</th>
                      <th>{t('tedarikciYonetimi.tabloSektor')}</th>
                      <th>{t('tedarikciYonetimi.tabloYetkili')}</th>
                      <th>{t('tedarikciYonetimi.tabloIletisim')}</th>
                    </tr>
                  </thead>
                  <tbody>
                    {filtreli.map((tedarikci) => (
                      <tr key={tedarikci.id}>
                        <td>
                          <input
                            type="checkbox"
                            checked={seciliMi(tedarikci.id)}
                            onChange={() => secimDegistir(tedarikci.id)}
                            aria-label={tedarikci.ad}
                          />
                        </td>
                        <td>
                          <div className="tedarikci-ad-hucre">
                            <span>{tedarikci.ad}</span>
                            <span className={`kapsam-rozeti ${gercekleriGoster ? 'gercek' : 'prova'}`}>
                              {t(gercekleriGoster ? 'tedarikciSecim.gercekRozet' : 'tedarikciSecim.provaRozet')}
                            </span>
                          </div>
                        </td>
                        <td>{tedarikci.sektor}</td>
                        <td>{tedarikci.yetkiliKisi ?? t('genel.bosDeger')}</td>
                        <td>{tedarikci.iletisimBilgisi}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
            {!yukleniyor && filtreli.length > 0 && secili.size > 0 && (
              <p className="soluk" style={{ margin: '8px 0 0' }}>
                {t('tedarikciSecim.secili', { count: secili.size })}
              </p>
            )}
            {yeniAcik && (
              <div className="kart-form tedarikci-secim-yeni" style={{ marginTop: 16 }}>
                <h3>{t('tedarikciSecim.yeniBaslik')}</h3>
                <form onSubmit={yeniKaydet} className="form">
                  <label className="alan">
                    <span>{t('tedarikciSecim.adEtiket')} *</span>
                    <input
                      name="ad"
                      autoFocus
                      value={yeniAd}
                      onChange={(e) => setYeniAd(e.target.value)}
                      placeholder={t('tedarikciSecim.adPlaceholder')}
                      required
                    />
                  </label>
                  <label className="alan">
                    <span>{t('tedarikciSecim.sektorEtiket')} *</span>
                    <input
                      name="sektor"
                      value={yeniSektor}
                      onChange={(e) => setYeniSektor(e.target.value)}
                      placeholder={t('tedarikciSecim.sektorPlaceholder')}
                      required
                    />
                  </label>
                  <label className="alan">
                    <span>{t('tedarikciSecim.yetkiliEtiket')}</span>
                    <input
                      name="yetkiliKisi"
                      value={yeniYetkili}
                      onChange={(e) => setYeniYetkili(e.target.value)}
                      placeholder={t('tedarikciSecim.yetkiliPlaceholder')}
                    />
                  </label>
                  <label className="alan">
                    <span>{t('tedarikciSecim.iletisimEtiket')} *</span>
                    <input
                      name="iletisimBilgisi"
                      value={yeniIletisim}
                      onChange={(e) => setYeniIletisim(e.target.value)}
                      placeholder={t('tedarikciSecim.iletisimPlaceholder')}
                      required
                    />
                  </label>
                  <label className="alan">
                    <span>{t('tedarikciYonetimi.ePostaEtiket')}</span>
                    <input
                      name="ePosta"
                      type="email"
                      value={yeniEposta}
                      onChange={(e) => setYeniEposta(e.target.value)}
                      placeholder={t('tedarikciYonetimi.ePostaPlaceholder')}
                    />
                  </label>
                  <div className="silme-dialog-aksiyonlari">
                    <button
                      type="button"
                      className="dugme ikincil"
                      disabled={calisiyor}
                      onClick={() => setYeniAcik(false)}
                    >
                      {t('yonetim.vazgec')}
                    </button>
                    <button type="submit" className="dugme" disabled={calisiyor}>
                      {t('tedarikciSecim.kaydet')}
                    </button>
                  </div>
                </form>
              </div>
            )}
            {!yeniAcik && (
              <button
                type="button"
                className="dugme kucuk ikincil"
                disabled={calisiyor || yukleniyor}
                onClick={() => { setHata(null); setYeniAcik(true); }}
              >
                {t('tedarikciSecim.yeniEkle')}
              </button>
            )}
          </div>
        </div>
        <div className="silme-dialog-aksiyonlari tedarikci-secim-aksiyonlar">
          {filtreli.length > 0 && !yukleniyor && (
            <button
              type="button"
              className="dugme kucuk ikincil"
              disabled={calisiyor}
              onClick={secili.size === filtreli.length ? hepsiniKaldir : hepsiniSec}
            >
              {secili.size === filtreli.length ? t('tedarikciSecim.hepsiniKaldir') : t('tedarikciSecim.hepsiniSec')}
            </button>
          )}
          <button
            type="button"
            className="dugme ikincil"
            disabled={calisiyor || yukleniyor}
            onClick={onKapat}
          >
            {t('detay.vazgec')}
          </button>
          <button
            type="button"
            className="dugme"
            disabled={calisiyor || yukleniyor || secili.size === 0}
            onClick={baslat}
          >
            {calisiyor ? t('satinAlmaPazarArastirma.isleniyor') : t('tedarikciSecim.secVeBaslat')}
          </button>
        </div>
      </div>
    </div>
  );
}
