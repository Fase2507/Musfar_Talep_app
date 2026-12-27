import { useEffect, useMemo, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { NavLink, matchPath, useLocation } from 'react-router-dom';
import { rozetSayisiGetir } from '../api';
import { useKimlik } from '../auth';
import { useTalepDegisimSayaci } from '../talepDegisimleri';
import { DilSecici } from './DilSecici';

interface MenuOgesi {
  to: string;
  labelKey: string;
  end?: boolean;
  rozetMetin?: string;
}

type AcikMenu = 'grup' | 'profil' | null;

function basHarfler(adSoyad: string): string {
  return (
    adSoyad
      .trim()
      .split(/\s+/)
      .filter(Boolean)
      .slice(0, 2)
      .map((parca) => parca.charAt(0).toLocaleUpperCase('tr-TR'))
      .join('') || '?'
  );
}

export function UstBar() {
  const { t } = useTranslation();
  const { kullanici, cikisYap } = useKimlik();
  const { pathname } = useLocation();
  const [badge, setBadge] = useState<number>(0);
  const [acikMenu, setAcikMenu] = useState<AcikMenu>(null);
  const [mobilAcik, setMobilAcik] = useState(false);
  const degisimSayaci = useTalepDegisimSayaci();

  const grupKapsayiciRef = useRef<HTMLDivElement>(null);
  const grupDugmeRef = useRef<HTMLButtonElement>(null);
  const profilKapsayiciRef = useRef<HTMLDivElement>(null);
  const profilDugmeRef = useRef<HTMLButtonElement>(null);
  const mobilDugmeRef = useRef<HTMLButtonElement>(null);
  const ustbarRef = useRef<HTMLElement>(null);

  useEffect(() => {
    if (!kullanici) {
      return;
    }
    let iptal = false;
    const yukle = async () => {
      try {
        if (
          kullanici.rol === 'BIRIM_AMIRI'
          || kullanici.rol === 'SATIN_ALMA'
          || kullanici.rol === 'ADMIN'
        ) {
          const { sayi } = await rozetSayisiGetir();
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

  useEffect(() => {
    setAcikMenu(null);
    setMobilAcik(false);
  }, [pathname]);

  useEffect(() => {
    if (!acikMenu && !mobilAcik) {
      return;
    }

    const disariTiklama = (event: PointerEvent) => {
      const hedef = event.target as Node | null;
      if (!hedef) return;

      if (acikMenu === 'grup' && grupKapsayiciRef.current && !grupKapsayiciRef.current.contains(hedef)) {
        setAcikMenu(null);
      }
      if (acikMenu === 'profil' && profilKapsayiciRef.current && !profilKapsayiciRef.current.contains(hedef)) {
        setAcikMenu(null);
      }
      if (mobilAcik && ustbarRef.current && !ustbarRef.current.contains(hedef)) {
        setMobilAcik(false);
      }
    };

    const tusBasildi = (event: KeyboardEvent) => {
      if (event.key !== 'Escape') return;
      if (acikMenu === 'grup') {
        setAcikMenu(null);
        grupDugmeRef.current?.focus();
      } else if (acikMenu === 'profil') {
        setAcikMenu(null);
        profilDugmeRef.current?.focus();
      } else if (mobilAcik) {
        setMobilAcik(false);
        mobilDugmeRef.current?.focus();
      }
    };

    document.addEventListener('pointerdown', disariTiklama);
    document.addEventListener('keydown', tusBasildi);
    return () => {
      document.removeEventListener('pointerdown', disariTiklama);
      document.removeEventListener('keydown', tusBasildi);
    };
  }, [acikMenu, mobilAcik]);

  const menuYapisi = useMemo(() => {
    if (!kullanici) {
      return {
        birincilOgeler: [] as MenuOgesi[],
        ikincilOgeler: [] as MenuOgesi[],
        grupBaslikKey: null as string | null,
      };
    }

    if (kullanici.rol === 'SATIN_ALMA') {
      return {
        birincilOgeler: [
          { to: '/', labelKey: 'menu.talepler', end: true },
          {
            to: '/satin-alma/kuyruk',
            labelKey: 'menu.satinAlmaKuyrugu',
            end: true,
            rozetMetin: badge > 0 ? `${badge} ${t('satinAlma.bekleyen')}` : undefined,
          },
          { to: '/satin-alma/pazar-arastirma', labelKey: 'menu.satinAlmaPazarArastirma' },
          { to: '/form-onaylar', labelKey: 'menu.formOnayYazismalar' },
        ] as MenuOgesi[],
        ikincilOgeler: [
          { to: '/yeni', labelKey: 'menu.yeniTalep' },
          { to: '/dashboard', labelKey: 'menu.dashboard' },
          { to: '/tedarikciler', labelKey: 'menu.tedarikciler' },
          { to: '/cop-kutusu', labelKey: 'menu.copKutusu' },
        ] as MenuOgesi[],
        grupBaslikKey: 'menu.diger',
      };
    }

    if (kullanici.rol === 'ADMIN') {
      return {
        birincilOgeler: [
          { to: '/', labelKey: 'menu.talepler', end: true },
          {
            to: '/form-onaylar',
            labelKey: 'menu.formOnayYazismalar',
            rozetMetin: badge > 0 ? `${badge} ${t('satinAlma.bekleyen')}` : undefined,
          },
          { to: '/dashboard', labelKey: 'menu.dashboard' },
        ] as MenuOgesi[],
        ikincilOgeler: [
          { to: '/yeni', labelKey: 'menu.yeniTalep' },
          { to: '/tedarikciler', labelKey: 'menu.tedarikciler' },
          { to: '/yonetim/kullanicilar', labelKey: 'menu.kullanicilar' },
          { to: '/cop-kutusu', labelKey: 'menu.copKutusu' },
        ] as MenuOgesi[],
        grupBaslikKey: 'menu.yonetim',
      };
    }

    return {
      birincilOgeler: [
        {
          to: '/',
          labelKey: 'menu.talepler',
          end: true,
          rozetMetin:
            kullanici.rol === 'BIRIM_AMIRI' && badge > 0
              ? `${badge} ${t('menu.kararBekliyor')}`
              : undefined,
        },
        { to: '/yeni', labelKey: 'menu.yeniTalep' },
        { to: '/cop-kutusu', labelKey: 'menu.copKutusu' },
      ] as MenuOgesi[],
      ikincilOgeler: [] as MenuOgesi[],
      grupBaslikKey: null as string | null,
    };
  }, [kullanici, badge, t]);

  if (!kullanici) {
    return null;
  }

  const ikincilAktif = menuYapisi.ikincilOgeler.some(
    (oge) => matchPath({ path: oge.to, end: oge.end ?? false }, pathname) !== null,
  );
  const avatar = basHarfler(kullanici.adSoyad);
  const rolVeBirim = `${t(`rol.${kullanici.rol}`, { defaultValue: kullanici.rol })} • ${kullanici.birim}`;
  const mobilRozetEtiket =
    kullanici.rol === 'BIRIM_AMIRI' ? t('menu.kararBekliyor') : t('satinAlma.bekleyen');
  const rozetGoster =
    badge > 0
    && (kullanici.rol === 'BIRIM_AMIRI'
      || kullanici.rol === 'SATIN_ALMA'
      || kullanici.rol === 'ADMIN');

  const cikisIsle = () => {
    setAcikMenu(null);
    setMobilAcik(false);
    void cikisYap();
  };

  return (
    <header className="ustbar" ref={ustbarRef}>
      <div className="ustbar-ic">
        <NavLink to="/" className="marka">
          <span className="marka-isaret">M</span>
          <span>Musfar Talep</span>
        </NavLink>

        <nav className="menu" aria-label={t('menu.anaMenu')}>
          {menuYapisi.birincilOgeler.map((oge) => (
            <NavLink key={oge.to} to={oge.to} end={oge.end}>
              {t(oge.labelKey)}
              {oge.rozetMetin && <span className="menu-rozet">{oge.rozetMetin}</span>}
            </NavLink>
          ))}

          {menuYapisi.grupBaslikKey && menuYapisi.ikincilOgeler.length > 0 && (
            <div className="menu-dropdown" ref={grupKapsayiciRef}>
              <button
                type="button"
                ref={grupDugmeRef}
                className={`menu-tetikleyici${ikincilAktif ? ' active' : ''}`}
                aria-expanded={acikMenu === 'grup'}
                aria-haspopup="menu"
                aria-controls="ustbar-grup-menu"
                onClick={() => setAcikMenu((onceki) => (onceki === 'grup' ? null : 'grup'))}
              >
                <span>{t(menuYapisi.grupBaslikKey)}</span>
                <span className="menu-ok" aria-hidden="true">▾</span>
              </button>

              {acikMenu === 'grup' && (
                <div
                  id="ustbar-grup-menu"
                  className="dropdown-panel"
                  role="menu"
                  aria-label={t(menuYapisi.grupBaslikKey)}
                >
                  {menuYapisi.ikincilOgeler.map((oge) => (
                    <NavLink
                      key={oge.to}
                      to={oge.to}
                      end={oge.end}
                      role="menuitem"
                      className="dropdown-oge"
                      onClick={() => setAcikMenu(null)}
                    >
                      {t(oge.labelKey)}
                    </NavLink>
                  ))}
                </div>
              )}
            </div>
          )}
        </nav>

        <div className="profil-menu" ref={profilKapsayiciRef}>
          <button
            type="button"
            ref={profilDugmeRef}
            className={`profil-tetikleyici${acikMenu === 'profil' ? ' acik' : ''}`}
            aria-label={t('menu.hesap')}
            aria-expanded={acikMenu === 'profil'}
            aria-haspopup="menu"
            aria-controls="ustbar-profil-menu"
            onClick={() => setAcikMenu((onceki) => (onceki === 'profil' ? null : 'profil'))}
          >
            <span className="profil-avatar" aria-hidden="true">{avatar}</span>
            <span className="profil-ad">{kullanici.adSoyad}</span>
            <span className="menu-ok" aria-hidden="true">▾</span>
          </button>

          {acikMenu === 'profil' && (
            <div
              id="ustbar-profil-menu"
              className="dropdown-panel profil-panel"
              role="menu"
              aria-label={t('menu.hesap')}
            >
              <div className="profil-panel-ust">
                <strong>{kullanici.adSoyad}</strong>
                <span>{rolVeBirim}</span>
              </div>
              <div className="profil-panel-ayirici" />
              <div className="profil-panel-dil">
                <span className="profil-panel-etiket">{t('menu.dil')}</span>
                <DilSecici />
              </div>
              <div className="profil-panel-ayirici" />
              <button
                type="button"
                role="menuitem"
                className="profil-cikis-dugme"
                onClick={cikisIsle}
              >
                {t('menu.cikis')}
              </button>
            </div>
          )}
        </div>

        <div className="mobil-ust-sag">
          {rozetGoster && (
            <span className="mobil-rozet" aria-label={`${badge} ${mobilRozetEtiket}`}>
              {badge}
            </span>
          )}
          <button
            type="button"
            ref={mobilDugmeRef}
            className={`mobil-menu-dugme${mobilAcik ? ' acik' : ''}`}
            aria-expanded={mobilAcik}
            aria-controls="ustbar-mobil-menu"
            aria-label={t(mobilAcik ? 'menu.menuyuKapat' : 'menu.menuyuAc')}
            onClick={() => setMobilAcik((onceki) => !onceki)}
          >
            {mobilAcik ? (
              <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" aria-hidden="true">
                <path d="M6 6l12 12M18 6L6 18" />
              </svg>
            ) : (
              <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" aria-hidden="true">
                <path d="M4 7h16M4 12h16M4 17h16" />
              </svg>
            )}
          </button>
        </div>
      </div>

      {mobilAcik && (
        <div
          id="ustbar-mobil-menu"
          className="mobil-menu-panel"
          role="navigation"
          aria-label={t('menu.anaMenu')}
        >
          <div className="mobil-menu-grup">
            {menuYapisi.birincilOgeler.map((oge) => (
              <NavLink
                key={oge.to}
                to={oge.to}
                end={oge.end}
                className="mobil-menu-link"
                onClick={() => setMobilAcik(false)}
              >
                <span>{t(oge.labelKey)}</span>
                {oge.rozetMetin && <span className="menu-rozet">{oge.rozetMetin}</span>}
              </NavLink>
            ))}
          </div>

          {menuYapisi.grupBaslikKey && menuYapisi.ikincilOgeler.length > 0 && (
            <div className="mobil-menu-grup mobil-menu-bolum">
              <div className="mobil-menu-baslik">{t(menuYapisi.grupBaslikKey)}</div>
              {menuYapisi.ikincilOgeler.map((oge) => (
                <NavLink
                  key={oge.to}
                  to={oge.to}
                  end={oge.end}
                  className="mobil-menu-link"
                  onClick={() => setMobilAcik(false)}
                >
                  <span>{t(oge.labelKey)}</span>
                </NavLink>
              ))}
            </div>
          )}

          <div className="mobil-menu-hesap">
            <div className="mobil-hesap-ust">
              <span className="profil-avatar" aria-hidden="true">{avatar}</span>
              <div className="mobil-hesap-bilgi">
                <strong>{kullanici.adSoyad}</strong>
                <span>{rolVeBirim}</span>
              </div>
            </div>
            <div className="mobil-hesap-dil">
              <span className="profil-panel-etiket">{t('menu.dil')}</span>
              <DilSecici />
            </div>
            <button
              type="button"
              className="mobil-cikis-dugme"
              onClick={cikisIsle}
            >
              {t('menu.cikis')}
            </button>
          </div>
        </div>
      )}
    </header>
  );
}
