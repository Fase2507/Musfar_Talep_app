import { useCallback, useEffect, useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { satinAlmaDashboard } from '../api';
import { useKimlik } from '../auth';
import { hataMetni } from '../hata';
import { useTalepDegisimSayaci } from '../talepDegisimleri';
import { tutarBicimle } from '../types';
import type { DashboardDonem, SatinAlmaDashboard } from '../types';

const KATEGORI_RENKLERI = [
  '#0f3d5c',
  '#e8a33d',
  '#1e7a4c',
  '#2563eb',
  '#9333ea',
  '#b03024',
];

function ayEtiketi(ay: string, dil: string): string {
  const parcalar = ay.split('-');
  if (parcalar.length !== 2) return ay;
  const yil = Number(parcalar[0]);
  const ayNo = Number(parcalar[1]) - 1;
  if (Number.isNaN(yil) || Number.isNaN(ayNo)) return ay;
  return new Intl.DateTimeFormat(dil === 'en' ? 'en-US' : 'tr-TR', {
    month: 'short',
    year: '2-digit',
  }).format(new Date(yil, ayNo, 1));
}

function kisaTutar(tutar: number, dil: string): string {
  if (tutar >= 1_000_000) {
    return `${(tutar / 1_000_000).toFixed(1)}M`;
  }
  if (tutar >= 1_000) {
    return `${(tutar / 1_000).toFixed(1)}K`;
  }
  return new Intl.NumberFormat(dil === 'en' ? 'en-US' : 'tr-TR', {
    maximumFractionDigits: 0,
  }).format(tutar);
}

export function Dashboard() {
  const { t, i18n } = useTranslation();
  const { kullanici } = useKimlik();
  const degisimSayaci = useTalepDegisimSayaci();
  const dil = i18n.resolvedLanguage ?? i18n.language;
  const yetkili = kullanici?.rol === 'ADMIN' || kullanici?.rol === 'SATIN_ALMA';

  const [donem, setDonem] = useState<DashboardDonem>('tumu');
  const [veri, setVeri] = useState<SatinAlmaDashboard | null>(null);
  const [yukleniyor, setYukleniyor] = useState(true);
  const [hata, setHata] = useState<unknown>(null);

  const yukle = useCallback(async () => {
    if (!yetkili) return;
    setYukleniyor(true);
    setHata(null);
    try {
      const sonuc = await satinAlmaDashboard(donem);
      setVeri(sonuc);
    } catch (e) {
      setHata(e);
    } finally {
      setYukleniyor(false);
    }
  }, [donem, yetkili]);

  useEffect(() => {
    if (!kullanici) return;
    yukle();
  }, [kullanici, yukle, degisimSayaci]);

  const enYuksekBirimTutari = useMemo(() => {
    if (!veri || veri.birimMaliyetleri.length === 0) return 0;
    return Math.max(...veri.birimMaliyetleri.map((b) => b.toplamTutar), 0);
  }, [veri]);

  const enYuksekAylikTutar = useMemo(() => {
    if (!veri || veri.aylikTrend.length === 0) return 0;
    return Math.max(...veri.aylikTrend.map((a) => a.toplamTutar), 0);
  }, [veri]);

  const kategoriDilimleri = useMemo(() => {
    if (!veri || veri.kategoriDagilimi.length === 0) return [];
    const toplam = veri.kategoriDagilimi.reduce((acc, k) => acc + k.toplamTutar, 0);
    const cevre = 2 * Math.PI * 52;
    let birikimli = 0;
    return veri.kategoriDagilimi.map((k, index) => {
      const oran = toplam > 0 ? k.toplamTutar / toplam : 0;
      const uzunluk = oran * cevre;
      const offset = -birikimli;
      birikimli += uzunluk;
      return {
        ...k,
        oran,
        uzunluk,
        cevre,
        offset,
        renk: KATEGORI_RENKLERI[index % KATEGORI_RENKLERI.length],
      };
    });
  }, [veri]);

  if (!kullanici || !yetkili) {
    return <div className="uyari uyari-hata">{t('dashboard.yetkisiz')}</div>;
  }

  return (
    <div className="sayfa dashboard-sayfa">
      <div className="sayfa-baslik dashboard-baslik">
        <div>
          <h1>{t('dashboard.baslik')}</h1>
          <p className="soluk">{t('dashboard.altBaslik')}</p>
        </div>

        <div className="donem-secici" role="group" aria-label={t('dashboard.donemSec')}>
          {(['30g', '90g', 'tumu'] as DashboardDonem[]).map((d) => (
            <button
              key={d}
              type="button"
              className={`dugme kucuk ${donem === d ? '' : 'ikincil'}`}
              onClick={() => setDonem(d)}
              aria-pressed={donem === d}
            >
              {d === '30g'
                ? t('dashboard.donem30g')
                : d === '90g'
                  ? t('dashboard.donem90g')
                  : t('dashboard.donemTumu')}
            </button>
          ))}
        </div>
      </div>

      {hata !== null && <div className="uyari uyari-hata">{hataMetni(hata, t)}</div>}

      {yukleniyor && !veri ? (
        <div className="panel">
          <p className="soluk">{t('dashboard.yukleniyor')}</p>
        </div>
      ) : veri && (
        <>
          <div className="ozet-kart">
            <div className="ozet-satiri">
              <div className="ozet-kutu ozet-kutu-vurgu">
                <span className="ozet-deger">{tutarBicimle(veri.toplamHarcama, dil)}</span>
                <span className="ozet-etiket">{t('dashboard.toplamHarcama')}</span>
                <span className="ozet-etiket">{t('dashboard.toplamHarcamaAlt')}</span>
              </div>
              <div className="ozet-kutu">
                <span className="ozet-deger">{tutarBicimle(veri.bekleyenTutar, dil)}</span>
                <span className="ozet-etiket">{t('dashboard.bekleyenTutar')}</span>
                <span className="ozet-etiket">
                  {t('dashboard.bekleyenAdet', { sayi: veri.bekleyenAdet })}
                </span>
              </div>
              <div className="ozet-kutu">
                <span className="ozet-deger">{veri.tamamlananAdet}</span>
                <span className="ozet-etiket">{t('dashboard.tamamlananTalep')}</span>
                <span className="ozet-etiket">
                  {t('dashboard.reddedilenAdet', { sayi: veri.reddedilenAdet })}
                </span>
              </div>
              <div className="ozet-kutu">
                <span className="ozet-deger">{tutarBicimle(veri.ortalamaTalepTutari, dil)}</span>
                <span className="ozet-etiket">{t('dashboard.ortalamaTutar')}</span>
                <span className="ozet-etiket">{t('dashboard.ortalamaTutarAlt')}</span>
              </div>
            </div>
          </div>

          <div className="dashboard-izgara">
            <section className="panel dashboard-kart dashboard-kart-genis">
              <h2>{t('dashboard.birimMaliyetleri')}</h2>
              {veri.birimMaliyetleri.length === 0 ? (
                <p className="soluk">{t('dashboard.veriYok')}</p>
              ) : (
                <div className="birim-grafik">
                  {veri.birimMaliyetleri.map((birim) => {
                    const genislik = enYuksekBirimTutari > 0
                      ? Math.max((birim.toplamTutar / enYuksekBirimTutari) * 100, birim.toplamTutar > 0 ? 4 : 0)
                      : 0;
                    return (
                      <div key={birim.birim} className="birim-satir">
                        <div className="birim-satir-ust">
                          <span className="birim-ad">
                            <strong>{birim.birim}</strong>
                            <span className="soluk">
                              {' '}• {t('dashboard.talepSayisi', { sayi: birim.talepAdedi })}
                            </span>
                          </span>
                          <span className="birim-deger">
                            {tutarBicimle(birim.toplamTutar, dil)}{' '}
                            <span className="birim-yuzde">(%{birim.yuzdePayi.toFixed(1)})</span>
                          </span>
                        </div>
                        <div className="birim-cubuk-zemin" aria-hidden="true">
                          <div className="birim-cubuk-dolgu" style={{ width: `${genislik}%` }} />
                        </div>
                      </div>
                    );
                  })}
                </div>
              )}
            </section>

            <section className="panel dashboard-kart">
              <h2>{t('dashboard.kategoriDagilimi')}</h2>
              {kategoriDilimleri.length === 0 ? (
                <p className="soluk">{t('dashboard.veriYok')}</p>
              ) : (
                <div className="kategori-grafik-kapsayici">
                  <svg viewBox="0 0 140 140" className="halka-svg" role="img" aria-label={t('dashboard.kategoriDagilimi')}>
                    <circle cx="70" cy="70" r="52" fill="none" stroke="#eef1f4" strokeWidth="18" />
                    {kategoriDilimleri.map((dilim) => (
                      <circle
                        key={dilim.kategori}
                        cx="70"
                        cy="70"
                        r="52"
                        fill="none"
                        stroke={dilim.renk}
                        strokeWidth="18"
                        strokeDasharray={`${dilim.uzunluk} ${dilim.cevre}`}
                        strokeDashoffset={dilim.offset}
                        transform="rotate(-90 70 70)"
                      />
                    ))}
                    <text x="70" y="66" textAnchor="middle" className="halka-etiket">
                      {t('dashboard.toplam')}
                    </text>
                    <text x="70" y="83" textAnchor="middle" className="halka-deger">
                      {kisaTutar(veri.toplamHarcama, dil)}
                    </text>
                  </svg>

                  <ul className="kategori-liste">
                    {kategoriDilimleri.map((dilim) => (
                      <li key={dilim.kategori} className="kategori-oge">
                        <span className="kategori-nokta" style={{ backgroundColor: dilim.renk }} />
                        <span className="kategori-ad">
                          {t(`kategori.${dilim.kategori}`, { defaultValue: dilim.kategori })}
                        </span>
                        <span className="kategori-tutar">
                          {tutarBicimle(dilim.toplamTutar, dil)}
                        </span>
                      </li>
                    ))}
                  </ul>
                </div>
              )}
            </section>

            <section className="panel dashboard-kart">
              <h2>{t('dashboard.aylikTrend')}</h2>
              <div className="trend-grafik-kapsayici">
                <svg viewBox="0 0 420 190" className="trend-svg" role="img" aria-label={t('dashboard.aylikTrend')}>
                  <line x1="16" y1="145" x2="404" y2="145" stroke="#d3dbe2" strokeWidth="1" />
                  {veri.aylikTrend.map((satir, index) => {
                    const sutunAlani = 388 / Math.max(veri.aylikTrend.length, 1);
                    const cubukGenislik = 36;
                    const x = 16 + index * sutunAlani + (sutunAlani - cubukGenislik) / 2;
                    const yukseklik = enYuksekAylikTutar > 0
                      ? Math.max((satir.toplamTutar / enYuksekAylikTutar) * 105, satir.toplamTutar > 0 ? 4 : 0)
                      : 0;
                    const y = 145 - yukseklik;
                    return (
                      <g key={satir.ay}>
                        <title>
                          {`${ayEtiketi(satir.ay, dil)}: ${tutarBicimle(satir.toplamTutar, dil)} (${satir.talepAdedi})`}
                        </title>
                        <rect
                          x={x}
                          y={y}
                          width={cubukGenislik}
                          height={yukseklik}
                          rx="4"
                          fill="#0f3d5c"
                        />
                        <text x={x + cubukGenislik / 2} y={Math.max(y - 6, 14)} textAnchor="middle" className="trend-deger">
                          {satir.toplamTutar > 0 ? kisaTutar(satir.toplamTutar, dil) : '0'}
                        </text>
                        <text x={x + cubukGenislik / 2} y="166" textAnchor="middle" className="trend-ay">
                          {ayEtiketi(satir.ay, dil)}
                        </text>
                      </g>
                    );
                  })}
                </svg>
              </div>
            </section>
          </div>
        </>
      )}
    </div>
  );
}
