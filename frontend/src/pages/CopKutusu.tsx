import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link } from 'react-router-dom';
import {
  silinenTalepleriGetir,
  talebiGeriYukle,
  talebiKaliciSil,
  talepleriKaliciSil,
  talepleriHepsiniKaliciSil,
  talepleriTopluGeriYukle,
} from '../api';
import { useKimlik } from '../auth';
import { DurumEtiketi } from '../components/DurumEtiketi';
import { Sayfalama } from '../components/Sayfalama';
import { hataMetni } from '../hata';
import { useTalepDegisimSayaci } from '../talepDegisimleri';
import { aciliyetSinifi, tarihBicimle, tutarBicimle } from '../types';
import type { CopKutusuTalebi, TopluGeriYuklemeAtlanan } from '../types';

const SAYFA_BOYUTU = 20;

type IslemTuru = 'geriYukle' | 'kaliciSil';

interface Islem {
  tur: IslemTuru;
  talep: CopKutusuTalebi;
}

interface SatirHatasi {
  id: number;
  hata: unknown;
}

export function CopKutusu() {
  const { t, i18n } = useTranslation();
  const { kullanici } = useKimlik();
  const degisimSayaci = useTalepDegisimSayaci();
  const dil = i18n.resolvedLanguage ?? i18n.language;
  const [liste, setListe] = useState<CopKutusuTalebi[]>([]);
  const [arama, setArama] = useState('');
  const [yukleniyor, setYukleniyor] = useState(true);
  const [hata, setHata] = useState<unknown>(null);
  const [islem, setIslem] = useState<Islem | null>(null);
  const [calisiyor, setCalisiyor] = useState(false);
  const [satirHatasi, setSatirHatasi] = useState<SatirHatasi | null>(null);
  const [basariKodu, setBasariKodu] = useState<string | null>(null);
  const [basariSayisi, setBasariSayisi] = useState<number | null>(null);
  const [atlananlar, setAtlananlar] = useState<TopluGeriYuklemeAtlanan[]>([]);
  const [seciliIds, setSeciliIds] = useState<Set<number>>(new Set());
  const [topluIslem, setTopluIslem] = useState<'secili' | 'hepsi' | 'geriYukle' | null>(null);
  const [sayfa, setSayfa] = useState(1);
  const dialogRef = useRef<HTMLDivElement>(null);
  const calisiyorRef = useRef(false);

  useEffect(() => {
    calisiyorRef.current = calisiyor;
  }, [calisiyor]);

  useEffect(() => {
    if (!kullanici) {
      return;
    }
    let iptal = false;
    const zamanlayici = setTimeout(async () => {
      setYukleniyor(true);
      setHata(null);
      try {
        const sonuc = await silinenTalepleriGetir(arama);
        if (!iptal) {
          setListe(sonuc);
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
  }, [arama, kullanici, degisimSayaci]);

  useEffect(() => {
    setSayfa(1);
  }, [arama]);

  const toplamSayfa = Math.max(1, Math.ceil(liste.length / SAYFA_BOYUTU));
  const gecerliSayfa = Math.min(sayfa, toplamSayfa);

  useEffect(() => {
    if (sayfa > toplamSayfa) {
      setSayfa(toplamSayfa);
    }
  }, [sayfa, toplamSayfa]);

  useEffect(() => {
    const mevcutIds = new Set(liste.map((t) => t.id));
    setSeciliIds((onceki) => {
      if (onceki.size === 0) {
        return onceki;
      }
      let degisti = false;
      const yeni = new Set<number>();
      onceki.forEach((id) => {
        if (mevcutIds.has(id)) {
          yeni.add(id);
        } else {
          degisti = true;
        }
      });
      return degisti ? yeni : onceki;
    });
  }, [liste]);

  const gorunenListe = useMemo(() => {
    const bas = (gecerliSayfa - 1) * SAYFA_BOYUTU;
    return liste.slice(bas, bas + SAYFA_BOYUTU);
  }, [liste, gecerliSayfa]);

  const sayfaTumSecili =
    gorunenListe.length > 0 && gorunenListe.every((t) => seciliIds.has(t.id));

  const islemKapat = useCallback(() => {
    if (!calisiyorRef.current) {
      setIslem(null);
    }
  }, []);

  const toggleSecili = useCallback((id: number) => {
    setSeciliIds((onceki) => {
      const yeni = new Set(onceki);
      if (yeni.has(id)) yeni.delete(id);
      else yeni.add(id);
      return yeni;
    });
  }, []);

  const tumunuSec = useCallback(() => {
    setSeciliIds((onceki) => {
      const yeni = new Set(onceki);
      if (sayfaTumSecili) {
        gorunenListe.forEach((t) => yeni.delete(t.id));
      } else {
        gorunenListe.forEach((t) => yeni.add(t.id));
      }
      return yeni;
    });
  }, [gorunenListe, sayfaTumSecili]);

  async function topluOnayla() {
    if (calisiyor || !topluIslem) return;
    setCalisiyor(true);
    setHata(null);
    setBasariKodu(null);
    setAtlananlar([]);
    try {
      if (topluIslem === 'geriYukle') {
        const hedefler = [...seciliIds];
        const sonuc = await talepleriTopluGeriYukle(hedefler);
        const atlananIds = new Set(sonuc.atlananlar.map((a) => a.id));
        setListe((mevcut) => mevcut.filter((t) => !seciliIds.has(t.id) || atlananIds.has(t.id)));
        setSeciliIds(new Set());
        setTopluIslem(null);
        if (sonuc.geriYuklenen > 0) {
          setBasariKodu('copKutusu.seciliGeriYuklendi');
          setBasariSayisi(sonuc.geriYuklenen);
        }
        setAtlananlar(sonuc.atlananlar);
      } else if (topluIslem === 'hepsi') {
        await talepleriHepsiniKaliciSil();
        setBasariKodu('copKutusu.hepsiSilindi');
        setBasariSayisi(null);
        setListe([]);
        setSeciliIds(new Set());
        setTopluIslem(null);
      } else {
        const adet = seciliIds.size;
        await talepleriKaliciSil([...seciliIds]);
        setBasariKodu('copKutusu.seciliSilindi');
        setBasariSayisi(adet);
        setListe((mevcut) => mevcut.filter((t) => !seciliIds.has(t.id)));
        setSeciliIds(new Set());
        setTopluIslem(null);
      }
    } catch (e) {
      setHata(e);
    } finally {
      setCalisiyor(false);
    }
  }

  useEffect(() => {
    if (!islem) {
      return;
    }
    const oncekiOdak = document.activeElement as HTMLElement | null;
    const dialog = dialogRef.current;
    dialog?.querySelector<HTMLButtonElement>('button:not([disabled])')?.focus();

    function tusOlayi(olay: KeyboardEvent) {
      if (olay.key === 'Escape') {
        olay.preventDefault();
        if (!calisiyorRef.current) {
          setIslem(null);
        }
        return;
      }
      if (olay.key !== 'Tab' || !dialog) {
        return;
      }
      const odaklanabilir = Array.from(
        dialog.querySelectorAll<HTMLElement>(
          'button:not([disabled]), [href], input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])',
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

    document.addEventListener('keydown', tusOlayi);
    return () => {
      document.removeEventListener('keydown', tusOlayi);
      oncekiOdak?.focus();
    };
  }, [islem]);

  async function islemiOnayla() {
    if (!islem || !kullanici || calisiyor) {
      return;
    }
    const secili = islem;
    setCalisiyor(true);
    setSatirHatasi(null);
    setBasariKodu(null);
    try {
      if (secili.tur === 'geriYukle') {
        await talebiGeriYukle(secili.talep.id);
        setBasariKodu('copKutusu.geriYuklendi');
      } else {
        await talebiKaliciSil(secili.talep.id);
        setBasariKodu('copKutusu.kaliciSilindi');
      }
      setListe((mevcut) => mevcut.filter((talep) => talep.id !== secili.talep.id));
      setIslem(null);
    } catch (e) {
      setSatirHatasi({ id: secili.talep.id, hata: e });
      setIslem(null);
    } finally {
      setCalisiyor(false);
    }
  }

  const admin = kullanici?.rol === 'ADMIN';
  const geriYuklenebilir = (talep: CopKutusuTalebi) =>
    admin ||
    (kullanici !== null && (talep.silenId === kullanici.id || talep.talepEdenId === kullanici.id));

  return (
    <div className="sayfa">
      <div className="sayfa-baslik">
        <div>
          <h1>{t('copKutusu.baslik')}</h1>
          <p className="soluk">{t('copKutusu.altBaslik')}</p>
        </div>
        <Link to="/" className="dugme ikincil">
          {t('copKutusu.taleplereGit')}
        </Link>
      </div>

      {liste.length > 0 && (
        <div className="cop-islem-cubugu">
          <label className="secim-etiketi">
            <input
              type="checkbox"
              checked={sayfaTumSecili}
              onChange={tumunuSec}
              aria-label={t('copKutusu.tumunuSec')}
            />
            {t('copKutusu.tumunuSec')}
          </label>
          <span className="secim-sayisi">
            {t('copKutusu.seciliSayi', { count: seciliIds.size })}
          </span>
          <div className="cop-secilen-buton-bloklari">
            <button
              type="button"
              className="dugme"
              disabled={calisiyor || seciliIds.size === 0}
              onClick={() => setTopluIslem('geriYukle')}
            >
              {t('copKutusu.secilenleriGeriYukle')}
            </button>
            {admin && (
              <>
                <button
                  type="button"
                  className={`dugme ${seciliIds.size > 0 ? 'tehlike' : ''}`}
                  disabled={calisiyor || seciliIds.size === 0}
                  onClick={() => setTopluIslem('secili')}
                >
                  {t('copKutusu.seciliOlanlariSil')}
                </button>
                <button
                  type="button"
                  className="dugme tehlikeli"
                  disabled={calisiyor || seciliIds.size === 0}
                  onClick={() => setTopluIslem('hepsi')}
                >
                  {t('copKutusu.hepsiniSil')}
                </button>
              </>
            )}
          </div>
        </div>
      )}

      <div className="filtreler cop-filtre">
        <input
          type="search"
          value={arama}
          onChange={(e) => setArama(e.target.value)}
          placeholder={t('copKutusu.aramaPlaceholder')}
          aria-label={t('copKutusu.aramaAria')}
          />
        </div>

      <p className="sonuc-sayisi">
        {yukleniyor ? t('copKutusu.yukleniyor') : t('copKutusu.sonuc', { count: liste.length })}
      </p>

      {basariKodu && (
        <div className="uyari uyari-basari">
          {t(basariKodu, basariSayisi !== null ? { count: basariSayisi } : undefined)}{' '}
          <Link to="/">{t('copKutusu.taleplereGit')}</Link>
        </div>
      )}

      {hata !== null && <div className="uyari uyari-hata">{hataMetni(hata, t)}</div>}

      {atlananlar.length > 0 && (
        <div className="uyari uyari-hata">
          <p>{t('copKutusu.topluGeriYukleAtlanan', { count: atlananlar.length })}</p>
          <ul>
            {atlananlar.map((a) => (
              <li key={a.id}>
                #{a.id} {a.baslik ? `(${a.baslik}) ` : ''}— {a.neden}
              </li>
            ))}
          </ul>
        </div>
      )}

      {!yukleniyor && hata === null && liste.length === 0 && (
        <div className="bos-durum">
          <h2>{t('copKutusu.bosBaslik')}</h2>
          <p>{arama.trim() ? t('copKutusu.bosAramaMetin') : t('copKutusu.bosMetin')}</p>
        </div>
      )}

      <div className="cop-liste">
        {gorunenListe.map((talep) => (
          <article key={talep.id} className={`cop-kart ${aciliyetSinifi(talep.aciliyet)}`}>
            <label className="cop-secim">
              <input
                type="checkbox"
                checked={seciliIds.has(talep.id)}
                onChange={() => toggleSecili(talep.id)}
                aria-label={t('copKutusu.talebiSec', { baslik: talep.baslik })}
              />
            </label>
            <div className="cop-ust">
              <div className="rozet-satiri">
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
              <span className="cop-tarih">{tarihBicimle(talep.silinmeTarihi, dil)}</span>
            </div>

            <h2>{talep.baslik}</h2>
            <p className="cop-aciklama">{talep.aciklama}</p>

            <dl className="cop-bilgi">
              <div>
                <dt>{t('copKutusu.talepEden')}</dt>
                <dd>{talep.talepEdenAd}</dd>
              </div>
              <div>
                <dt>{t('copKutusu.birim')}</dt>
                <dd>{talep.birim}</dd>
              </div>
              <div>
                <dt>{t('copKutusu.kategori')}</dt>
                <dd>{t(`kategori.${talep.kategori}`, { defaultValue: talep.kategori })}</dd>
              </div>
              <div>
                <dt>{t('copKutusu.silinmeTarihi')}</dt>
                <dd>{tarihBicimle(talep.silinmeTarihi, dil) ?? t('genel.bosDeger')}</dd>
              </div>
              <div>
                <dt>{t('copKutusu.silen')}</dt>
                <dd>{talep.silenAd ?? t('genel.bosDeger')}</dd>
              </div>
              <div>
                <dt>{t('copKutusu.olusturulma')}</dt>
                <dd>{tarihBicimle(talep.createdAt, dil) ?? t('genel.bosDeger')}</dd>
              </div>
              <div>
                <dt>{t('copKutusu.tahminiTutar')}</dt>
                <dd>{tutarBicimle(talep.tutarTahmini, dil) ?? t('genel.bosDeger')}</dd>
              </div>
            </dl>

            {satirHatasi?.id === talep.id && (
              <div className="uyari uyari-hata">{hataMetni(satirHatasi.hata, t)}</div>
            )}

            <div className="cop-aksiyonlar">
              {geriYuklenebilir(talep) && (
                <button
                  type="button"
                  className="dugme"
                  onClick={() => {
                    setSatirHatasi(null);
                    setIslem({ tur: 'geriYukle', talep });
                  }}
                >
                  {t('copKutusu.geriYukle')}
                </button>
              )}
              {admin && (
                <button
                  type="button"
                  className="dugme tehlike"
                  onClick={() => {
                    setSatirHatasi(null);
                    setIslem({ tur: 'kaliciSil', talep });
                  }}
                >
                  {t('copKutusu.kaliciSil')}
                </button>
              )}
            </div>
          </article>
        ))}
      </div>

      <Sayfalama
        sayfa={gecerliSayfa}
        toplamKayit={liste.length}
        sayfaBoyutu={SAYFA_BOYUTU}
        onSayfaDegis={setSayfa}
      />

      {islem && (
        <div className="silme-dialog-arka" role="presentation" onClick={islemKapat}>
          <div
            ref={dialogRef}
            className="silme-dialog"
            role="dialog"
            aria-modal="true"
            aria-labelledby="cop-dialog-baslik"
            aria-describedby="cop-dialog-metin"
            onClick={(e) => e.stopPropagation()}
          >
            <h2 id="cop-dialog-baslik">
              {islem.tur === 'geriYukle'
                ? t('copKutusu.geriYukleDialogBaslik')
                : t('copKutusu.kaliciSilDialogBaslik')}
            </h2>
            <p id="cop-dialog-metin">
              {t(
                islem.tur === 'geriYukle'
                  ? 'copKutusu.geriYukleDialogMetin'
                  : 'copKutusu.kaliciSilDialogMetin',
                { baslik: islem.talep.baslik },
              )}
            </p>
            {islem.tur === 'kaliciSil' && (
              <p className="cop-tehlike-uyari">{t('copKutusu.kaliciSilUyari')}</p>
            )}
            <div className="silme-dialog-aksiyonlari cop-dialog-aksiyonlari">
              <button
                type="button"
                className="dugme ikincil"
                disabled={calisiyor}
                onClick={() => setIslem(null)}
              >
                {t('copKutusu.vazgec')}
              </button>
              <button
                type="button"
                className={islem.tur === 'kaliciSil' ? 'dugme tehlike' : 'dugme'}
                disabled={calisiyor}
                onClick={islemiOnayla}
              >
                {calisiyor
                  ? islem.tur === 'geriYukle'
                    ? t('copKutusu.geriYukleniyor')
                    : t('copKutusu.kaliciSiliniyor')
                  : islem.tur === 'geriYukle'
                    ? t('copKutusu.geriYukleOnay')
                    : t('copKutusu.kaliciSilOnay')}
              </button>
            </div>
          </div>
        </div>
      )}

      {topluIslem && (
        <div className="silme-dialog-arka" role="presentation" onClick={() => setTopluIslem(null)}>
          <div
            ref={dialogRef}
            className="silme-dialog"
            role="dialog"
            aria-modal="true"
            aria-labelledby="cop-toplu-dialog-baslik"
            aria-describedby="cop-toplu-dialog-metin"
            onClick={(e) => e.stopPropagation()}
          >
            <h2 id="cop-toplu-dialog-baslik">
              {topluIslem === 'geriYukle'
                ? t('copKutusu.topluGeriYukleDialogBaslik')
                : topluIslem === 'secili'
                ? t('copKutusu.topluSeciliDialogBaslik')
                : t('copKutusu.topluHepsiDialogBaslik')}
            </h2>
            <p id="cop-toplu-dialog-metin">
              {topluIslem === 'geriYukle'
                ? t('copKutusu.topluGeriYukleDialogMetin', {
                    count: seciliIds.size,
                  })
                : topluIslem === 'secili'
                ? t('copKutusu.topluSeciliDialogMetin', {
                    count: seciliIds.size,
                  })
                : t('copKutusu.topluHepsiDialogMetin')}
            </p>
            {topluIslem === 'hepsi' && (
              <p className="cop-tehlike-uyari">{t('copKutusu.topluHepsiUyari')}</p>
            )}
            <div className="silme-dialog-aksiyonlari cop-dialog-aksiyonlari">
              <button
                type="button"
                className="dugme ikincil"
                disabled={calisiyor}
                onClick={() => setTopluIslem(null)}
              >
                {t('copKutusu.vazgec')}
              </button>
              <button
                type="button"
                className={topluIslem === 'geriYukle' ? 'dugme' : 'dugme tehlikeli'}
                disabled={calisiyor || ((topluIslem === 'secili' || topluIslem === 'geriYukle') && seciliIds.size === 0)}
                onClick={topluOnayla}
              >
                {calisiyor
                  ? topluIslem === 'geriYukle'
                    ? t('copKutusu.geriYukleniyor')
                    : t('copKutusu.siliniyor')
                  : topluIslem === 'geriYukle'
                  ? t('copKutusu.topluGeriYukleOnay')
                  : topluIslem === 'secili'
                  ? t('copKutusu.topluSeciliOnay')
                  : t('copKutusu.topluHepsiOnay')}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
