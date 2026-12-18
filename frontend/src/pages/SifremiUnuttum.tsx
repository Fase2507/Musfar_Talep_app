import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link, useNavigate } from 'react-router-dom';
import { sifreSifirlaIstek } from '../api';
import { AuthMarka } from '../components/AuthMarka';
import { hataMetni } from '../hata';

export function SifremiUnuttum() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [mesaj, setMesaj] = useState('');
  const [hata, setHata] = useState('');
  const [yukleniyor, setYukleniyor] = useState(false);

  async function gonder(e: React.FormEvent) {
    e.preventDefault();
    setHata('');
    setYukleniyor(true);
    try {
      await sifreSifirlaIstek(email);
      setMesaj(t('sifre.gonderildi'));
      setTimeout(() => navigate(`/sifre-sifirla?email=${encodeURIComponent(email)}`), 1500);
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
        <h1>{t('sifre.unuttum')}</h1>
        <form onSubmit={gonder} className="form">
          <label className="alan">
            <span>{t('kullanici.email')}</span>
            <input type="email" value={email} onChange={e => setEmail(e.target.value)} required />
          </label>
          {mesaj && <p className="uyari uyari-basari">{mesaj}</p>}
          {hata && <div className="uyari uyari-hata">{hata}</div>}
          <button type="submit" className="dugme" disabled={yukleniyor}>
            {yukleniyor ? t('sifre.yukleniyor') : t('sifre.gonder')}
          </button>
        </form>
        <p className="giris-baglantilari">
          <Link to="/giris">{t('giris.formBaslik')}</Link>
        </p>
      </section>
    </div>
  );
}
