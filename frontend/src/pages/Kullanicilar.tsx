import { useEffect, useRef, useState } from 'react';
import type { FormEvent } from 'react';
import { useTranslation } from 'react-i18next';
import { useKimlik } from '../auth';
import {
  adminKullanicilariGetir,
  adminKullaniciAktiflestir,
  adminKullaniciGuncelle,
  adminKullaniciOlustur,
  adminKullaniciPasiflestir,
  adminKullaniciSifreSifirla,
  adminKullaniciSil,
} from '../api';
import type { KullaniciYaniti2 } from '../api';
import { hataMetni } from '../hata';
import { tarihBicimle } from '../types';

const ROLLER = ['CALISAN', 'BIRIM_AMIRI', 'SATIN_ALMA', 'ADMIN'] as const;

type Diyalog =
  | { mod: 'olustur' }
  | { mod: 'duzenle'; kayit: KullaniciYaniti2 }
  | { mod: 'sil'; kayit: KullaniciYaniti2 }
  | null;

export function Kullanicilar() {
  const { t, i18n } = useTranslation();
  const dil = i18n.resolvedLanguage ?? i18n.language;
  const { kullanici } = useKimlik();
  const [liste, setListe] = useState<KullaniciYaniti2[]>([]);
  const [arama, setArama] = useState('');
  const [yukleniyor, setYukleniyor] = useState(true);
  const [hata, setHata] = useState<unknown>(null);
  const [mesaj, setMesaj] = useState<string | null>(null);
  const [diyalog, setDiyalog] = useState<Diyalog>(null);
  const [calisiyor, setCalisiyor] = useState(false);
  const dialogRef = useRef<HTMLDivElement>(null);
  const calisiyorRef = useRef(false);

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
      setListe(await adminKullanicilariGetir(arama));
    } catch (e) {
      setHata(e);
    } finally {
      setYukleniyor(false);
    }
  }

  if (!kullanici) {
    return null;
  }
  if (kullanici.rol !== 'ADMIN') {
    return (
      <div className="kapsayici sayfa">
        <p className="uyari uyari-hata">{t('auth.yetkisiz')}</p>
      </div>
    );
  }

  async function satirAksiyonu(aksiyon: () => Promise<void>, basariKodu: string) {
    setHata(null);
    setMesaj(null);
    try {
      await aksiyon();
      setMesaj(t(basariKodu));
      await yukle();
    } catch (e) {
      setHata(e);
    }
  }

  async function diyalogKaydet(e: FormEvent) {
    e.preventDefault();
    if (!diyalog || calisiyor) return;
    setCalisiyor(true);
    const formEl = e.currentTarget as unknown as HTMLFormElement;
    const veri = new FormData(formEl);
    const adSoyad = String(veri.get('adSoyad') ?? '').trim();
    const email = String(veri.get('email') ?? '').trim();
    const rol = String(veri.get('rol') ?? 'CALISAN');
    const birim = String(veri.get('birim') ?? '').trim();
    const sifre = String(veri.get('sifre') ?? '').trim();
    try {
      if (diyalog.mod === 'olustur') {
        await adminKullaniciOlustur({
          adSoyad,
          email,
          rol,
          birim,
          sifre: sifre ? sifre : undefined,
        });
        setMesaj(t('yonetim.olusturuldu'));
      } else if (diyalog.mod === 'duzenle') {
        await adminKullaniciGuncelle(diyalog.kayit.id, { adSoyad, email, rol, birim });
        setMesaj(t('yonetim.guncellendi'));
      }
      setDiyalog(null);
      await yukle();
    } catch (err) {
      setHata(hataMetni(err, t));
    } finally {
      setCalisiyor(false);
    }
  }

  async function silOnayla() {
    if (!diyalog || diyalog.mod !== 'sil' || calisiyor) return;
    setCalisiyor(true);
    setHata(null);
    setMesaj(null);
    try {
      await adminKullaniciSil(diyalog.kayit.id);
      setMesaj(t('yonetim.silindi'));
      setDiyalog(null);
      await yukle();
    } catch (err) {
      setDiyalog(null);
      setHata(err);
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
    if (!diyalog) return;
    if (olay.key === 'Escape') {
      olay.preventDefault();
      diyalogKapat();
      return;
    }
    if (olay.key !== 'Tab') return;
    const dialog = dialogRef.current;
    if (!dialog) return;
    const odaklanabilir = Array.from(
      dialog.querySelectorAll<HTMLElement>(
        'button:not([disabled]), [href], input:not([disabled]), select:not([disabled]), [tabindex]:not([tabindex="-1"])',
      ),
    );
    if (odaklanabilir.length === 0) return;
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

  return (
    <div className="kapsayici sayfa" onKeyDown={diyalogTuslari}>
      <div className="sayfa-baslik">
        <div>
          <h1>{t('yonetim.kullanicilar')}</h1>
        </div>
        <button
          type="button"
          className="dugme"
          onClick={() => {
            setHata(null);
            setMesaj(null);
            setDiyalog({ mod: 'olustur' });
          }}
        >
          {t('yonetim.yeni')}
        </button>
      </div>

      <div className="filtreler">
        <input
          type="search"
          value={arama}
          onChange={(e) => setArama(e.target.value)}
          placeholder={t('yonetim.aramaAria')}
          aria-label={t('yonetim.aramaAria')}
        />
        <button type="button" className="dugme ikincil" onClick={yukle}>
          {t('yonetim.ara')}
        </button>
      </div>

      {mesaj && <div className="uyari uyari-basari">{mesaj}</div>}
      {hata !== null && <div className="uyari uyari-hata">{hataMetni(hata, t)}</div>}

      {yukleniyor && <p className="sonuk">{t('yonetim.yukleniyor')}</p>}
      {!yukleniyor && hata === null && liste.length === 0 && (
        <div className="bos-durum">
          <h2>{t('yonetim.bosListe')}</h2>
        </div>
      )}

      {!yukleniyor && liste.length > 0 && (
        <div className="tablo-sarmal">
          <table className="kullanici-tablo">
            <thead>
              <tr>
                <th>{t('kullanici.adSoyad')}</th>
                <th>{t('kullanici.email')}</th>
                <th>{t('kullanici.birim')}</th>
                <th>{t('yonetim.rol')}</th>
                <th>{t('yonetim.aktif')}</th>
                <th>{t('copKutusu.olusturulma')}</th>
              </tr>
            </thead>
            <tbody>
              {liste.map((u) => (
                <tr key={u.id} className={u.aktif === false ? 'pasif-satir' : undefined}>
                  <td>{u.adSoyad}</td>
                  <td>{u.email}</td>
                  <td>{u.birim}</td>
                  <td>{t(`rol.${u.rol}`, { defaultValue: u.rol })}</td>
                  <td>{u.aktif === false ? t('yonetim.hayir') : t('yonetim.ev')}</td>
                  <td>{tarihBicimle(u.olusturulmaTarihi, dil) ?? '—'}</td>
                  <td className="kullanici-aksiyonlar">
                    <button
                      type="button"
                      className="dugme kucuk ikincil"
                      onClick={() => {
                        setHata(null);
                        setMesaj(null);
                        setDiyalog({ mod: 'duzenle', kayit: u });
                      }}
                    >
                      {t('yonetim.duzenle')}
                    </button>
                    {u.aktif === false ? (
                      <button
                        type="button"
                        className="dugme kucuk"
                        onClick={() => satirAksiyonu(() => adminKullaniciAktiflestir(u.id), 'yonetim.aktiflestirildi')}
                      >
                        {t('yonetim.aktiflestir')}
                      </button>
                    ) : (
                      <button
                        type="button"
                        className="dugme kucuk ikincil"
                        onClick={() => satirAksiyonu(() => adminKullaniciPasiflestir(u.id), 'yonetim.pasiflestirildi')}
                      >
                        {t('yonetim.pasiflestir')}
                      </button>
                    )}
                    <button
                      type="button"
                      className="dugme kucuk ikincil"
                      disabled={calisiyor}
                      onClick={() => satirAksiyonu(
                        () => adminKullaniciSifreSifirla(u.id),
                        'yonetim.sifreSifirlaGonderildi',
                      )}
                    >
                      {calisiyor ? t('yonetim.sifreSifirlaCalisiyor') : t('yonetim.sifreSifirla')}
                    </button>
                    <button
                      type="button"
                      className="dugme kucuk tehlike"
                      disabled={calisiyor || u.id === kullanici.id}
                      onClick={() => {
                        setHata(null);
                        setMesaj(null);
                        setDiyalog({ mod: 'sil', kayit: u });
                      }}
                    >
                      {t('yonetim.sil')}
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
          <div
            ref={dialogRef}
            className="silme-dialog kullanici-diyalog"
            role="dialog"
            aria-modal="true"
            aria-labelledby="kullanici-diyalog-basligi"
            onClick={(e) => e.stopPropagation()}
          >
            <h2 id="kullanici-diyalog-basligi">
              {diyalog.mod === 'olustur'
                ? t('yonetim.olusturBaslik')
                : diyalog.mod === 'duzenle'
                  ? t('yonetim.duzenleBaslik')
                  : t('yonetim.silOnayBaslik')}
            </h2>
            {diyalog.mod === 'sil' ? (
              <>
                <p>{t('yonetim.silOnayMesaj')}</p>
                <p>
                  <strong>{diyalog.kayit.adSoyad}</strong> ({diyalog.kayit.email})
                </p>
                <div className="silme-dialog-aksiyonlari">
                  <button
                    type="button"
                    className="dugme ikincil"
                    disabled={calisiyor}
                    onClick={diyalogKapat}
                  >
                    {t('yonetim.vazgec')}
                  </button>
                  <button
                    type="button"
                    className="dugme tehlike"
                    disabled={calisiyor}
                    onClick={silOnayla}
                  >
                    {t('yonetim.sil')}
                  </button>
                </div>
              </>
            ) : (
              <form onSubmit={diyalogKaydet} className="form">
              <label className="alan">
                <span>{t('kullanici.adSoyad')}</span>
                <input name="adSoyad" defaultValue={diyalog.mod === 'duzenle' ? diyalog.kayit.adSoyad : ''} required />
              </label>
              <label className="alan">
                <span>{t('kullanici.email')}</span>
                <input name="email" type="email" defaultValue={diyalog.mod === 'duzenle' ? diyalog.kayit.email : ''} required />
              </label>
              <label className="alan">
                <span>{t('yonetim.rol')}</span>
                <select
                  name="rol"
                  defaultValue={diyalog.mod === 'duzenle' ? diyalog.kayit.rol : 'CALISAN'}
                >
                  {ROLLER.map(rol => (
                    <option key={rol} value={rol}>{t(`rol.${rol}`)}</option>
                  ))}
                </select>
              </label>
              <label className="alan">
                <span>{t('kullanici.birim')}</span>
                <input name="birim" defaultValue={diyalog.mod === 'duzenle' ? diyalog.kayit.birim : ''} required />
              </label>
              {diyalog.mod === 'olustur' && (
                <>
                  <label className="alan">
                    <span>{t('yonetim.sifreEtiket')}</span>
                    <input name="sifre" type="password" autoComplete="new-password" />
                  </label>
                  <p className="soluk">{t('yonetim.sifreIpucu')}</p>
                </>
              )}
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
            )}
          </div>
        </div>
      )}
    </div>
  );
}
