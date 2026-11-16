import { useCallback, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link } from 'react-router-dom';
import { useKimlik } from '../auth';
import {
  amirOnay,
  kuyrukListele,
  pazarArastirmaBaslat,
  satinalmaFormuIndir,
  satinalmaFormuOlustur,
  talepTedarikcileri,
  tedarikciFormlariGetir,
  teklifKaydet,
} from '../api';
import { DurumEtiketi } from '../components/DurumEtiketi';
import { TedarikciSecimModal } from '../components/TedarikciSecimModal';
import { TedarikciFormGonderimModal } from '../components/TedarikciFormGonderimModal';
import { hataMetni } from '../hata';
import { tarihBicimle, tutarBicimle } from '../types';
import { SATIN_ALMA_FORMU_DURUM_KODLARI } from '../types';
import type { Talep, TedarikciFormYazisma } from '../types';

export function SatinAlmaPazarArastirma() {
  const { t, i18n } = useTranslation();
  const { kullanici } = useKimlik();
  const dil = i18n.resolvedLanguage ?? i18n.language;

  const yetkili =
    kullanici?.rol === 'ADMIN' || kullanici?.rol === 'SATIN_ALMA';
  const birimAmiri = kullanici?.rol === 'BIRIM_AMIRI';

  const [yukleniyor, setYukleniyor] = useState(true);
  const [hata, setHata] = useState<unknown>(null);
  const [durumSecim, setDurumSecim] = useState('');
  const [birimSecim, setBirimSecim] = useState('');
  const [arama, setArama] = useState('');
  const [talepler, setTalepler] = useState<Talep[]>([]);
  const [bildirim, setBildirim] = useState<string | null>(null);

  const [islemde, setIslemde] = useState<number | null>(null);
  const [onayDialog, setOnayDialog] = useState<{ talep: Talep; onay: boolean } | null>(null);
  const [onayYazismalar, setOnayYazismalar] = useState<TedarikciFormYazisma[]>([]);
  const [onayGerekce, setOnayGerekce] = useState('');

  const [secimTalepId, setSecimTalepId] = useState<number | null>(null);
  const [tedarikciAdlari, setTedarikciAdlari] = useState<Record<number, string>>({});
  const [tedarikciYuklenen, setTedarikciYuklenen] = useState<Set<number>>(new Set());
  const [formGonderimTalep, setFormGonderimTalep] = useState<Talep | null>(null);

  const [teklifDialog, setTeklifDialog] = useState<number | null>(null);
  const [teklifFiyat, setTeklifFiyat] = useState('');
  const [teklifSuresi, setTeklifSuresi] = useState('');
  const [teklifNot, setTeklifNot] = useState('');

  const yukle = useCallback(async () => {
    if (!yetkili && !birimAmiri) {
      return;
    }
    setYukleniyor(true);
    setHata(null);
    try {
      const liste = await kuyrukListele({
        durum: durumSecim || undefined,
        birim: birimSecim || undefined,
        arama: arama.trim() || undefined,
      });
      const filtreli = birimAmiri
        ? liste.filter((t) => t.birim === kullanici?.birim)
        : liste;
      setTalepler(filtreli);

      const bekleyen = filtreli.filter(
        (t) => t.satinAlmaFormuDurumu != null
          && t.satinAlmaFormuDurumu !== 'BEKLIYOR'
          && !tedarikciYuklenen.has(t.id),
      );
      if (bekleyen.length > 0) {
        const adlar = { ...tedarikciAdlari };
        const yeniler = new Set(tedarikciYuklenen);
        await Promise.all(
          bekleyen.map(async (talep) => {
            try {
              const secimler = await talepTedarikcileri(talep.id);
              adlar[talep.id] = secimler.map((s) => s.ad).join(', ');
            } catch {
              adlar[talep.id] = '-';
            }
            yeniler.add(talep.id);
          }),
        );
        setTedarikciAdlari(adlar);
        setTedarikciYuklenen(yeniler);
      }
    } catch (e) {
      setHata(e);
    } finally {
      setYukleniyor(false);
    }
  }, [durumSecim, birimSecim, arama, yetkili, birimAmiri, kullanici?.birim, tedarikciYuklenen]);

  useEffect(() => {
    if (!kullanici) {
      return;
    }
    yukle();
  }, [kullanici, yukle]);

  const birimler = [...new Set(talepler.map((talep) => talep.birim))].sort();

  const teklifDurumu = (talep: Talep): string => {
    const d = talep.satinAlmaFormuDurumu;
    if (!d) {
      return t('satinAlmaFormuDurumu.BEKLIYOR');
    }
    return t(`satinAlmaFormuDurumu.${d}`, { defaultValue: d });
  };

  const baslatPazarArastirmasi = (talep: Talep) => {
    setSecimTalepId(talep.id);
    setHata(null);
  };

  const onTedarikcilerSecili = async (idler: number[]) => {
    if (!secimTalepId) {
      return;
    }
    setIslemde(secimTalepId);
    setHata(null);
    try {
      await pazarArastirmaBaslat(secimTalepId, {
        tedarikciIdList: idler,
      });
      setBildirim(t('satinAlmaPazarArastirma.baslatildi'));
      setSecimTalepId(null);
      yukle();
    } catch (e) {
      setSecimTalepId(null);
      setHata(e);
    } finally {
      setIslemde(null);
    }
  };

  const kaydetTeklif = (talep: Talep) => {
    setTeklifDialog(talep.id);
    setTeklifFiyat(talep.teklifFiyati != null ? String(talep.teklifFiyati) : '');
    setTeklifSuresi(talep.teklifTeslimSuresi ?? '');
    setTeklifNot(talep.teklifNotu ?? '');
  };

  const teklifKaydetIslem = async () => {
    const fiyat = Number(teklifFiyat);
    if (!fiyat || fiyat <= 0) {
      setHata(t('satinAlmaPazarArastirma.hataFiyat'));
      return;
    }
    setIslemde(teklifDialog);
    setHata(null);
    try {
      await teklifKaydet(teklifDialog!, {
        fiyat,
        teslimSuresi: teklifSuresi.trim(),
        not: teklifNot.trim(),
      });
      setBildirim(t('satinAlmaPazarArastirma.teklifKaydedildi'));
      setTeklifDialog(null);
      yukle();
    } catch (e) {
      setTeklifDialog(null);
      setHata(e);
    } finally {
      setIslemde(null);
    }
  };

  const formuOlustur = async (talep: Talep) => {
    setIslemde(talep.id);
    setHata(null);
    try {
      await satinalmaFormuOlustur(talep.id);
      setBildirim(t('satinAlmaPazarArastirma.formOlusturuldu'));
      yukle();
    } catch (e) {
      setHata(e);
    } finally {
      setIslemde(null);
    }
  };

  const onayIste = (talep: Talep, onay: boolean) => {
    setOnayDialog({ talep, onay });
    setOnayGerekce('');
    setOnayYazismalar([]);
    tedarikciFormlariGetir(talep.id)
      .then((y) => setOnayYazismalar(y))
      .catch(() => setOnayYazismalar([]));
  };

  const amirOnayIslem = async () => {
    if (!onayDialog) {
      return;
    }
    if (!onayDialog.onay && onayGerekce.trim().length < 5) {
      setHata(t('satinAlmaPazarArastirma.hataGerekceKisa'));
      return;
    }
    setIslemde(onayDialog.talep.id);
    setHata(null);
    try {
      await amirOnay(onayDialog.talep.id, {
        onay: onayDialog.onay,
        gerekce: onayGerekce.trim(),
      });
      setBildirim(
        onayDialog.onay
          ? t('satinAlmaPazarArastirma.amirOnaylandi')
          : t('satinAlmaPazarArastirma.amirReddedildi'),
      );
      setOnayDialog(null);
      yukle();
    } catch (e) {
      setOnayDialog(null);
      setHata(e);
    } finally {
      setIslemde(null);
    }
  };

  const indirPdf = async (talep: Talep) => {
    setHata(null);
    setBildirim(null);
    try {
      await satinalmaFormuIndir(talep.id);
      setBildirim(t('satinAlmaPazarArastirma.pdfIndirildi'));
    } catch (e) {
      if (e && typeof e === 'object' && 'kod' in e) {
        setHata(e);
        return;
      }
      setHata('satinAlmaPazarArastirma.pdfIndirmeHatasi');
    }
  };

  const eylemGorunur = (talep: Talep, eylem: string): boolean => {
    const d = talep.satinAlmaFormuDurumu;
    const anaDurum = talep.durum;
    switch (eylem) {
      case 'baslat':
        return anaDurum === 'ONAYLANDI' && (d == null || d === 'BEKLIYOR');
      case 'teklif':
        return d === 'TEKLIF_GONDERILDI';
      case 'form':
        return d === 'TEKLIF_ALINDI';
      case 'mailGonder':
        return d === 'TEKLIF_GONDERILDI' || d === 'TEKLIF_ALINDI' || d === 'REDDEDILDI';
      case 'amir':
        return d === 'AMIR_ONAYI_BEKLIYOR';
      case 'pdf':
        return d === 'ONAYLANDI';
      default:
        return false;
    }
  };

  if (!kullanici) {
    return null;
  }

  if (!yetkili && !birimAmiri) {
    return (
      <div className="sayfa">
        <div className="uyari uyari-hata">
          {t('satinAlmaPazarArastirma.yetkisiz')}
        </div>
      </div>
    );
  }

  const birimAmiriUyarisi = birimAmiri && !yetkili;

  return (
    <div className="sayfa">
      <div className="sayfa-baslik">
        <div>
          <h1>{t('satinAlmaPazarArastirma.baslik')}</h1>
          <p className="soluk">{t('satinAlmaPazarArastirma.altBaslik')}</p>
        </div>
      </div>

      {bildirim && <div className="uyari uyari-basari">{bildirim}</div>}
      {hata !== null && <div className="uyari uyari-hata">{hataMetni(hata, t)}</div>}
      {birimAmiriUyarisi && (
        <div className="uyari uyari-bilgi">
          {t('satinAlmaPazarArastirma.birimAmiriUyari')}
        </div>
      )}

      <div className="filtreler">
        <input
          type="search"
          value={arama}
          onChange={(e) => setArama(e.target.value)}
          placeholder={t('satinAlmaPazarArastirma.aramaPlaceholder')}
          aria-label={t('satinAlmaPazarArastirma.aramaPlaceholder')}
        />
        <select value={durumSecim} onChange={(e) => setDurumSecim(e.target.value)} aria-label="Durum">
          <option value="">{t('liste.tumDurumlar')}</option>
          {SATIN_ALMA_FORMU_DURUM_KODLARI.map((d) => (
            <option key={d} value={d}>
              {t(`satinAlmaFormuDurumu.${d}`, { defaultValue: d })}
            </option>
          ))}
        </select>
        <select value={birimSecim} onChange={(e) => setBirimSecim(e.target.value)} aria-label="Birim">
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
          <h2>{t('satinAlmaPazarArastirma.bos')}</h2>
          <p>{t('satinAlmaPazarArastirma.bosMetin')}</p>
        </div>
      )}

      <div className="tablo-sarmal">
        <table className="kuyruk-tablo">
          <thead>
            <tr>
              <th>{t('satinAlmaPazarArastirma.tabloTalep')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloBirim')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloKategori')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloTutar')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloDurum')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloTeklifDurumu')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloTedarikciler')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloTarih')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloIslem')}</th>
            </tr>
          </thead>
          <tbody>
            {talepler.map((talep) => (
              <tr key={talep.id}>
                <td>
                  <Link to={`/talep/${talep.id}`} className="talep-baslik">
                    {talep.baslik}
                  </Link>
                </td>
                <td>{talep.birim}</td>
                <td>{t(`kategori.${talep.kategori}`, { defaultValue: talep.kategori })}</td>
                <td>
                  {tutarBicimle(talep.tutarTahmini, dil) ?? '-'}
                  {talep.miktar != null && (
                    <span className="soluk satir-miktar">
                      {' • '}{t('satinAlmaPazarArastirma.adetKisa', { miktar: talep.miktar })}
                    </span>
                  )}
                </td>
                <td>
                  <DurumEtiketi durum={talep.durum} />
                </td>
                <td>{teklifDurumu(talep)}</td>
                <td>
                  {talep.satinAlmaFormuDurumu == null || talep.satinAlmaFormuDurumu === 'BEKLIYOR'
                    ? '-'
                    : (tedarikciAdlari[talep.id] ?? '-')}
                </td>
                <td>{tarihBicimle(talep.createdAt, dil)}</td>
                <td>
                  <div className="eylem-gruplu">
                    {eylemGorunur(talep, 'baslat') && yetkili && (
                      <button
                        type="button"
                        className="dugme kucuk"
                        onClick={() => baslatPazarArastirmasi(talep)}
                        disabled={yukleniyor || islemde !== null}
                      >
                        {t('satinAlmaPazarArastirma.baslat')}
                      </button>
                    )}
                    {eylemGorunur(talep, 'teklif') && yetkili && (
                      <button
                        type="button"
                        className="dugme kucuk ikincil"
                        onClick={() => kaydetTeklif(talep)}
                        disabled={yukleniyor || islemde !== null}
                      >
                        {t('satinAlmaPazarArastirma.teklifKaydet')}
                      </button>
                    )}
                    {eylemGorunur(talep, 'mailGonder') && yetkili && (
                      <button
                        type="button"
                        className="dugme kucuk"
                        onClick={() => {
                          setHata(null);
                          setFormGonderimTalep(talep);
                        }}
                        disabled={yukleniyor || islemde !== null}
                      >
                        {t('satinAlmaPazarArastirma.formuEpostaGonder')}
                      </button>
                    )}
                    {eylemGorunur(talep, 'form') && yetkili && (
                      <button
                        type="button"
                        className="dugme kucuk ikincil"
                        onClick={() => formuOlustur(talep)}
                        disabled={yukleniyor || islemde !== null}
                      >
                        {t('satinAlmaPazarArastirma.formOlustur')}
                      </button>
                    )}
                    {eylemGorunur(talep, 'amir') && kullanici?.rol === 'ADMIN' && (
                      <button
                        type="button"
                        className="dugme kucuk ikincil"
                        onClick={() => onayIste(talep, true)}
                        disabled={yukleniyor || islemde !== null}
                      >
                        {t('satinAlmaPazarArastirma.amirOnay')}
                      </button>
                    )}
                    {eylemGorunur(talep, 'pdf') && (
                      <button
                        type="button"
                        className="dugme kucuk ikincil"
                        onClick={() => indirPdf(talep)}
                        disabled={yukleniyor}
                      >
                        {t('satinAlmaPazarArastirma.pdfIndir')}
                      </button>
                    )}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {secimTalepId != null && (
        <TedarikciSecimModal
          acik
          onKapat={() => setSecimTalepId(null)}
          onSecim={onTedarikcilerSecili}
        />
      )}

      {formGonderimTalep != null && (
        <TedarikciFormGonderimModal
          talep={formGonderimTalep}
          acik
          onKapat={() => setFormGonderimTalep(null)}
        />
      )}

      {teklifDialog != null && (
        <div className="silme-dialog-arka" onClick={() => setTeklifDialog(null)}>
          <div className="silme-dialog" onClick={(e) => e.stopPropagation()}>
            <h2>{t('satinAlmaPazarArastirma.teklifFormu')}</h2>
            <div className="kullanici-diyalog">
              <div className="form">
                <div className="alan">
                  <span>{t('satinAlmaPazarArastirma.fiyat')}</span>
                  <input
                    type="number"
                    value={teklifFiyat}
                    onChange={(e) => setTeklifFiyat(e.target.value)}
                    placeholder={t('satinAlmaPazarArastirma.fiyatPlaceholder')}
                  />
                </div>
                <div className="alan">
                  <span>{t('satinAlmaPazarArastirma.teslimSuresi')}</span>
                  <input
                    value={teklifSuresi}
                    onChange={(e) => setTeklifSuresi(e.target.value)}
                    placeholder={t('satinAlmaPazarArastirma.teslimSuresiPlaceholder')}
                  />
                </div>
                <div className="alan">
                  <span>{t('satinAlmaPazarArastirma.not')}</span>
                  <textarea
                    value={teklifNot}
                    onChange={(e) => setTeklifNot(e.target.value)}
                    placeholder={t('satinAlmaPazarArastirma.notPlaceholder')}
                  />
                </div>
              </div>
              <div className="form-alt" style={{ marginTop: 12 }}>
                <button
                  type="button"
                  className="dugme ikincil"
                  onClick={() => setTeklifDialog(null)}
                  disabled={islemde === teklifDialog}
                >
                  {t('detay.vazgec')}
                </button>
                <button
                  type="button"
                  className="dugme"
                  onClick={teklifKaydetIslem}
                  disabled={islemde === teklifDialog}
                >
                  {islemde === teklifDialog ? t('satinAlmaPazarArastirma.isleniyor') : t('satinAlmaPazarArastirma.kaydet')}
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {onayDialog != null && (
        <div className="silme-dialog-arka" onClick={() => setOnayDialog(null)}>
          <div className="silme-dialog" onClick={(e) => e.stopPropagation()}>
            <h2>
              {onayDialog.onay
                ? t('satinAlmaPazarArastirma.onayOnay')
                : t('satinAlmaPazarArastirma.onayRed')}
            </h2>
            <div className="uyari uyari-bilgi karar-baglam">
              <strong>{t('satinAlmaPazarArastirma.kararBaglam')}</strong>
              <span>{onayDialog.talep.baslik}</span>
              <span>
                {t('satinAlmaPazarArastirma.tabloTutar')}: {tutarBicimle(onayDialog.talep.tutarTahmini, dil) ?? t('genel.bosDeger')}
                {onayDialog.talep.miktar != null && (
                  <>{' • '}{t('satinAlmaPazarArastirma.adetKisa', { miktar: onayDialog.talep.miktar })}</>
                )}
              </span>
              <span>
                {t('satinAlmaPazarArastirma.tabloTedarikciler')}: {
                  onayYazismalar.length > 0
                    ? onayYazismalar.map((y) => y.tedarikciAdi).join(', ')
                    : (tedarikciAdlari[onayDialog.talep.id] ?? t('genel.bosDeger'))
                }
              </span>
              {onayYazismalar.some((y) => y.formlar.length > 0) && (
                <span>
                  {t('satinAlmaPazarArastirma.gelenFormlar')}: {
                    onayYazismalar
                      .flatMap((y) => (y.formlar[0] ? [`${y.tedarikciAdi}: ${y.formlar[0].dosyaAdi ?? t('formGonderim.dosya')}`] : []))
                      .join(' • ') || t('formOnay.formYok')
                  }
                </span>
              )}
            </div>
            {!onayDialog.onay && (
              <div className="form">
                <div className="alan">
                  <span>{t('detay.redGerekcesiEtiket')}</span>
                  <textarea
                    value={onayGerekce}
                    onChange={(e) => setOnayGerekce(e.target.value)}
                    placeholder={t('detay.redGerekcesiPlaceholder')}
                  />
                </div>
              </div>
            )}
            <div className="form-alt" style={{ marginTop: 12 }}>
              <button
                type="button"
                className="dugme ikincil"
                onClick={() => setOnayDialog(null)}
                disabled={islemde === onayDialog.talep.id}
              >
                {t('detay.vazgec')}
              </button>
              <button
                type="button"
                className={`dugme ${onayDialog.onay ? '' : 'tehlike'}`}
                onClick={amirOnayIslem}
                disabled={islemde === onayDialog.talep.id}
              >
                {islemde === onayDialog.talep.id ? t('satinAlmaPazarArastirma.isleniyor') : onayDialog.onay ? t('detay.onayla') : t('detay.reddet')}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
