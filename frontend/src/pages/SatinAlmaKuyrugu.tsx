import { useCallback, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link } from 'react-router-dom';
import { useKimlik } from '../auth';
import {
  kuyrukListele,
  kuyrukSirala,
  satinAlmaOzet,
  satinAl,
  teslimEt,
} from '../api';
import { DurumEtiketi } from '../components/DurumEtiketi';
import { hataMetni } from '../hata';
import { aciliyetSinifi, tarihBicimle, tutarBicimle } from '../types';
import type { SatinAlmaOzet, Talep } from '../types';

export function SatinAlmaKuyrugu() {
  const { t, i18n } = useTranslation();
  const { kullanici } = useKimlik();
  const dil = i18n.resolvedLanguage ?? i18n.language;
  const yetkili = kullanici?.rol === 'ADMIN' || kullanici?.rol === 'SATIN_ALMA';

  const [yukleniyor, setYukleniyor] = useState(true);
  const [hata, setHata] = useState<unknown>(null);
  const [durum, setDurum] = useState('');
  const [birimSecim, setBirimSecim] = useState('');
  const [arama, setArama] = useState('');
  const [talepler, setTalepler] = useState<Talep[]>([]);
  const [ozet, setOzet] = useState<SatinAlmaOzet | null>(null);
  const [girdiSiralar, setGirdiSiralar] = useState<Map<number, number>>(new Map());
  const [kaydediliyor, setKaydediliyor] = useState(false);
  const [bildirim, setBildirim] = useState<string | null>(null);

  const yukle = useCallback(async () => {
    if (!yetkili) {
      return;
    }
    setYukleniyor(true);
    setHata(null);
    try {
      const [liste, ozetSonuc] = await Promise.all([
        kuyrukListele({ durum, birim: birimSecim, arama }),
        satinAlmaOzet(),
      ]);
      setTalepler(liste);
      setOzet(ozetSonuc);
      const siralar = new Map<number, number>();
      liste.forEach((talep, index) => {
        siralar.set(talep.id, talep.sira ?? index + 1);
      });
      setGirdiSiralar(siralar);
    } catch (e) {
      setHata(e);
    } finally {
      setYukleniyor(false);
    }
  }, [durum, birimSecim, arama, yetkili]);

  useEffect(() => {
    if (!kullanici) {
      return;
    }
    yukle();
  }, [kullanici, yukle]);

  if (!kullanici || !yetkili) {
    return null;
  }

  const birimler = [...new Set(talepler.map((talep) => talep.birim))].sort();

  const kuyrukDurumu = (talep: Talep): string =>
    talep.durum === 'ONAYLANDI' && !talep.satinAlindiMi ? 'BEKLIYOR' : talep.durum;

  const onayBilgisi = (talep: Talep): string => {
    const bos = t('genel.bosDeger');
    if (talep.teslimEdildiMi) {
      return t('satinAlma.teslimEden', { ad: talep.teslimEdenAd ?? bos });
    }
    if (talep.satinAlindiMi) {
      return t('satinAlma.satinAlan', { ad: talep.satinAlanAd ?? bos });
    }
    const birOnay = t('satinAlma.birOnay', { ad: talep.kararVerenAd ?? bos });
    return talep.onay2Id != null
      ? birOnay + ' \u2022 ' + t('satinAlma.ikinciOnayVar', {
          ad: talep.onay2Ad ?? bos,
          tarih: tarihBicimle(talep.onay2Tarihi, dil) ?? bos,
        })
      : birOnay + ' \u2022 ' + t('satinAlma.ikinciOnayBekleniyor');
  };

  const satinAlOnayla = async (talep: Talep) => {
    if (!window.confirm(t('satinAlma.satinAlOnay'))) {
      return;
    }
    try {
      await satinAl(talep.id);
      setBildirim(t('satinAlma.satinAlindi'));
      setHata(null);
      yukle();
    } catch (e) {
      setHata(e);
    }
  };

  const teslimEtOnayla = async (talep: Talep) => {
    if (!window.confirm(t('satinAlma.teslimEtOnay'))) {
      return;
    }
    try {
      await teslimEt(talep.id);
      setBildirim(t('satinAlma.teslimEdildi'));
      setHata(null);
      yukle();
    } catch (e) {
      setHata(e);
    }
  };

  const siralaDegis = (id: number, deger: string) => {
    const sira = Number(deger);
    const yenisi = new Map(girdiSiralar);
    if (!sira || sira < 1) {
      yenisi.delete(id);
    } else {
      yenisi.set(id, sira);
    }
    setGirdiSiralar(yenisi);
  };

  const kaydetSiralar = async () => {
    setKaydediliyor(true);
    try {
      await kuyrukSirala(girdiSiralar);
      setBildirim(t('satinAlma.siralaBasarili'));
      setHata(null);
      yukle();
    } catch (e) {
      setHata(e);
    } finally {
      setKaydediliyor(false);
    }
  };

  return (
    <div className="sayfa kuyruk-sayfa">
      <div className="sayfa-baslik">
        <div>
          <h1>{t('satinAlma.baslik')}</h1>
          <p className="soluk">{t('satinAlma.altBaslik')}</p>
        </div>
      </div>

      {bildirim && <div className="uyari uyari-basari">{bildirim}</div>}
      {hata !== null && <div className="uyari uyari-hata">{hataMetni(hata, t)}</div>}

      <div className="ozet-kart">
        <h2>{t('satinAlma.ozet')}</h2>
        <div className="ozet-satiri">
          <div className="ozet-kutu">
            <span className="ozet-deger">{tutarBicimle(ozet?.toplamTutar ?? null, dil)}</span>
            <span className="ozet-etiket">{t('satinAlma.toplamTutar')}</span>
          </div>
          <div className="ozet-kutu">
            <span className="ozet-deger">{ozet?.bekleyenSayisi ?? 0}</span>
            <span className="ozet-etiket">{t('satinAlma.bekleyen')}</span>
          </div>
          <div className="ozet-kutu">
            <span className="ozet-deger">{ozet?.satinAlinanSayisi ?? 0}</span>
            <span className="ozet-etiket">{t('satinAlma.satinAlinan')}</span>
          </div>
          <div className="ozet-kutu">
            <span className="ozet-deger">{ozet?.teslimEdilenSayisi ?? 0}</span>
            <span className="ozet-etiket">{t('satinAlma.teslimEdilen')}</span>
          </div>
        </div>
      </div>

      <div className="filtreler">
        <input
          type="search"
          value={arama}
          onChange={(e) => setArama(e.target.value)}
          placeholder={t('satinAlma.aramaPlaceholder')}
          aria-label={t('satinAlma.aramaPlaceholder')}
        />
        <select value={durum} onChange={(e) => setDurum(e.target.value)}>
          <option value="">{t('satinAlma.tumDurumlar')}</option>
          <option value="BEKLIYOR">{t('durum.BEKLIYOR')}</option>
          <option value="SATIN_ALINDI">{t('durum.SATIN_ALINDI')}</option>
          <option value="TESLIM_EDILDI">{t('durum.TESLIM_EDILDI')}</option>
        </select>
        <select value={birimSecim} onChange={(e) => setBirimSecim(e.target.value)}>
          <option value="">{t('satinAlma.tumBirimler')}</option>
          {birimler.map((b) => (
            <option key={b} value={b}>{b}</option>
          ))}
        </select>
      </div>

      <p className="sonuc-sayisi">
        {yukleniyor ? t('liste.yukleniyor') : t('liste.sonuc', { count: talepler.length })}
      </p>

      {!yukleniyor && hata === null && talepler.length === 0 && (
        <div className="bos-durum">
          <h2>{t('satinAlma.bos')}</h2>
          <p>{t('satinAlma.bosMetin')}</p>
        </div>
      )}

      <div className="tablo-sarmal">
        <table className="kuyruk-tablo">
          <thead>
            <tr>
              <th>{t('satinAlma.tabloSira')}</th>
              <th>{t('satinAlma.tabloTalep')}</th>
              <th>{t('satinAlma.tabloBirim')}</th>
              <th>{t('satinAlma.tabloKategori')}</th>
              <th>{t('satinAlma.tabloTutar')}</th>
              <th>{t('satinAlma.tabloDurum')}</th>
              <th>{t('satinAlma.tabloTarih')}</th>
              <th>{t('satinAlma.tabloOnay')}</th>
              <th>{t('satinAlma.tabloIslem')}</th>
            </tr>
          </thead>
          <tbody>
            {talepler.map((talep) => (
              <tr key={talep.id} className={aciliyetSinifi(talep.aciliyet)}>
                <td>
                  <input
                    type="number"
                    min="1"
                    value={girdiSiralar.get(talep.id) ?? ''}
                    onChange={(e) => siralaDegis(talep.id, e.target.value)}
                    aria-label={t('satinAlma.siralaEtiket')}
                  />
                </td>
                <td>
                  <Link to={`/talep/${talep.id}`}>{talep.baslik}</Link>
                  {talep.aciliyet && (
                    <span className={`aciliyet-rozeti aciliyet-${talep.aciliyet.toLowerCase()}`}>
                      {t('detay.aciliyet')}: {t(`aciliyet.${talep.aciliyet}`, { defaultValue: talep.aciliyet })}
                    </span>
                  )}
                </td>
                <td>{talep.birim}</td>
                <td>{t(`kategori.${talep.kategori}`, { defaultValue: talep.kategori })}</td>
                <td>{tutarBicimle(talep.tutarTahmini, dil)}</td>
                <td>
                  <DurumEtiketi durum={kuyrukDurumu(talep)} />
                </td>
                <td>{tarihBicimle(talep.createdAt, dil)}</td>
                <td>{onayBilgisi(talep)}</td>
                <td>
                  {kuyrukDurumu(talep) === 'BEKLIYOR' && (
                    <button
                      type="button"
                      className="dugme kucuk"
                      onClick={() => satinAlOnayla(talep)}
                      disabled={yukleniyor}
                    >
                      {t('satinAlma.satinAl')}
                    </button>
                  )}
                  {kuyrukDurumu(talep) === 'SATIN_ALINDI' && (
                    <button
                      type="button"
                      className="dugme kucuk"
                      onClick={() => teslimEtOnayla(talep)}
                      disabled={yukleniyor}
                    >
                      {t('satinAlma.teslimEt')}
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div className="form-alt">
        <button
          type="button"
          className="dugme"
          disabled={kaydediliyor}
          onClick={kaydetSiralar}
        >
          {kaydediliyor ? t('satinAlma.siralaKaydediliyor') : t('satinAlma.siralaKaydet')}
        </button>
      </div>
    </div>
  );
}
