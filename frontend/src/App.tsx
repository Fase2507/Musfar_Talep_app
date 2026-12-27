import { useTranslation } from 'react-i18next';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { KimlikSaglayici, useKimlik } from './auth';
import { UstBar } from './components/UstBar';
import { CopKutusu } from './pages/CopKutusu';
import { Dashboard } from './pages/Dashboard';
import { FormOnayYazismalar } from './pages/FormOnayYazismalar';
import { Giris } from './pages/Giris';
import { Kayit } from './pages/Kayit';
import { KayitDogrula } from './pages/KayitDogrula';
import { Kullanicilar } from './pages/Kullanicilar';
import { SifreSifirla } from './pages/SifreSifirla';
import { SifremiUnuttum } from './pages/SifremiUnuttum';
import { SatinAlmaKuyrugu } from './pages/SatinAlmaKuyrugu';
import { SatinAlmaPazarArastirma } from './pages/SatinAlmaPazarArastirma';
import { TalepDetay } from './pages/TalepDetay';
import { TedarikciYonetimi } from './pages/TedarikciYonetimi';
import { TalepListesi } from './pages/TalepListesi';
import { YeniTalep } from './pages/YeniTalep';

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
              kullanici.rol === 'SATIN_ALMA'
                ? <SatinAlmaKuyrugu />
                : <div className="uyari uyari-hata">{t('talep.kuyrukYetkisiz')}</div>
            }
          />
          <Route
            path="/satin-alma/pazar-arastirma"
            element={
              kullanici.rol === 'SATIN_ALMA'
                ? <SatinAlmaPazarArastirma />
                : <div className="uyari uyari-hata">{t('satinAlmaPazarArastirma.yetkisiz')}</div>
            }
          />
          <Route
            path="/dashboard"
            element={
              kullanici.rol === 'ADMIN' || kullanici.rol === 'SATIN_ALMA'
                ? <Dashboard />
                : <div className="uyari uyari-hata">{t('dashboard.yetkisiz')}</div>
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
              kullanici.rol === 'ADMIN' || kullanici.rol === 'SATIN_ALMA'
                ? <FormOnayYazismalar />
                : <div className="uyari uyari-hata">{t('formOnay.yetkisiz')}</div>
            }
          />
          <Route path="/yonetim/kullanicilar" element={<Kullanicilar />} />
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
