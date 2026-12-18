import { useEffect, useState } from 'react';
import { useSearchParams, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { kayitDogrula, kayitKodYenile } from '../api';
import { useKimlik } from '../auth';
import { AuthMarka } from '../components/AuthMarka';
import { hataMetni } from '../hata';

export function KayitDogrula() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const { oturumAc } = useKimlik();
  const [email, setEmail] = useState(params.get('email') ?? '');
  const [kod, setKod] = useState('');
  const [hata, setHata] = useState('');
  const [yukleniyor, setYukleniyor] = useState(false);
  const [cooldown, setCooldown] = useState(0);

  useEffect(() => {
    if (cooldown <= 0) return;
    const id = setTimeout(() => setCooldown(c => c - 1), 1000);
    return () => clearTimeout(id);
  }, [cooldown]);

  async function gonder(e: React.FormEvent) {
    e.preventDefault();
    setHata('');
    setYukleniyor(true);
    try {
      const y = await kayitDogrula(email, kod);
      oturumAc(y.token, y.kullanici);
      navigate('/');
    } catch (err) {
      setHata(hataMetni(err, t));
    } finally {
      setYukleniyor(false);
    }
  }

  async function yenidenGonder() {
    setHata('');
    try {
      await kayitKodYenile(email);
      setCooldown(60);
    } catch (err) {
      setHata(hataMetni(err, t));
    }
  }

  return (
    <div className="kapsayici giris-sayfasi kayit-sayfasi">
      <section className="giris-karti">
        <AuthMarka />
        <h1>{t('kayit.dogrula')}</h1>
        <p className="soluk">{t('kayit.kodIpucu')}</p>
        <form onSubmit={gonder} className="form">
          <label className="alan">
            <span>{t('kullanici.email')}</span>
            <input type="email" value={email} onChange={e => setEmail(e.target.value)} required />
          </label>
          <label className="alan">
            <span>{t('kayit.kod')}</span>
            <input value={kod} onChange={e => setKod(e.target.value)} required />
          </label>
          {hata && <div className="uyari uyari-hata">{hata}</div>}
          <button type="submit" className="dugme" disabled={yukleniyor || cooldown < 0}>
            {yukleniyor ? t('sifre.yukleniyor') : t('kayit.dogrulaBtn')}
          </button>
        </form>
        <button
          type="button"
          className="dugme ikincil"
          onClick={yenidenGonder}
          disabled={cooldown > 0}
        >
          {cooldown > 0 ? `${cooldown}s` : t('kayit.yenidenGonder')}
        </button>
      </section>
    </div>
  );
}
