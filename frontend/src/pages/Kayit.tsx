import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link, useNavigate } from 'react-router-dom';
import { kayitOl } from '../api';
import { AuthMarka } from '../components/AuthMarka';
import { hataMetni } from '../hata';

export function Kayit() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [adSoyad, setAdSoyad] = useState('');
  const [email, setEmail] = useState('');
  const [birim, setBirim] = useState('');
  const [sifre, setSifre] = useState('');
  const [sifreTekrar, setSifreTekrar] = useState('');
  const [hata, setHata] = useState('');
  const [yukleniyor, setYukleniyor] = useState(false);

  async function gonder(e: React.FormEvent) {
    e.preventDefault();
    setHata('');
    if (sifre !== sifreTekrar) {
      setHata(t('kayit.sifrelerElesmiyor'));
      return;
    }
    setYukleniyor(true);
    try {
      await kayitOl(adSoyad, email, sifre, birim);
      navigate(`/kayit/dogrula?email=${encodeURIComponent(email)}`);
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
        <h1>{t('kayit.baslik')}</h1>
        <form onSubmit={gonder} className="form">
          <label className="alan">
            <span>{t('kullanici.adSoyad')}</span>
            <input value={adSoyad} onChange={e => setAdSoyad(e.target.value)} required />
          </label>
          <label className="alan">
            <span>{t('kullanici.email')}</span>
            <input type="email" value={email} onChange={e => setEmail(e.target.value)} required />
          </label>
          <label className="alan">
            <span>{t('kullanici.birim')}</span>
            <input value={birim} onChange={e => setBirim(e.target.value)} required />
          </label>
          <label className="alan">
            <span>{t('kullanici.sifre')}</span>
            <input type="password" value={sifre} onChange={e => setSifre(e.target.value)} required />
          </label>
          <label className="alan">
            <span>{t('kullanici.sifreTekrar')}</span>
            <input type="password" value={sifreTekrar} onChange={e => setSifreTekrar(e.target.value)} required />
          </label>
          {hata && <div className="uyari uyari-hata">{hata}</div>}
          <button type="submit" className="dugme" disabled={yukleniyor}>
            {yukleniyor ? t('kayit.yukleniyor') : t('kayit.gonder')}
          </button>
        </form>
        <p className="giris-baglantilari">
          <Link to="/giris">{t('giris.formBaslik')}</Link>
        </p>
      </section>
    </div>
  );
}
