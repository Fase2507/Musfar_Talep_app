import { useState } from 'react';
import type { FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useKimlik } from '../auth';
import { DilSecici } from '../components/DilSecici';
import { hataMetni } from '../hata';

const DEMO_HESAPLAR = [
  { anahtar: 'elif', email: 'elif@musfar.local', rol: 'CALISAN' },
  { anahtar: 'murat', email: 'murat@musfar.local', rol: 'BIRIM_AMIRI' },
  { anahtar: 'zeynep', email: 'zeynep@musfar.local', rol: 'SATIN_ALMA' },
  { anahtar: 'selin', email: 'selin@musfar.local', rol: 'ADMIN' },
] as const;

export function Giris() {
  const { t } = useTranslation();
  const { girisYap } = useKimlik();
  const [email, setEmail] = useState('');
  const [sifre, setSifre] = useState('');
  const [hata, setHata] = useState<unknown>(null);
  const [yukleniyor, setYukleniyor] = useState(false);

  async function gonder(olay: FormEvent) {
    olay.preventDefault();
    setHata(null);
    setYukleniyor(true);
    try {
      await girisYap(email, sifre);
    } catch (e) {
      setHata(e);
    } finally {
      setYukleniyor(false);
    }
  }

  function demoDoldur(demoEmail: string) {
    setEmail(demoEmail);
    setSifre('1234');
    setHata(null);
  }

  return (
    <div className="giris-sayfasi">
      <section className="giris-tanitim">
        <div className="marka buyuk">
          <span className="marka-isaret">M</span>
          <span>Musfar Talep</span>
        </div>
        <h1>{t('giris.baslik')}</h1>
        <p>{t('giris.aciklama')}</p>
        <ul className="tanitim-listesi">
          <li>{t('giris.ozellik1')}</li>
          <li>{t('giris.ozellik2')}</li>
          <li>{t('giris.ozellik3')}</li>
        </ul>
      </section>

      <section className="giris-karti">
        <div className="giris-karti-ust">
          <DilSecici />
        </div>
        <h2>{t('giris.formBaslik')}</h2>
        <p className="soluk">{t('giris.provaBilgi')}</p>

        <form onSubmit={gonder} className="form">
          <label className="alan">
            <span>{t('giris.eposta')}</span>
            <input
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder={t('giris.epostaOrnek')}
              required
            />
          </label>
          <label className="alan">
            <span>{t('giris.sifre')}</span>
            <input
              type="password"
              value={sifre}
              onChange={(e) => setSifre(e.target.value)}
              placeholder={t('giris.sifreOrnek')}
              required
            />
          </label>

          {hata !== null && <div className="uyari uyari-hata">{hataMetni(hata, t)}</div>}

          <button type="submit" className="dugme" disabled={yukleniyor}>
            {yukleniyor ? t('giris.girisYapiliyor') : t('giris.girisYap')}
          </button>
        </form>
        <p className="giris-baglantilari">
          <Link to="/kayit">{t('kayit.baslik')}</Link> |{' '}
          <Link to="/sifremi-unuttum">{t('sifre.unuttum')}</Link>
        </p>

        <div className="demo-alan">
          <h3>{t('giris.demoHesaplar')}</h3>
          <div className="demo-liste">
            {DEMO_HESAPLAR.map((hesap) => (
              <button
                key={hesap.email}
                type="button"
                className="demo-hesap"
                onClick={() => demoDoldur(hesap.email)}
              >
                <strong>{t(`giris.demo.${hesap.anahtar}.ad`)}</strong>
                <span>
                  {t(`rol.${hesap.rol}`)} • {t(`giris.demo.${hesap.anahtar}.birim`)}
                </span>
              </button>
            ))}
          </div>
          <p className="ipucu">{t('giris.demoIpucu')}</p>
        </div>
      </section>
    </div>
  );
}
