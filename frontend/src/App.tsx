import { useTranslation } from 'react-i18next';
import { useEffect, useState } from 'react';
import { BrowserRouter, NavLink, Navigate, Route, Routes } from 'react-router-dom';
import { KimlikSaglayici, useKimlik } from './auth';
import { kuyrukListele, satinAlmaEsigiGetir, talepleriGetir } from './api';
import { useTalepDegisimSayaci } from './talepDegisimleri';
import { DilSecici } from './components/DilSecici';
import { CopKutusu } from './pages/CopKutusu';
import { FormOnayYazismalar } from './pages/FormOnayYazismalar';
import { Giris } from './pages/Giris';
import { Kayit } from './pages/Kayit';
import { KayitDogrula } from './pages/KayitDogrula';
import { Kullanicilar } from './pages/Kullanicilar';
import { SifreSifirla } from './pages/SifreSifirla';
import { SifremiUnuttum } from './pages/SifremiUnuttum';
import { SatinAlmaFormuYazdir } from './pages/SatinAlmaFormuYazdir';
import { SatinAlmaKuyrugu } from './pages/SatinAlmaKuyrugu';
import { SatinAlmaPazarArastirma } from './pages/SatinAlmaPazarArastirma';
import { TalepDetay } from './pages/TalepDetay';
import { TedarikciYonetimi } from './pages/TedarikciYonetimi';
import { TalepListesi } from './pages/TalepListesi';
import { YeniTalep } from './pages/YeniTalep';

function UstBar() {
  const { t } = useTranslation();
  const { kullanici, cikisYap } = useKimlik();
  const [badge, setBadge] = useState<number>(0);
  const degisimSayaci = useTalepDegisimSayaci();

  useEffect(() => {
    if (!kullanici) {
      return;
    }
    let iptal = false;
    const yukle = async () => {
      try {
        if (kullanici.rol === 'BIRIM_AMIRI') {
          const liste = await talepleriGetir({ birim: kullanici.birim });
          const sayi = liste.filter(
            (t) => t.durum === 'YENI' || t.durum === 'ONAY_BEKLIYOR',
          ).length;
          if (!iptal) setBadge(sayi);
        } else if (kullanici.rol === 'ADMIN') {
          const esikSonuc = await satinAlmaEsigiGetir();
          const liste = await talepleriGetir({ durum: 'ONAYLANDI' });
          const sayi = liste.filter(
            (t) => (t.tutarTahmini ?? 0) >= esikSonuc.deger && t.onay2Id === null,
          ).length;
          if (!iptal) setBadge(sayi);
        } else if (kullanici.rol === 'SATIN_ALMA') {
          const liste = await kuyrukListele({});
          const sayi = liste.reduce(
            (toplam, t) => toplam + (t.bekleyenFormSayisi ?? 0),
            0,
          );
          if (!iptal) setBadge(sayi);
        } else {
          if (!iptal) setBadge(0);
        }
      } catch {
        if (!iptal) setBadge(0);
      }
    };
    yukle();
    const zamanlayici = setInterval(yukle, 30000);
    return () => {
      iptal = true;
      clearInterval(zamanlayici);
    };
  }, [kullanici, degisimSayaci]);

  if (!kullanici) {
    return null;
  }
  return (
    <header className="ustbar">
      <div className="ustbar-ic">
        <NavLink to="/" className="marka">
          <span className="marka-isaret">M</span>
          <span>Musfar Talep</span>
        </NavLink>

        <nav className="menu" aria-label={t('menu.anaMenu')}>
          <NavLink to="/" end>
            {t('menu.talepler')}
            {kullanici.rol === 'BIRIM_AMIRI' && badge > 0 && (
              <span className="menu-rozet">{badge} {t('menu.kararBekliyor')}</span>
            )}
            {kullanici.rol === 'ADMIN' && badge > 0 && (
              <span className="menu-rozet">{badge} {t('menu.ikinciOnayBekliyor')}</span>
            )}
          </NavLink>
          <NavLink to="/yeni">{t('menu.yeniTalep')}</NavLink>
          <NavLink to="/cop-kutusu">{t('menu.copKutusu')}</NavLink>
          {(kullanici.rol === 'ADMIN' || kullanici.rol === 'SATIN_ALMA') && (
            <NavLink to="/satin-alma/kuyruk" end>
              {t('menu.satinAlmaKuyrugu')}
              {badge > 0 && (
                <span className="menu-rozet">
                  {badge}
                  {kullanici.rol === 'SATIN_ALMA'
                    ? t('satinAlma.bekleyen')
                    : t('menu.ikinciOnayBekliyor')}
                </span>
              )}
            </NavLink>
          )}
          {(kullanici.rol === 'ADMIN' || kullanici.rol === 'SATIN_ALMA') && (
            <NavLink to="/satin-alma/pazar-arastirma">{t('menu.satinAlmaPazarArastirma')}</NavLink>
          )}
          {(kullanici.rol === 'ADMIN' || kullanici.rol === 'SATIN_ALMA' || kullanici.rol === 'BIRIM_AMIRI') && (
            <NavLink to="/form-onaylar">
              {t('menu.formOnayYazismalar')}
            </NavLink>
          )}
          {(kullanici.rol === 'ADMIN' || kullanici.rol === 'SATIN_ALMA') && (
            <NavLink to="/tedarikciler">{t('menu.tedarikciler')}</NavLink>
          )}
          {kullanici.rol === 'ADMIN' && (
            <NavLink to="/yonetim/kullanicilar">{t('menu.kullanicilar')}</NavLink>
          )}
        </nav>

        <div className="kullanici-kutu">
          <div className="kullanici-bilgi">
            <strong>{kullanici.adSoyad}</strong>
            <span>
              {t(`rol.${kullanici.rol}`, { defaultValue: kullanici.rol })} • {kullanici.birim}
            </span>
          </div>
          <DilSecici koyu />
          <button type="button" className="dugme kucuk ikincil" onClick={cikisYap}>
            {t('menu.cikis')}
          </button>
        </div>
      </div>
    </header>
  );
}

function Rotalar() {
  const { t } = useTranslation();
  const { kullanici } = useKimlik();

  if (!kullanici) {
    return (
      <Routes>
        <Route path="/giris" element={<Giris />} />
        <Route path="/kayit" element={<Kayit />} />
        <Route path="/kayit/dogrula" element={<KayitDogrula />} />
        <Route path="/sifremi-unuttum" element={<SifremiUnuttum />} />
        <Route path="/sifre-sifirla" element={<SifreSifirla />} />
        <Route path="*" element={<Navigate to="/giris" replace />} />
      </Routes>
    );
  }

  return (
    <>
      <UstBar />
      <main className="kapsayici">
        <Routes>
          <Route path="/" element={<TalepListesi />} />
          <Route path="/yeni" element={<YeniTalep />} />
          <Route path="/cop-kutusu" element={<CopKutusu />} />
          <Route
            path="/satin-alma/kuyruk"
            element={
              kullanici.rol === 'ADMIN' || kullanici.rol === 'SATIN_ALMA'
                ? <SatinAlmaKuyrugu />
                : <div className="uyari uyari-hata">{t('talep.kuyrukYetkisiz')}</div>
            }
          />
          <Route
            path="/satin-alma/pazar-arastirma"
            element={
              kullanici.rol === 'ADMIN' || kullanici.rol === 'SATIN_ALMA'
                ? <SatinAlmaPazarArastirma />
                : <div className="uyari uyari-hata">{t('satinAlmaPazarArastirma.yetkisiz')}</div>
            }
          />
          <Route
            path="/tedarikciler"
            element={
              kullanici.rol === 'ADMIN' || kullanici.rol === 'SATIN_ALMA'
                ? <TedarikciYonetimi />
                : <div className="uyari uyari-hata">{t('tedarikciYonetimi.yetkisiz')}</div>
            }
          />
          <Route
            path="/form-onaylar"
            element={
              kullanici.rol === 'ADMIN' || kullanici.rol === 'SATIN_ALMA' || kullanici.rol === 'BIRIM_AMIRI'
                ? <FormOnayYazismalar />
                : <div className="uyari uyari-hata">{t('formOnay.yetkisiz')}</div>
            }
          />
          <Route path="/yonetim/kullanicilar" element={<Kullanicilar />} />
          <Route path="/talep/:id/satin-alma-formu" element={<SatinAlmaFormuYazdir />} />
          <Route path="/talep/:id" element={<TalepDetay />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
    </>
  );
}

export default function App() {
  return (
    <BrowserRouter>
      <KimlikSaglayici>
        <Rotalar />
      </KimlikSaglayici>
    </BrowserRouter>
  );
}
