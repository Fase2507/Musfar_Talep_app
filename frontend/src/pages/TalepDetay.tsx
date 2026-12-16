import { useEffect, useState } from 'react';
import type { ChangeEvent, FormEvent } from 'react';
import { useTranslation } from 'react-i18next';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import {
  satinAlmaEsigiGetir,
  talebiIkinciOnayla,
  talebiOnayla,
  talebiReddet,
  talebiSil,
  talepGetir,
  talepGuncelle,
} from '../api';
import { useKimlik } from '../auth';
import { fotoyuHazirla, mobilMi } from '../camera';
import { DurumEtiketi } from '../components/DurumEtiketi';
import { OnayPenceresi } from '../components/OnayPenceresi';
import { TokyleGorsel } from '../components/TokyleGorsel';
import { hataMetni } from '../hata';
import {
  ACILIYET_KODLARI,
  KATEGORI_KODLARI,
  tarihBicimle,
  tutarBicimle,
  VARSAYILAN_SATIN_ALMA_ESIGI,
} from '../types';
import type { Talep, TalepGuncellemeIstegi } from '../types';

export function TalepDetay() {
  const { t, i18n } = useTranslation();
  const { id } = useParams();
  const navigate = useNavigate();
  const konum = useLocation();
  const { kullanici } = useKimlik();
  const dil = i18n.resolvedLanguage ?? i18n.language;
  const mobil = mobilMi();
  const [talep, setTalep] = useState<Talep | null>(null);
  const [yukleniyor, setYukleniyor] = useState(true);
  const [yuklemeHatasi, setYuklemeHatasi] = useState<unknown>(null);
  const [onayNotu, setOnayNotu] = useState('');
  const [redGerekcesi, setRedGerekcesi] = useState('');
  const [ikinciOnayNotu, setIkinciOnayNotu] = useState('');
  const [islemde, setIslemde] = useState(false);
  const [islemHatasi, setIslemHatasi] = useState<unknown>(null);
  const [basariKodu, setBasariKodu] = useState<string | null>(null);
  const [silmeOnayi, setSilmeOnayi] = useState(false);
  const [siliniyor, setSiliniyor] = useState(false);
  const [kararPenceresi, setKararPenceresi] = useState<'onay' | 'red' | 'ikinciOnay' | null>(null);
  const [esik, setEsik] = useState(VARSAYILAN_SATIN_ALMA_ESIGI);
  const [duzenlemeAcik, setDuzenlemeAcik] = useState(false);
  const [duzenleniyor, setDuzenleniyor] = useState(false);
  const [duzenlemeFoto, setDuzenlemeFoto] = useState<File | null>(null);
  const [fotoOnayUrl, setFotoOnayUrl] = useState<string | null>(null);
  const [fotoKaldir, setFotoKaldir] = useState(false);
  const [fotoHatasi, setFotoHatasi] = useState<string | null>(null);

  const bildirim = konum.state as { basari?: string; mukerrer?: boolean } | null;

  useEffect(() => {
    satinAlmaEsigiGetir()
      .then((sonuc) => setEsik(sonuc.deger))
      .catch(() => setEsik(VARSAYILAN_SATIN_ALMA_ESIGI));
  }, []);

  useEffect(() => {
    let iptal = false;
    if (!id) {
      setYuklemeHatasi('detay.bulunamadi');
      setYukleniyor(false);
      return;
    }
    talepGetir(id)
      .then((sonuc) => {
        if (!iptal) {
          setTalep(sonuc);
        }
      })
      .catch((e: unknown) => {
        if (!iptal) {
          setYuklemeHatasi(e);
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
  }, [id]);

  useEffect(() => {
    return () => {
      if (fotoOnayUrl) {
        URL.revokeObjectURL(fotoOnayUrl);
      }
    };
  }, [fotoOnayUrl]);

  function onaylaIste() {
    if (!talep || !kullanici || islemde) {
      return;
    }
    if (onayNotu.trim().length > 500) {
      setIslemHatasi('detay.hataOnayNotuUzun');
      return;
    }
    setIslemHatasi(null);
    setBasariKodu(null);
    setKararPenceresi('onay');
  }

  async function onayla() {
    if (!talep || !kullanici || islemde || kararPenceresi !== 'onay') {
      return;
    }
    setIslemde(true);
    setIslemHatasi(null);
    setBasariKodu(null);
    try {
      const guncel = await talebiOnayla(talep.id, onayNotu.trim());
      setTalep(guncel);
      setOnayNotu('');
      setBasariKodu('detay.onaylandi');
    } catch (e) {
      setIslemHatasi(e);
    } finally {
      setKararPenceresi(null);
      setIslemde(false);
    }
  }

  function reddetIste() {
    if (!talep || !kullanici || islemde) {
      return;
    }
    const temizGerekce = redGerekcesi.trim();
    if (temizGerekce.length < 5) {
      setIslemHatasi('detay.hataRedKisa');
      return;
    }
    if (temizGerekce.length > 500) {
      setIslemHatasi('detay.hataRedUzun');
      return;
    }
    setIslemHatasi(null);
    setBasariKodu(null);
    setKararPenceresi('red');
  }

  async function reddet() {
    if (!talep || !kullanici || islemde || kararPenceresi !== 'red') {
      return;
    }
    setIslemde(true);
    setIslemHatasi(null);
    setBasariKodu(null);
    try {
      const guncel = await talebiReddet(talep.id, redGerekcesi.trim());
      setTalep(guncel);
      setRedGerekcesi('');
      setBasariKodu('detay.reddedildi');
    } catch (e) {
      setIslemHatasi(e);
    } finally {
      setKararPenceresi(null);
      setIslemde(false);
    }
  }

  function ikinciOnayIste() {
    if (!talep || !kullanici || islemde) {
      return;
    }
    if (ikinciOnayNotu.trim().length > 500) {
      setIslemHatasi('detay.hataOnayNotuUzun');
      return;
    }
    setIslemHatasi(null);
    setBasariKodu(null);
    setKararPenceresi('ikinciOnay');
  }

  async function ikinciOnay() {
    if (!talep || !kullanici || islemde || kararPenceresi !== 'ikinciOnay') {
      return;
    }
    setIslemde(true);
    setIslemHatasi(null);
    setBasariKodu(null);
    try {
      const guncel = await talebiIkinciOnayla(talep.id, ikinciOnayNotu.trim());
      setTalep(guncel);
      setIkinciOnayNotu('');
      setBasariKodu('detay.ikinciOnayVerildi');
    } catch (e) {
      setIslemHatasi(e);
    } finally {
      setKararPenceresi(null);
      setIslemde(false);
    }
  }

  async function sil() {
    if (!talep || !kullanici || siliniyor) {
      return;
    }
    setSiliniyor(true);
    setIslemHatasi(null);
    try {
      await talebiSil(talep.id);
      navigate('/', { state: { basari: 'detay.silindi', baslik: talep.baslik } });
    } catch (e) {
      setIslemHatasi(e);
      setSilmeOnayi(false);
    } finally {
      setSiliniyor(false);
    }
  }

  function fotoOnizlemeTemizle() {
    if (fotoOnayUrl) {
      URL.revokeObjectURL(fotoOnayUrl);
    }
    setFotoOnayUrl(null);
  }

  function duzenlemeFotoSec(olay: ChangeEvent<HTMLInputElement>) {
    void duzenlemeFotoHazirla(olay);
  }

  async function duzenlemeFotoHazirla(olay: ChangeEvent<HTMLInputElement>) {
    const secilen = olay.target.files?.[0] ?? null;
    setFotoHatasi(null);
    if (!secilen) {
      setDuzenlemeFoto(null);
      fotoOnizlemeTemizle();
      return;
    }
    const sonuc = await fotoyuHazirla(secilen);
    if (sonuc.durum === 'hata') {
      setFotoHatasi(sonuc.mesaj);
      setDuzenlemeFoto(null);
      fotoOnizlemeTemizle();
      olay.target.value = '';
      return;
    }
    setDuzenlemeFoto(sonuc.dosya);
    if (fotoOnayUrl) {
      URL.revokeObjectURL(fotoOnayUrl);
    }
    setFotoOnayUrl(URL.createObjectURL(sonuc.dosya));
  }

  async function duzenlemeKaydet(olay: FormEvent<HTMLFormElement>) {
    olay.preventDefault();
    if (!talep || duzenleniyor) {
      return;
    }
    const veri = new FormData(olay.currentTarget);
    const baslik = String(veri.get('baslik') ?? '').trim();
    const aciklama = String(veri.get('aciklama') ?? '').trim();
    const kategori = String(veri.get('kategori') ?? '');
    const miktar = Number(veri.get('miktar'));
    if (baslik.length < 3 || aciklama.length < 5 || !kategori ||
        !Number.isFinite(miktar) || miktar < 1) {
      setIslemHatasi('duzenleme.hataAlanlar');
      return;
    }
    const aciliyet = String(veri.get('aciliyet') ?? '');
    setDuzenleniyor(true);
    setIslemHatasi(null);
    try {
      let guncel: Talep;
      if (duzenlemeFoto || fotoKaldir) {
        const formData = new FormData();
        formData.set('baslik', baslik);
        formData.set('aciklama', aciklama);
        formData.set('kategori', kategori);
        formData.set('miktar', String(miktar));
        formData.set('aciliyet', aciliyet);
        if (duzenlemeFoto) {
          formData.append('foto', duzenlemeFoto);
        }
        if (fotoKaldir) {
          formData.set('fotoKaldir', 'true');
        }
        guncel = await talepGuncelle(talep.id, formData);
      } else {
        const istek = {
          baslik,
          aciklama,
          kategori,
          miktar,
          aciliyet,
        } as TalepGuncellemeIstegi;
        guncel = await talepGuncelle(talep.id, istek);
      }
      setTalep(guncel);
      setDuzenlemeAcik(false);
      setBasariKodu('duzenleme.guncellendi');
    } catch (e) {
      setIslemHatasi(e);
    } finally {
      setDuzenleniyor(false);
    }
  }

  if (yukleniyor) {
    return <p className="soluk">{t('detay.yukleniyor')}</p>;
  }

  if (yuklemeHatasi !== null || !talep) {
    return (
      <div className="bos-durum">
        <h2>{t('detay.acilamadi')}</h2>
        <p>{yuklemeHatasi !== null ? hataMetni(yuklemeHatasi, t) : t('detay.bulunamadi')}</p>
        <Link to="/" className="dugme">
          {t('detay.taleplereDon')}
        </Link>
      </div>
    );
  }

  const kararVerilebilir =
    kullanici !== null &&
    (talep.durum === 'YENI' || talep.durum === 'ONAY_BEKLIYOR') &&
    (kullanici.rol === 'ADMIN' ||
      (kullanici.rol === 'BIRIM_AMIRI' && kullanici.birim === talep.birim));
  const ikinciOnayVerilebilir =
    kullanici !== null &&
    kullanici.rol === 'ADMIN' &&
    talep.durum === 'ONAYLANDI' &&
    !talep.satinAlindiMi &&
    talep.onay2Id === null &&
    (talep.tutarTahmini ?? 0) >= esik;
  const duzenlenebilir =
    kullanici !== null &&
    talep.talepEdenId === kullanici.id &&
    talep.durum === 'YENI';
  const kararHedefi = kararVerilebilir ? 'karar-paneli' : 'ikinci-onay-paneli';
  const kararBilgisiVar = talep.kararVerenAd !== null || talep.kararTarihi !== null;
  const yoneticiOnayTarihi = talep.etkinAmirOnayTarihi ?? talep.amirOnayTarihi;
  const yoneticiOnayNotu = talep.etkinAmirOnayNotu ?? talep.amirOnayNotu;
  const yoneticiOnayiVar = yoneticiOnayTarihi != null
    || (yoneticiOnayNotu != null && yoneticiOnayNotu.trim() !== '')
    || talep.etkinAmirOnayVerenAd != null;
  const satinAlmaGecmisiVar = talep.satinAlmaTarihi !== null || talep.satinAlanAd !== null;
  const teslimGecmisiVar = talep.teslimTarihi !== null || talep.teslimEdenAd !== null;
  const gecmisVar = yoneticiOnayiVar || satinAlmaGecmisiVar || teslimGecmisiVar;
  const silinebilir =
    kullanici !== null &&
    (kullanici.rol === 'ADMIN' ||
      (talep.durum === 'YENI' &&
        (kullanici.rol === 'SATIN_ALMA' || talep.talepEdenId === kullanici.id)));
  const silmeNedeni =
    kullanici !== null && kullanici.rol !== 'ADMIN' && !silinebilir
      ? talep.durum !== 'YENI'
        ? talep.durum === 'ONAYLANDI'
          ? t('detay.silmeNedeniOnaylandi')
          : t('detay.silmeNedeniDurum', {
              durum: t(`durum.${talep.durum}`, { defaultValue: talep.durum }),
            })
        : t('detay.silmeNedeniBaskasi')
      : null;

  return (
    <div className="sayfa dar">
      <Link to="/" className="geri-baglanti">
        {t('detay.geri')}
      </Link>

      <div className="detay-baslik">
        <div>
          <div className="rozet-satiri">
            <span className={`kategori-etiketi kategori-${talep.kategori.toLowerCase()}`}>
              {t(`kategori.${talep.kategori}`, { defaultValue: talep.kategori })}
            </span>
            <DurumEtiketi durum={talep.durum} />
          </div>
          <h1>{talep.baslik}</h1>
          <p className="soluk">
            {talep.talepEdenAd} • {talep.birim} • {tarihBicimle(talep.createdAt, dil)}
          </p>
        </div>
        <div className="detay-aksiyonlar">
          {(kararVerilebilir || ikinciOnayVerilebilir) && (
            <button
              type="button"
              className="dugme ikincil"
              onClick={() => document.getElementById(kararHedefi)?.scrollIntoView({ behavior: 'smooth', block: 'start' })}
            >
              {t('detay.kararaGit')}
            </button>
          )}
          {duzenlenebilir && (
            <button
              type="button"
              className="dugme ikincil"
              onClick={() => {
                setIslemHatasi(null);
                setBasariKodu(null);
                setFotoHatasi(null);
                setDuzenlemeAcik(true);
              }}
            >
              {t('duzenleme.baslik')}
            </button>
          )}
          {silinebilir && (
            <button
              type="button"
              className="dugme tehlike"
              onClick={() => {
                setIslemHatasi(null);
                setSilmeOnayi(true);
              }}
            >
              {t('detay.silButon')}
            </button>
          )}
        </div>
      </div>

      {silmeNedeni && (
        <div className="uyari uyari-bilgi silme-nedeni">
          <strong>{t('detay.silmeNedeniBaslik')}</strong>
          <span>{silmeNedeni}</span>
        </div>
      )}

      {bildirim?.basari && (
        <div className="uyari uyari-basari">{t(bildirim.basari, { id: talep.id })}</div>
      )}
      {bildirim?.mukerrer && (
        <div className="uyari uyari-bilgi">{t('talep.mukerrerUyarisi')}</div>
      )}

      <div className="detay-izgara">
        <section className="detay-kart">
          <h2>{t('detay.aciklama')}</h2>
          <p className="aciklama-metni">{talep.aciklama}</p>

          {talep.fotoUrl ? (
            <figure className="detay-foto">
              <TokyleGorsel url={talep.fotoUrl} alt={talep.fotoAdi ?? t('genel.fotoAlt')} />
              <figcaption>{talep.fotoAdi ?? t('genel.fotoAlt')}</figcaption>
            </figure>
          ) : (
            <p className="foto-yok-notu">{t('detay.fotoYok')}</p>
          )}
        </section>

        <aside className="detay-kart">
          <h2>{t('detay.bilgiler')}</h2>
          <dl className="bilgi-listesi">
            <div>
              <dt>{t('detay.talepEden')}</dt>
              <dd>{talep.talepEdenAd}</dd>
            </div>
            <div>
              <dt>{t('detay.birim')}</dt>
              <dd>{talep.birim}</dd>
            </div>
            <div>
              <dt>{t('detay.kategori')}</dt>
              <dd>{t(`kategori.${talep.kategori}`, { defaultValue: talep.kategori })}</dd>
            </div>
            <div>
              <dt>{t('detay.miktar')}</dt>
              <dd>{talep.miktar ?? t('genel.bosDeger')}</dd>
            </div>
            <div>
              <dt>{t('detay.aciliyet')}</dt>
              <dd>
                {talep.aciliyet
                  ? t(`aciliyet.${talep.aciliyet}`, { defaultValue: talep.aciliyet })
                  : t('genel.bosDeger')}
              </dd>
            </div>
            <div>
              <dt>{t('detay.olusturulma')}</dt>
              <dd>{tarihBicimle(talep.createdAt, dil) ?? t('genel.bosDeger')}</dd>
            </div>
            <div>
              <dt>{t('detay.sonGuncelleme')}</dt>
              <dd>{tarihBicimle(talep.updatedAt, dil) ?? t('genel.bosDeger')}</dd>
            </div>
          </dl>
        </aside>
      </div>


      {basariKodu && <div className="uyari uyari-basari">{t(basariKodu)}</div>}
      {islemHatasi !== null && <div className="uyari uyari-hata">{hataMetni(islemHatasi, t)}</div>}

      {kararBilgisiVar && (
        <section className="detay-kart">
          <h2>{t('detay.kararBilgisi')}</h2>
          <dl className="bilgi-listesi">
            <div>
              <dt>{talep.durum === 'REDDEDILDI' ? t('detay.reddeden') : t('detay.onaylayan')}</dt>
              <dd>{talep.kararVerenAd ?? t('genel.bosDeger')}</dd>
            </div>
            <div>
              <dt>{t('detay.kararTarihi')}</dt>
              <dd>{tarihBicimle(talep.kararTarihi, dil) ?? t('genel.bosDeger')}</dd>
            </div>
            {talep.kararNotu && (
              <div>
                <dt>{t('detay.not')}</dt>
                <dd>{talep.kararNotu}</dd>
              </div>
            )}
            {talep.redGerekcesi && (
              <div>
                <dt>{t('detay.gerekce')}</dt>
                <dd>{talep.redGerekcesi}</dd>
              </div>
            )}
            {talep.onay2Id !== null && (
              <>
                <div>
                  <dt>{t('detay.ikinciOnayVeren')}</dt>
                  <dd>{talep.onay2Ad ?? t('genel.bosDeger')}</dd>
                </div>
                <div>
                  <dt>{t('detay.ikinciOnayTarihi')}</dt>
                  <dd>{tarihBicimle(talep.onay2Tarihi, dil) ?? t('genel.bosDeger')}</dd>
                </div>
                {talep.onay2Notu && (
                  <div>
                    <dt>{t('detay.ikinciOnayNotu')}</dt>
                    <dd>{talep.onay2Notu}</dd>
                  </div>
                )}
              </>
            )}
          </dl>
        </section>
      )}

      {gecmisVar && (
        <section className="detay-kart">
          <h2>{t('detay.gecmis')}</h2>
          <dl className="bilgi-listesi">
            {yoneticiOnayiVar && (
              <>
                {talep.etkinAmirOnayVerenAd && (
                  <div>
                    <dt>{t('detay.yoneticiOnayVeren')}</dt>
                    <dd>{talep.etkinAmirOnayVerenAd}</dd>
                  </div>
                )}
                <div>
                  <dt>{t('detay.yoneticiOnayTarihi')}</dt>
                  <dd>{tarihBicimle(yoneticiOnayTarihi, dil) ?? t('genel.bosDeger')}</dd>
                </div>
                {yoneticiOnayNotu && (
                  <div>
                    <dt>{t('detay.yoneticiOnayNotu')}</dt>
                    <dd>{yoneticiOnayNotu}</dd>
                  </div>
                )}
              </>
            )}
            {satinAlmaGecmisiVar && (
              <>
                <div>
                  <dt>{t('detay.satinAlmaTarihi')}</dt>
                  <dd>{tarihBicimle(talep.satinAlmaTarihi, dil) ?? t('genel.bosDeger')}</dd>
                </div>
                {talep.satinAlanAd && (
                  <div>
                    <dt>{t('detay.satinAlan')}</dt>
                    <dd>{talep.satinAlanAd}</dd>
                  </div>
                )}
              </>
            )}
            {teslimGecmisiVar && (
              <>
                <div>
                  <dt>{t('detay.teslimTarihi')}</dt>
                  <dd>{tarihBicimle(talep.teslimTarihi, dil) ?? t('genel.bosDeger')}</dd>
                </div>
                {talep.teslimEdenAd && (
                  <div>
                    <dt>{t('detay.teslimEden')}</dt>
                    <dd>{talep.teslimEdenAd}</dd>
                  </div>
                )}
              </>
            )}
          </dl>
        </section>
      )}

      {kararVerilebilir && (
        <section className="detay-kart" id="karar-paneli">
          <h2>{t('detay.karar')}</h2>
          <div className="karar-aksiyonlari">
            <div className="karar-blok">
              <label className="alan">
                <span>{t('detay.onayNotuEtiket')}</span>
                <textarea
                  value={onayNotu}
                  maxLength={500}
                  onChange={(e) => setOnayNotu(e.target.value)}
                  placeholder={t('detay.onayNotuPlaceholder')}
                />
              </label>
              <button type="button" className="dugme" disabled={islemde} onClick={onaylaIste}>
                {islemde ? t('detay.isleniyor') : t('detay.onayla')}
              </button>
            </div>

            <div className="karar-ayrac" aria-hidden="true" />

            <div className="karar-blok">
              <label className="alan">
                <span>{t('detay.redGerekcesiEtiket')}</span>
                <textarea
                  value={redGerekcesi}
                  maxLength={500}
                  onChange={(e) => setRedGerekcesi(e.target.value)}
                  placeholder={t('detay.redGerekcesiPlaceholder')}
                />
              </label>
              <button
                type="button"
                className="dugme tehlike"
                disabled={islemde}
                onClick={reddetIste}
              >
                {islemde ? t('detay.isleniyor') : t('detay.reddet')}
              </button>
            </div>
          </div>
        </section>
      )}

      {ikinciOnayVerilebilir && (
        <section className="detay-kart" id="ikinci-onay-paneli">
          <h2>{t('detay.ikinciOnayBaslik')}</h2>
          <p className="soluk">{t('detay.ikinciOnayAciklama', { esik: tutarBicimle(esik, dil) ?? '' })}</p>
          <div className="karar-blok">
            <label className="alan">
              <span>{t('detay.ikinciOnayNotuEtiket')}</span>
              <textarea
                value={ikinciOnayNotu}
                maxLength={500}
                onChange={(e) => setIkinciOnayNotu(e.target.value)}
                placeholder={t('detay.ikinciOnayNotuPlaceholder')}
              />
            </label>
            <button type="button" className="dugme" disabled={islemde} onClick={ikinciOnayIste}>
              {islemde ? t('detay.isleniyor') : t('detay.ikinciOnayButon')}
            </button>
          </div>
        </section>
      )}

      {duzenlemeAcik && (
        <div
          className="silme-dialog-arka"
          role="presentation"
          onClick={() => {
            if (!duzenleniyor) {
              setDuzenlemeAcik(false);
            }
          }}
        >
          <div
            className="silme-dialog talep-duzenleme-dialog"
            role="dialog"
            aria-modal="true"
            aria-labelledby="duzenleme-dialog-basligi"
            onClick={(e) => e.stopPropagation()}
          >
            <h2 id="duzenleme-dialog-basligi">{t('duzenleme.baslik')}</h2>
            <form onSubmit={duzenlemeKaydet} className="form">
              <label className="alan">
                <span>{t('yeni.baslikEtiket')}</span>
                <input name="baslik" defaultValue={talep.baslik} maxLength={120} required />
              </label>
              <label className="alan">
                <span>{t('yeni.aciklamaEtiket')}</span>
                <textarea name="aciklama" defaultValue={talep.aciklama} maxLength={1000} rows={4} required />
              </label>
              <div className="alan-ikili">
                <label className="alan">
                  <span>{t('yeni.kategoriEtiket')}</span>
                  <select name="kategori" defaultValue={talep.kategori}>
                    {KATEGORI_KODLARI.map((kod) => (
                      <option key={kod} value={kod}>{t(`kategori.${kod}`)}</option>
                    ))}
                  </select>
                </label>
              </div>
              <div className="alan-ikili">
                <label className="alan">
                  <span>{t('yeni.aciliyetEtiket')}</span>
                  <select name="aciliyet" defaultValue={talep.aciliyet ?? ''}>
                    <option value="">{t('yeni.aciliyetSeciniz')}</option>
                    {ACILIYET_KODLARI.map((kod) => (
                      <option key={kod} value={kod}>{t(`aciliyet.${kod}`)}</option>
                    ))}
                  </select>
                </label>
                <label className="alan">
                  <span>{t('yeni.miktarEtiket')}</span>
                  <input name="miktar" type="number" min="1" defaultValue={talep.miktar ?? 1} required />
                </label>
              </div>
              <div className="alan">
                <span>{t('duzenleme.fotoEtiket')}</span>
                <div style={{ display: 'flex', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
                  {talep.fotoUrl && (
                    <>
                      <TokyleGorsel
                        url={talep.fotoUrl}
                        alt={talep.fotoAdi ?? t('genel.fotoAlt')}
                        className="duzenleme-foto-kare"
                      />
                      <label style={{ display: 'flex', alignItems: 'center', gap: 6, margin: 0, cursor: 'pointer' }}>
                          <input
                            type="checkbox"
                            checked={fotoKaldir}
                            onChange={(e) => setFotoKaldir(e.target.checked)}
                            style={{ width: 16, height: 16 }}
                          />
                        {t('duzenleme.fotoKaldir')}
                      </label>
                    </>
                  )}
                  {mobil ? (
                    <>
                      <label className="dugme ikincil" style={{ cursor: 'pointer' }}>
                        {t('foto.kameraylaCek')}
                        <input
                          type="file"
                          accept="image/*"
                          capture="environment"
                          onChange={duzenlemeFotoSec}
                          hidden
                        />
                      </label>
                      <label className="dugme ikincil" style={{ cursor: 'pointer' }}>
                        {t('foto.galeridenSec')}
                        <input
                          type="file"
                          accept="image/jpeg,image/png,image/webp"
                          onChange={duzenlemeFotoSec}
                          hidden
                        />
                      </label>
                    </>
                  ) : (
                    <input
                      type="file"
                      accept="image/jpeg,image/png,image/webp"
                      onChange={duzenlemeFotoSec}
                    />
                  )}
                  {fotoOnayUrl && (
                    <img
                      src={fotoOnayUrl}
                      alt={t('genel.fotoAlt')}
                      className="duzenleme-foto-kare"
                    />
                  )}
                </div>
                {fotoHatasi && <span className="hata">{t(fotoHatasi)}</span>}
                <small>{t('yeni.fotoIpucu')}</small>
              </div>
              <div className="silme-dialog-aksiyonlari">
                <button
                  type="button"
                  className="dugme ikincil"
                  disabled={duzenleniyor}
                  onClick={() => setDuzenlemeAcik(false)}
                >
                  {t('detay.vazgec')}
                </button>
                <button type="submit" className="dugme" disabled={duzenleniyor}>
                  {duzenleniyor ? t('detay.isleniyor') : t('duzenleme.kaydet')}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {kararPenceresi !== null && (
        <OnayPenceresi
          baslik={
            kararPenceresi === 'red'
              ? t('detay.redOnayBaslik')
              : kararPenceresi === 'ikinciOnay'
                ? t('detay.ikinciOnayOnayBaslik')
                : t('detay.onayOnayBaslik')
          }
          talepBasligi={talep.baslik}
          tutar={tutarBicimle(talep.tutarTahmini, dil) ?? t('genel.bosDeger')}
          miktar={talep.miktar ?? null}
          aciklama={
            kararPenceresi === 'red'
              ? <span>{t('detay.gerekce')}: {redGerekcesi.trim()}</span>
              : undefined
          }
          onayEtiket={
            kararPenceresi === 'red'
              ? t('detay.reddet')
              : kararPenceresi === 'ikinciOnay'
                ? t('detay.ikinciOnayButon')
                : t('detay.onayla')
          }
          tehlike={kararPenceresi === 'red'}
          isleniyor={islemde}
          onVazgec={() => setKararPenceresi(null)}
          onOnayla={
            kararPenceresi === 'red'
              ? reddet
              : kararPenceresi === 'ikinciOnay'
                ? ikinciOnay
                : onayla
          }
        />
      )}

      {silmeOnayi && (
        <div
          className="silme-dialog-arka"
          role="presentation"
          onClick={() => {
            if (!siliniyor) {
              setSilmeOnayi(false);
            }
          }}
        >
          <div
            className="silme-dialog"
            role="dialog"
            aria-modal="true"
            aria-labelledby="silme-dialog-basligi"
            onClick={(e) => e.stopPropagation()}
          >
            <h2 id="silme-dialog-basligi">{t('detay.silDialogBaslik')}</h2>
            <p>{t('detay.silDialogMetin')}</p>
            <div className="uyari uyari-bilgi karar-baglam">
              <strong>{talep.baslik}</strong>
              <span>{t('detay.sahip')}: {talep.talepEdenAd}</span>
              <span>
                {t('detay.durum')}: {t(`durum.${talep.durum}`, { defaultValue: talep.durum })}
              </span>
            </div>
            <p className="cop-tehlike-uyari">{t('detay.silDialogUyari')}</p>
            <div className="silme-dialog-aksiyonlari">
              <button
                type="button"
                className="dugme ikincil"
                disabled={siliniyor}
                onClick={() => setSilmeOnayi(false)}
              >
                {t('detay.vazgec')}
              </button>
              <button
                type="button"
                className="dugme tehlike"
                disabled={siliniyor}
                onClick={sil}
              >
                {siliniyor ? t('detay.siliniyor') : t('detay.silOnay')}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
