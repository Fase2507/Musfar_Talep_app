import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { talebiIkinciOnayla, talebiOnayla, talebiReddet, talebiSil, talepGetir } from '../api';
import { useKimlik } from '../auth';
import { DurumEtiketi } from '../components/DurumEtiketi';
import { TokyleGorsel } from '../components/TokyleGorsel';
import { hataMetni } from '../hata';
import { tarihBicimle, tutarBicimle } from '../types';
import type { Talep } from '../types';

export function TalepDetay() {
  const { t, i18n } = useTranslation();
  const { id } = useParams();
  const navigate = useNavigate();
  const { kullanici } = useKimlik();
  const dil = i18n.resolvedLanguage ?? i18n.language;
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

  async function onayla() {
    if (!talep || !kullanici || islemde) {
      return;
    }
    if (onayNotu.trim().length > 500) {
      setIslemHatasi('detay.hataOnayNotuUzun');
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
      setIslemde(false);
    }
  }

  async function reddet() {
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
    setIslemde(true);
    setIslemHatasi(null);
    setBasariKodu(null);
    try {
      const guncel = await talebiReddet(talep.id, temizGerekce);
      setTalep(guncel);
      setRedGerekcesi('');
      setBasariKodu('detay.reddedildi');
    } catch (e) {
      setIslemHatasi(e);
    } finally {
      setIslemde(false);
    }
  }

  async function ikinciOnay() {
    if (!talep || !kullanici || islemde) {
      return;
    }
    if (ikinciOnayNotu.trim().length > 500) {
      setIslemHatasi('detay.hataOnayNotuUzun');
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
      navigate('/', { state: { basari: 'detay.silindi' } });
    } catch (e) {
      setIslemHatasi(e);
      setSilmeOnayi(false);
    } finally {
      setSiliniyor(false);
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
    (talep.tutarTahmini ?? 0) >= 5000;
  const kararBilgisiVar = talep.kararVerenAd !== null || talep.kararTarihi !== null;
  const silinebilir =
    kullanici !== null &&
    (kullanici.rol === 'ADMIN' ||
      (talep.talepEdenId === kullanici.id && talep.durum === 'YENI'));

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

      <div className="detay-izgara">
        <section className="detay-kart">
          <h2>{t('detay.aciklama')}</h2>
          <p className="aciklama-metni">{talep.aciklama}</p>

          {talep.fotoUrl && (
            <figure className="detay-foto">
              <TokyleGorsel url={talep.fotoUrl} alt={talep.fotoAdi ?? t('genel.fotoAlt')} />
              <figcaption>{talep.fotoAdi ?? t('genel.fotoAlt')}</figcaption>
            </figure>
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
              <dt>{t('detay.tahminiTutar')}</dt>
              <dd>{tutarBicimle(talep.tutarTahmini, dil) ?? t('genel.bosDeger')}</dd>
            </div>
            <div>
              <dt>{t('detay.tedarikciButce')}</dt>
              <dd>{talep.tedarikciButce?.trim() ? talep.tedarikciButce : t('genel.bosDeger')}</dd>
            </div>
            <div>
              <dt>{t('detay.yorumEksikBilgi')}</dt>
              <dd>{talep.yorumEksikBilgi?.trim() ? talep.yorumEksikBilgi : t('genel.bosDeger')}</dd>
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

      {kararVerilebilir && (
        <section className="detay-kart">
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
              <button type="button" className="dugme" disabled={islemde} onClick={onayla}>
                {islemde ? t('detay.isleniyor') : t('detay.onayla')}
              </button>
            </div>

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
                onClick={reddet}
              >
                {islemde ? t('detay.isleniyor') : t('detay.reddet')}
              </button>
            </div>
          </div>
        </section>
      )}

      {ikinciOnayVerilebilir && (
        <section className="detay-kart">
          <h2>{t('detay.ikinciOnayBaslik')}</h2>
          <p className="soluk">{t('detay.ikinciOnayAciklama')}</p>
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
            <button type="button" className="dugme" disabled={islemde} onClick={ikinciOnay}>
              {islemde ? t('detay.isleniyor') : t('detay.ikinciOnayButon')}
            </button>
          </div>
        </section>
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
