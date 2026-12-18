import { useState } from 'react';
import { useSearchParams, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { sifreSifirlaDogrula } from '../api';
import { AuthMarka } from '../components/AuthMarka';
import { hataMetni } from '../hata';

export function SifreSifirla() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const [email, setEmail] = useState(params.get('email') ?? '');
  const [kod, setKod] = useState('');
  const [yeniSifre, setYeniSifre] = useState('');
  const [tekrar, setTekrar] = useState('');
  const [hata, setHata] = useState('');
  const [yukleniyor, setYukleniyor] = useState(false);

  async function gonder(e: React.FormEvent) {
    e.preventDefault();
    setHata('');
    if (yeniSifre !== tekrar) {
      setHata(t('kayit.sifrelerElesmiyor'));
      return;
    }
    setYukleniyor(true);
    try {
      await sifreSifirlaDogrula(email, kod, yeniSifre);
      navigate('/giris');
    } catch (err) {
      setHata(hataMetni(err, t));
    } finally {
      setYukleniyor(false);
    }
  }

  return (
    <div className="kapsayici giris-sayfasi kayit-sayfasi">
      <section className="giris-karti">
        <AuthMarka />
        <h1>{t('sifre.sifirla')}</h1>
        <form onSubmit={gonder} className="form">
          <label className="alan">
            <span>{t('kullanici.email')}</span>
            <input type="email" value={email} onChange={e => setEmail(e.target.value)} required />
          </label>
          <label className="alan">
            <span>{t('kayit.kod')}</span>
            <input value={kod} onChange={e => setKod(e.target.value)} required />
          </label>
          <label className="alan">
            <span>{t('kullanici.yeniSifre')}</span>
            <input type="password" value={yeniSifre} onChange={e => setYeniSifre(e.target.value)} required />
          </label>
          <label className="alan">
            <span>{t('kullanici.sifreTekrar')}</span>
            <input type="password" value={tekrar} onChange={e => setTekrar(e.target.value)} required />
          </label>
          {hata && <div className="uyari uyari-hata">{hata}</div>}
          <button type="submit" className="dugme" disabled={yukleniyor}>
            {yukleniyor ? t('sifre.yukleniyor') : t('sifre.kaydet')}
          </button>
        </form>
      </section>
    </div>
  );
}
