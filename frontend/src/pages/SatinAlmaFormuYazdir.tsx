import { useEffect, useMemo, useState } from 'react';
import { useParams, useSearchParams } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { talepGetir, talepTedarikcileri, tedarikcileriGetir } from '../api';
import { useKimlik } from '../auth';
import { TokyleGorsel } from '../components/TokyleGorsel';
import { hataMetni } from '../hata';
import { tutarBicimle } from '../types';
import type { Talep, Tedarikci, TedarikciSecim } from '../types';

function bicimTarih(iso: string | null | undefined, dil: string): string {
  if (!iso) {
    return '-';
  }
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) {
    return '-';
  }
  return new Intl.DateTimeFormat(dil.toLowerCase().startsWith('en') ? 'en-GB' : 'tr-TR', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    timeZone: 'Europe/Istanbul',
  }).format(d);
}

function bicimTarihSaat(iso: string | null | undefined, dil: string): string {
  if (!iso) {
    return '-';
  }
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) {
    return '-';
  }
  return new Intl.DateTimeFormat(dil.toLowerCase().startsWith('en') ? 'en-GB' : 'tr-TR', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    timeZone: 'Europe/Istanbul',
  }).format(d);
}

function tutarGoster(tutar: number | null | undefined, dil: string): string {
  if (tutar === null || tutar === undefined) {
    return '-';
  }
  return tutarBicimle(tutar, dil) ?? '-';
}

function metin(v: string | number | null | undefined): string {
  if (v === null || v === undefined) {
    return '-';
  }
  const s = String(v).trim();
  return s === '' ? '-' : s;
}

export function SatinAlmaFormuYazdir() {
  const { id } = useParams();
  const [arama] = useSearchParams();
  const { t, i18n } = useTranslation();
  const { kullanici } = useKimlik();
  const dil = i18n.resolvedLanguage ?? i18n.language ?? 'tr';
  const [talep, setTalep] = useState<Talep | null>(null);
  const [secimler, setSecimler] = useState<TedarikciSecim[]>([]);
  const [tedarikciDetay, setTedarikciDetay] = useState<Tedarikci[]>([]);
  const [yukleniyor, setYukleniyor] = useState(true);
  const [hata, setHata] = useState<unknown>(null);

  useEffect(() => {
    let aktif = true;
    if (!id) {
      setHata('detay.bulunamadi');
      setYukleniyor(false);
      return () => {
        aktif = false;
      };
    }
    const tedarikciDetayIstegi =
      kullanici?.rol === 'SATIN_ALMA' || kullanici?.rol === 'ADMIN'
        ? tedarikcileriGetir().catch(() => [] as Tedarikci[])
        : Promise.resolve([] as Tedarikci[]);
    (async () => {
      try {
        const [tData, sData, tdData] = await Promise.all([
          talepGetir(id),
          talepTedarikcileri(id).catch(() => [] as TedarikciSecim[]),
          tedarikciDetayIstegi,
        ]);
        if (!aktif) return;
        setTalep(tData);
        setSecimler(sData);
        setTedarikciDetay(tdData);
      } catch (e) {
        if (aktif) setHata(e);
      } finally {
        if (aktif) setYukleniyor(false);
      }
    })();
    return () => {
      aktif = false;
    };
  }, [id, kullanici?.rol]);

  const tedarikciSatirlari = useMemo(() => {
    const detayMap = new Map(tedarikciDetay.map((x) => [x.id, x]));
    if (secimler.length > 0) {
      return secimler.map((s) => {
        const d = detayMap.get(s.id);
        const sAny = s as TedarikciSecim & { yetkiliKisi?: string | null };
        return {
          ad: metin(s.ad),
          iletisim: metin(s.iletisimBilgisi),
          yetkili: metin(d?.yetkiliKisi ?? sAny.yetkiliKisi),
          teklifFiyati: s.teklifFiyati,
          teslimSuresi: s.teslimSuresi,
          teklifNotu: s.teklifNotu,
        };
      });
    }
    if (talep?.tedarikciListesi) {
      return [{
        ad: metin(talep.tedarikciListesi),
        iletisim: '-',
        yetkili: t('satinAlmaFormuYazdir.belirtilmedi'),
        teklifFiyati: talep.teklifFiyati ?? null,
        teslimSuresi: talep.teklifTeslimSuresi ?? null,
        teklifNotu: talep.teklifNotu ?? null,
      }];
    }
    return [] as {
      ad: string;
      iletisim: string;
      yetkili: string;
      teklifFiyati: number | null;
      teslimSuresi: string | null;
      teklifNotu: string | null;
    }[];
  }, [secimler, tedarikciDetay, talep, t]);

  useEffect(() => {
    if (yukleniyor || hata || !talep) return;
    if (arama.get('print') === '1') {
      const timer = window.setTimeout(() => window.print(), 400);
      return () => window.clearTimeout(timer);
    }
  }, [yukleniyor, hata, talep, arama]);

  if (yukleniyor) {
    return <div className="yazdir-durum">{t('detay.yukleniyor')}</div>;
  }
  if (hata || !talep) {
    return <div className="yazdir-durum yazdir-hata">{hata ? hataMetni(hata, t) : t('detay.bulunamadi')}</div>;
  }

  const belgeTarihKaynagi = talep.createdAt ?? talep.etkinAmirOnayTarihi ?? '';
  const belgeNo = `TF-${talep.id}-${belgeTarihKaynagi.slice(0, 10).replace(/-/g, '') || '-'}`;
  const belgeTarihi = bicimTarih(belgeTarihKaynagi, dil);
  const durumEtiket = t(`durum.${talep.durum}`, { defaultValue: talep.durum });
  const etkinFormDurumu = talep.etkinAmirFormDurumu ?? talep.satinAlmaFormuDurumu;
  const formDurum = etkinFormDurumu
    ? t(`satinAlmaFormuDurumu.${etkinFormDurumu}`, { defaultValue: etkinFormDurumu })
    : t('satinAlmaFormuDurumu.BEKLIYOR');
  const etkinAmirTarih = talep.etkinAmirOnayTarihi ?? talep.amirOnayTarihi;
  const etkinAmirNot = talep.etkinAmirOnayNotu ?? talep.amirOnayNotu;
  const aciliyet = talep.aciliyet ? t(`aciliyet.${talep.aciliyet}`, { defaultValue: talep.aciliyet }) : '-';
  const kategori = t(`kategori.${talep.kategori}`, { defaultValue: talep.kategori });

  return (
    <div className="satin-alma-formu-yazdir">
      <div className="yazdir-arac-cubugu no-print">
        <button type="button" className="dugme" onClick={() => window.print()}>
          {t('satinAlmaFormuYazdir.yazdir')}
        </button>
        <button type="button" className="dugme ikincil" onClick={() => window.close()}>
          {t('satinAlmaFormuYazdir.kapat')}
        </button>
      </div>

      <div className="form-sayfa">
        <header className="form-antet">
          <div className="form-antet-sol">
            <div className="form-marka">MUSFAR</div>
            <div className="form-baslik">{t('satinAlmaFormuYazdir.baslik')}</div>
            <div className="form-alt-baslik">{t('satinAlmaFormuYazdir.altBaslik')}</div>
            <p className="soluk">{t('satinAlmaFormuYazdir.icerikUyari')}</p>
          </div>
          <div className="form-antet-sag">
            <table>
              <tbody>
                <tr><th>{t('satinAlmaFormuYazdir.belgeNo')}</th><td>{belgeNo}</td></tr>
                <tr><th>{t('satinAlmaFormuYazdir.belgeTarihi')}</th><td>{belgeTarihi}</td></tr>
                <tr><th>{t('satinAlmaFormuYazdir.talepNo')}</th><td>{talep.id}</td></tr>
                <tr><th>{t('satinAlmaFormuYazdir.durum')}</th><td>{durumEtiket}</td></tr>
              </tbody>
            </table>
          </div>
        </header>

        <section className="form-bolum">
          <h2>{t('satinAlmaFormuYazdir.talepBilgileri')}</h2>
          <table className="form-tablo form-tablo-cift">
            <tbody>
              <tr>
                <th>{t('satinAlmaFormuYazdir.talepNo')}</th><td>{talep.id}</td>
                <th>{t('detay.olusturulma')}</th><td>{bicimTarihSaat(talep.createdAt, dil)}</td>
              </tr>
              <tr>
                <th>{t('yeni.baslikEtiket').replace(' *', '')}</th><td>{metin(talep.baslik)}</td>
                <th>{t('satinAlmaFormuYazdir.durum')}</th><td>{durumEtiket}</td>
              </tr>
              <tr>
                <th>{t('detay.talepEden')}</th><td>{metin(talep.talepEdenAd)}</td>
                <th>{t('detay.birim')}</th><td>{metin(talep.birim)}</td>
              </tr>
              <tr>
                <th>{t('detay.kategori')}</th><td>{kategori}</td>
                <th>{t('yeni.aciliyetEtiket').replace(' *', '')}</th><td>{aciliyet}</td>
              </tr>
              <tr>
                <th>{t('yeni.miktarEtiket').replace(' *', '')}</th><td>{metin(talep.miktar ?? 1)}</td>
                <th>{t('detay.tahminiTutar')}</th><td>{tutarGoster(talep.tutarTahmini, dil)}</td>
              </tr>
              <tr>
                <th>{t('detay.aciklama')}</th>
                <td colSpan={3} className="form-aciklama">{metin(talep.aciklama)}</td>
              </tr>
              <tr>
                <th>{t('satinAlmaFormuYazdir.fotoBaslik')}</th>
                <td colSpan={3} className="form-foto">
                  {talep.fotoUrl ? (
                    <TokyleGorsel
                      className="form-foto-gorsel"
                      url={talep.fotoUrl}
                      alt={talep.fotoAdi ?? t('genel.fotoAlt')}
                    />
                  ) : (
                    <span className="soluk">{t('detay.fotoYok')}</span>
                  )}
                </td>
              </tr>
            </tbody>
          </table>
        </section>

        <section className="form-bolum">
          <h2>{t('satinAlmaFormuYazdir.tedarikciTeklif')}</h2>
          <table className="form-tablo">
            <thead>
              <tr>
                <th>{t('tedarikciYonetimi.tabloAd')}</th>
                <th>{t('tedarikciYonetimi.yetkiliEtiket')}</th>
                <th>{t('tedarikciYonetimi.iletisimEtiket')}</th>
                <th>{t('formOnay.tabloTeklifFiyati')}</th>
                <th>{t('formOnay.tabloTeslimSuresi')}</th>
                <th>{t('formOnay.tabloTeklifNotu')}</th>
              </tr>
            </thead>
            <tbody>
              {tedarikciSatirlari.length === 0 ? (
                <tr><td colSpan={6}>{t('satinAlmaFormuYazdir.belirtilmedi')}</td></tr>
              ) : (
                tedarikciSatirlari.map((s, i) => (
                  <tr key={`${s.ad}-${i}`}>
                    <td>{s.ad}</td>
                    <td>{s.yetkili || t('satinAlmaFormuYazdir.belirtilmedi')}</td>
                    <td>{s.iletisim}</td>
                    <td>{s.teklifFiyati == null ? t('formOnay.teklifBekleniyor') : tutarGoster(s.teklifFiyati, dil)}</td>
                    <td>{metin(s.teslimSuresi)}</td>
                    <td>{metin(s.teklifNotu)}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
          <table className="form-tablo form-tablo-cift" style={{ marginTop: 8 }}>
            <tbody>
              <tr>
                <th>{t('satinAlmaPazarArastirma.fiyat')}</th><td>{tutarGoster(talep.teklifFiyati, dil)}</td>
                <th>{t('yeni.miktarEtiket').replace(' *', '')}</th><td>{metin(talep.miktar ?? 1)}</td>
              </tr>
              <tr>
                <th>{t('satinAlmaPazarArastirma.teslimSuresi')}</th><td>{metin(talep.teklifTeslimSuresi)}</td>
                <th>{t('satinAlmaPazarArastirma.tabloTeklifDurumu')}</th><td>{formDurum}</td>
              </tr>
              <tr>
                <th>{t('satinAlmaPazarArastirma.not')}</th>
                <td colSpan={3} className="form-aciklama">{metin(talep.teklifNotu)}</td>
              </tr>
            </tbody>
          </table>
        </section>

        <section className="form-bolum">
          <h2>{t('satinAlmaFormuYazdir.onayDurum')}</h2>
          <table className="form-tablo form-tablo-cift">
            <tbody>
              <tr>
                <th>{t('satinAlmaFormuYazdir.formDurumu')}</th><td>{formDurum}</td>
                <th>{t('detay.onaylayan')}</th><td>{metin(talep.kararVerenAd)}</td>
              </tr>
              <tr>
                <th>{t('detay.kararTarihi')}</th><td>{bicimTarihSaat(talep.kararTarihi, dil)}</td>
                <th>{t('satinAlmaFormuYazdir.amirOnaylayan')}</th><td>{metin(talep.etkinAmirOnayVerenAd)}</td>
              </tr>
              <tr>
                <th>{t('satinAlmaFormuYazdir.amirOnayTarihi')}</th><td>{bicimTarihSaat(etkinAmirTarih, dil)}</td>
                <th>{t('satinAlmaFormuYazdir.amirNotu')}</th><td className="form-aciklama">{metin(etkinAmirNot)}</td>
              </tr>
              <tr>
                <th>{t('detay.not')}</th>
                <td colSpan={3} className="form-aciklama">{metin(talep.kararNotu)}</td>
              </tr>
              <tr>
                <th>{t('detay.gerekce')}</th>
                <td colSpan={3} className="form-aciklama">{metin(talep.redGerekcesi)}</td>
              </tr>
            </tbody>
          </table>
        </section>

        <section className="form-bolum">
          <h2>{t('satinAlmaFormuYazdir.imzaAlanlari')}</h2>
          <table className="form-tablo imza-tablo">
            <thead>
              <tr>
                <th>{t('satinAlmaFormuYazdir.hazirlayan')}</th>
                <th>{t('satinAlmaFormuYazdir.onaylayanImza')}</th>
                <th>{t('satinAlmaFormuYazdir.karsiKurum')}</th>
              </tr>
            </thead>
            <tbody>
              <tr>
                <td>
                  <div>{t('satinAlmaFormuYazdir.adSoyadUnvan')}</div>
                  <div className="imza-cizgi" />
                  <div>{t('satinAlmaFormuYazdir.imza')}</div>
                  <div className="imza-cizgi" />
                  <div>{t('satinAlmaFormuYazdir.tarih')}</div>
                  <div className="imza-cizgi kisa" />
                </td>
                <td>
                  <div>{t('satinAlmaFormuYazdir.adSoyadUnvan')}</div>
                  <div className="imza-cizgi" />
                  <div>{t('satinAlmaFormuYazdir.imza')}</div>
                  <div className="imza-cizgi" />
                  <div>{t('satinAlmaFormuYazdir.tarih')}</div>
                  <div className="imza-cizgi kisa" />
                </td>
                <td>
                  <div>{t('satinAlmaFormuYazdir.firmaAdSoyad')}</div>
                  <div className="imza-cizgi" />
                  <div>{t('satinAlmaFormuYazdir.imzaKase')}</div>
                  <div className="imza-cizgi" />
                  <div>{t('satinAlmaFormuYazdir.tarih')}</div>
                  <div className="imza-cizgi kisa" />
                </td>
              </tr>
            </tbody>
          </table>
        </section>

        <footer className="form-footer">
          {t('satinAlmaFormuYazdir.footerNot', { id: talep.id, tarih: bicimTarihSaat(belgeTarihKaynagi, dil) })}
        </footer>
      </div>
    </div>
  );
}
