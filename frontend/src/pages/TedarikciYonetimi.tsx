import { useEffect, useRef, useState } from 'react';
import type { FormEvent } from 'react';
import { useTranslation } from 'react-i18next';
import { useSearchParams } from 'react-router-dom';
import { useKimlik } from '../auth';
import {
  tedarikciGuncelle,
  tedarikciOlustur,
  tedarikciPasiflestir,
  tedarikcileriGetir,
} from '../api';
import { hataMetni } from '../hata';
import type { Tedarikci, TedarikciIstek } from '../types';

type Diyalog =
  | { mod: 'olustur' }
  | { mod: 'duzenle'; kayit: Tedarikci }
  | null;

export function TedarikciYonetimi() {
  const { t } = useTranslation();
  const { kullanici } = useKimlik();
  const dialogRef = useRef<HTMLDivElement>(null);
  const calisiyorRef = useRef(false);

  const [liste, setListe] = useState<Tedarikci[]>([]);
  const [arama, setArama] = useState('');
  const [sektorSecim, setSektorSecim] = useState('');
  const [aktifSecim, setAktifSecim] = useState<'hepsi' | 'aktif' | 'pasif'>('hepsi');
  const [yukleniyor, setYukleniyor] = useState(true);
  const [hata, setHata] = useState<unknown>(null);
  const [mesaj, setMesaj] = useState<string | null>(null);
  const [diyalog, setDiyalog] = useState<Diyalog>(null);
  const [calisiyor, setCalisiyor] = useState(false);

  const yetkili = kullanici?.rol === 'ADMIN' || kullanici?.rol === 'SATIN_ALMA';
  const [aramaParametreleri] = useSearchParams();
  const duzenleIslemRef = useRef<string | null>(null);

  useEffect(() => {
    const duzenleId = aramaParametreleri.get('duzenle');
    if (!duzenleId || !kullanici || !yetkili || duzenleIslemRef.current === duzenleId) {
      return;
    }
    duzenleIslemRef.current = duzenleId;
    tedarikcileriGetir()
      .then((liste) => {
        const kayit = liste.find((tedarikci) => String(tedarikci.id) === duzenleId);
        if (!kayit) {
          setHata(t('tedarikciYonetimi.duzenlemeBulunamadi'));
          return;
        }
        setHata(null);
        setMesaj(null);
        setDiyalog({ mod: 'duzenle', kayit });
      })
      .catch((err) => {
        setHata(err);
      });
  }, [aramaParametreleri, kullanici, yetkili]);

  useEffect(() => {
    calisiyorRef.current = calisiyor;
  }, [calisiyor]);

  useEffect(() => {
    yukle();
  }, []);



  async function yukle() {
    setYukleniyor(true);
    setHata(null);
    try {
      setListe(await tedarikcileriGetir({
        arama: arama.trim() || undefined,
        sektor: sektorSecim || undefined,
        aktif: aktifSecim === 'hepsi' ? undefined : aktifSecim === 'aktif',
      }));
    } catch (e) {
      setHata(e);
    } finally {
      setYukleniyor(false);
    }
  }

  if (!kullanici) {
    return null;
  }
  if (!yetkili) {
    return (
      <div className="sayfa">
        <div className="uyari uyari-hata">{t('tedarikciYonetimi.yetkisiz')}</div>
      </div>
    );
  }

  const sektorler = [...new Set(liste.map((t) => t.sektor))].sort();

  async function diyalogKaydet(e: FormEvent) {
    e.preventDefault();
    if (!diyalog || calisiyorRef.current) {
      return;
    }
    setCalisiyor(true);
    setHata(null);
    const formEl = e.currentTarget as unknown as HTMLFormElement;
    const veri = new FormData(formEl);
    const ad = String(veri.get('ad') ?? '').trim();
    const sektor = String(veri.get('sektor') ?? '').trim();
    const yetkiliKisi = String(veri.get('yetkiliKisi') ?? '').trim();
    const iletisimBilgisi = String(veri.get('iletisimBilgisi') ?? '').trim();
    const ePosta = String(veri.get('ePosta') ?? '').trim();
    try {
      const istek: TedarikciIstek = {
        ad,
        sektor,
        yetkiliKisi: yetkiliKisi || null,
        iletisimBilgisi,
        ePosta: ePosta || null,
      };
      if (diyalog.mod === 'olustur') {
        await tedarikciOlustur(istek);
        setMesaj(t('tedarikciYonetimi.olusturuldu'));
      } else {
        await tedarikciGuncelle(diyalog.kayit.id, { ...istek, aktif: true });
        setMesaj(t('tedarikciYonetimi.guncellendi'));
      }
      setDiyalog(null);
      await yukle();
    } catch (err) {
      setHata(hataMetni(err, t));
    } finally {
      setCalisiyor(false);
    }
  }

  function diyalogKapat() {
    if (!calisiyorRef.current) {
      setDiyalog(null);
    }
  }

  function diyalogTuslari(olay: React.KeyboardEvent) {
    if (!diyalog) {
      return;
    }
    if (olay.key === 'Escape') {
      olay.preventDefault();
      diyalogKapat();
      return;
    }
    if (olay.key !== 'Tab') {
      return;
    }
    const dialog = dialogRef.current;
    if (!dialog) {
      return;
    }
    const odaklanabilir = Array.from(
      dialog.querySelectorAll<HTMLElement>(
        'button:not([disabled]), [href], input:not([disabled]), select:not([disabled]), [tabindex]:not([tabindex="-1"])',
      ),
    );
    if (odaklanabilir.length === 0) {
      return;
    }
    const ilk = odaklanabilir[0];
    const son = odaklanabilir[odaklanabilir.length - 1];
    const aktif = document.activeElement;
    if (olay.shiftKey && (aktif === ilk || !dialog.contains(aktif))) {
      olay.preventDefault();
      son.focus();
    } else if (!olay.shiftKey && (aktif === son || !dialog.contains(aktif))) {
      olay.preventDefault();
      ilk.focus();
    }
  }

  async function pasiflestir(tedarikci: Tedarikci) {
    setHata(null);
    setMesaj(null);
    try {
      await tedarikciPasiflestir(tedarikci.id);
      setMesaj(t('tedarikciYonetimi.pasiflestirildi'));
      await yukle();
    } catch (e) {
      setHata(e);
    }
  }

  return (
    <div className="kapsayici sayfa" onKeyDown={diyalogTuslari}>
      <div className="sayfa-baslik">
        <div>
          <h1>{t('tedarikciYonetimi.baslik')}</h1>
          <p className="soluk">{t('tedarikciYonetimi.altBaslik')}</p>
        </div>
        <button type="button" className="dugme" onClick={() => {
          setHata(null);
          setMesaj(null);
          setDiyalog({ mod: 'olustur' });
        }}>
          {t('tedarikciYonetimi.yeniTedarikci')}
        </button>
      </div>

      {mesaj && <div className="uyari uyari-basari">{mesaj}</div>}
      {hata !== null && <div className="uyari uyari-hata">{hataMetni(hata, t)}</div>}

      <div className="filtreler">
        <input
          type="search"
          value={arama}
          onChange={(e) => setArama(e.target.value)}
          placeholder={t('tedarikciYonetimi.aramaPlaceholder')}
          aria-label={t('tedarikciYonetimi.aramaAria')}
        />
        <select value={sektorSecim} onChange={(e) => setSektorSecim(e.target.value)} aria-label={t('tedarikciYonetimi.sektorAria')}>
          <option value="">{t('tedarikciYonetimi.tumSektorler')}</option>
          {sektorler.map((s) => (
            <option key={s} value={s}>
              {s}
            </option>
          ))}
        </select>
        <select value={aktifSecim} onChange={(e) => setAktifSecim(e.target.value as 'hepsi' | 'aktif' | 'pasif')} aria-label={t('tedarikciYonetimi.durumAria')}>
          <option value="hepsi">{t('tedarikciYonetimi.durumHepsi')}</option>
          <option value="aktif">{t('tedarikciYonetimi.durumAktif')}</option>
          <option value="pasif">{t('tedarikciYonetimi.durumPasif')}</option>
        </select>
        <button type="button" className="dugme ikincil" onClick={yukle}>
          {t('yonetim.ara')}
        </button>
      </div>

      {yukleniyor && <p className="sonuc-sayisi">{t('liste.yukleniyor')}</p>}
      {!yukleniyor && hata === null && liste.length === 0 && (
        <div className="bos-durum">
          <h2>{t('tedarikciYonetimi.bosListe')}</h2>
          <p>{t('tedarikciYonetimi.bosMetin')}</p>
        </div>
      )}

      {!yukleniyor && liste.length > 0 && (
        <div className="tablo-sarmal">
          <table className="kullanici-tablo">
            <thead>
              <tr>
                <th>{t('tedarikciYonetimi.tabloAd')}</th>
                <th>{t('tedarikciYonetimi.tabloSektor')}</th>
                <th>{t('tedarikciYonetimi.tabloYetkili')}</th>
                <th>{t('tedarikciYonetimi.tabloIletisim')}</th>
                <th>{t('tedarikciYonetimi.tabloEPosta')}</th>
                <th>{t('tedarikciYonetimi.tabloDurum')}</th>
                <th>{t('tedarikciYonetimi.tabloIslem')}</th>
              </tr>
            </thead>
            <tbody>
              {liste.map((tedarikci) => (
                <tr key={tedarikci.id} className={tedarikci.aktif === false ? 'pasif-satir' : undefined}>
                  <td>{tedarikci.ad}</td>
                  <td>{tedarikci.sektor}</td>
                  <td>{tedarikci.yetkiliKisi ?? t('genel.bosDeger')}</td>
                  <td>{tedarikci.iletisimBilgisi}</td>
                  <td>{tedarikci.ePosta ?? t('genel.bosDeger')}</td>
                  <td>
                    {tedarikci.aktif
                      ? t('tedarikciYonetimi.durumAktif')
                      : t('tedarikciYonetimi.durumPasif')}
                  </td>
                  <td className="kullanici-aksiyonlar">
                    <button
                      type="button"
                      className="dugme kucuk ikincil"
                      disabled={calisiyor}
                      onClick={() => {
                        setHata(null);
                        setMesaj(null);
                        setDiyalog({ mod: 'duzenle', kayit: tedarikci });
                      }}
                    >
                      {t('tedarikciYonetimi.islemDuzenle')}
                    </button>
                    <button
                      type="button"
                      className="dugme kucuk"
                      disabled={calisiyor || !tedarikci.aktif}
                      onClick={() => pasiflestir(tedarikci)}
                    >
                      {tedarikci.aktif ? t('tedarikciYonetimi.islemSil') : t('tedarikciYonetimi.durumPasif')}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {diyalog && (
        <div className="silme-dialog-arka" role="presentation" onClick={diyalogKapat}>
          <div ref={dialogRef} className="silme-dialog kullanici-diyalog" role="dialog" aria-modal="true"
               aria-labelledby="tedarikci-diyalog-baslik" onClick={(e) => e.stopPropagation()}>
            <h2 id="tedarikci-diyalog-baslik">
              {diyalog.mod === 'olustur'
                ? t('tedarikciYonetimi.olusturBaslik')
                : t('tedarikciYonetimi.duzenleBaslik')}
            </h2>
            <form onSubmit={diyalogKaydet} className="form">
              <label className="alan">
                <span>{t('tedarikciYonetimi.adEtiket')} *</span>
                <input
                  name="ad"
                  defaultValue={diyalog.mod === 'duzenle' ? diyalog.kayit.ad : ''}
                  required
                />
              </label>
              <label className="alan">
                <span>{t('tedarikciYonetimi.sektorEtiket')} *</span>
                <input
                  name="sektor"
                  defaultValue={diyalog.mod === 'duzenle' ? diyalog.kayit.sektor : ''}
                  required
                />
              </label>
              <label className="alan">
                <span>{t('tedarikciYonetimi.yetkiliEtiket')}</span>
                <input
                  name="yetkiliKisi"
                  defaultValue={diyalog.mod === 'duzenle' ? (diyalog.kayit.yetkiliKisi ?? '') : ''}
                />
              </label>
              <label className="alan">
                <span>{t('tedarikciYonetimi.iletisimEtiket')} *</span>
                <input
                  name="iletisimBilgisi"
                  defaultValue={diyalog.mod === 'duzenle' ? diyalog.kayit.iletisimBilgisi : ''}
                  required
                />
              </label>
              <label className="alan">
                <span>{t('tedarikciYonetimi.ePostaEtiket')}</span>
                <input
                  name="ePosta"
                  type="email"
                  defaultValue={diyalog.mod === 'duzenle' ? (diyalog.kayit.ePosta ?? '') : ''}
                  placeholder={t('tedarikciYonetimi.ePostaPlaceholder')}
                />
              </label>
              <div className="silme-dialog-aksiyonlari">
                <button
                  type="button"
                  className="dugme ikincil"
                  disabled={calisiyor}
                  onClick={diyalogKapat}
                >
                  {t('yonetim.vazgec')}
                </button>
                <button type="submit" className="dugme" disabled={calisiyor}>
                  {diyalog.mod === 'olustur' ? t('yonetim.olusturOnay') : t('yonetim.duzenleOnay')}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
