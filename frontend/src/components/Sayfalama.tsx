import { useTranslation } from 'react-i18next';

interface SayfalamaProps {
  sayfa: number;
  toplamKayit: number;
  sayfaBoyutu: number;
  onSayfaDegis: (yeniSayfa: number) => void;
}

type SayfaOgesi = number | 'ara';

function sayfaNumaralariOlustur(sayfa: number, toplamSayfa: number): SayfaOgesi[] {
  if (toplamSayfa <= 7) {
    return Array.from({ length: toplamSayfa }, (_, i) => i + 1);
  }

  const ogeler: SayfaOgesi[] = [1];
  const baslangic = Math.max(2, sayfa - 1);
  const bitis = Math.min(toplamSayfa - 1, sayfa + 1);

  if (baslangic > 2) {
    ogeler.push('ara');
  }
  for (let i = baslangic; i <= bitis; i++) {
    ogeler.push(i);
  }
  if (bitis < toplamSayfa - 1) {
    ogeler.push('ara');
  }
  ogeler.push(toplamSayfa);

  return ogeler;
}

export function Sayfalama({
  sayfa,
  toplamKayit,
  sayfaBoyutu,
  onSayfaDegis,
}: SayfalamaProps) {
  const { t } = useTranslation();

  if (toplamKayit <= 0) {
    return null;
  }

  const toplamSayfa = Math.max(1, Math.ceil(toplamKayit / sayfaBoyutu));
  if (toplamSayfa <= 1) {
    return null;
  }

  const gecerliSayfa = Math.min(Math.max(1, sayfa), toplamSayfa);
  const baslangic = (gecerliSayfa - 1) * sayfaBoyutu + 1;
  const bitis = Math.min(toplamKayit, gecerliSayfa * sayfaBoyutu);
  const ogeler = sayfaNumaralariOlustur(gecerliSayfa, toplamSayfa);

  return (
    <nav className="sayfalama" aria-label={t('sayfalama.etiket')}>
      <span className="sayfalama-bilgi">
        {t('sayfalama.bilgi', {
          sayfa: gecerliSayfa,
          toplamSayfa,
          baslangic,
          bitis,
          toplam: toplamKayit,
        })}
      </span>
      <div className="sayfalama-kontroller">
        <button
          type="button"
          className="dugme ikincil kucuk"
          disabled={gecerliSayfa <= 1}
          onClick={() => onSayfaDegis(gecerliSayfa - 1)}
        >
          {t('sayfalama.onceki')}
        </button>
        {ogeler.map((oge, indeks) =>
          oge === 'ara' ? (
            <span key={`ara-${indeks}`} className="sayfalama-ara" aria-hidden="true">
              …
            </span>
          ) : (
            <button
              key={oge}
              type="button"
              className={`dugme kucuk ${oge === gecerliSayfa ? 'sayfalama-aktif' : 'ikincil'}`}
              aria-label={t('sayfalama.sayfa', { numara: oge })}
              aria-current={oge === gecerliSayfa ? 'page' : undefined}
              onClick={() => onSayfaDegis(oge)}
            >
              {oge}
            </button>
          ),
        )}
        <button
          type="button"
          className="dugme ikincil kucuk"
          disabled={gecerliSayfa >= toplamSayfa}
          onClick={() => onSayfaDegis(gecerliSayfa + 1)}
        >
          {t('sayfalama.sonraki')}
        </button>
      </div>
    </nav>
  );
}
