import { useCallback, useEffect, useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link, useNavigate } from 'react-router-dom';
import { useKimlik } from '../auth';
import {
  amirOnay,
  ApiHatasi,
  fkfSofIndir,
  kuyrukListele,
  pazarArastirmaBaslat,
  satinalmaFormuIndir,
  satinalmaFormuOlustur,
  talepTedarikcileri,
  tedarikciFormlariGetir,
  teklifKaydet,
} from '../api';
import { TedarikciSecimModal } from '../components/TedarikciSecimModal';
import { TedarikciFormGonderimModal } from '../components/TedarikciFormGonderimModal';
import { TedarikciFormuIndirmeModal } from '../components/TedarikciFormuIndirmeModal';
import { hataMetni } from '../hata';
import { tarihBicimle, tutarBicimle } from '../types';
import type { Talep, TedarikciFormYazisma, TedarikciSecim } from '../types';

interface TeklifFormu {
  fiyat: string;
  teslimSuresi: string;
  not: string;
}

const BOS_TEKLIF: TeklifFormu = { fiyat: '', teslimSuresi: '', not: '' };

function teklifFormlariOlustur(secimler: TedarikciSecim[]): Record<number, TeklifFormu> {
  return Object.fromEntries(
    secimler.map((secim) => [
      secim.id,
      {
        fiyat: secim.teklifFiyati != null ? String(secim.teklifFiyati) : '',
        teslimSuresi: secim.teslimSuresi ?? '',
        not: secim.teklifNotu ?? '',
      },
    ]),
  );
}

type AsamaKodu =
  | 'TEDARIKCI_SEC'
  | 'FORMU_GONDER'
  | 'TEKLIF_ALINDI'
  | 'YONETICI_BEKLIYOR'
  | 'SATIN_ALINACAK'
  | 'TESLIM_BEKLIYOR'
  | 'REDDEDILDI'
  | 'TAMAMLANDI';

const ASAMA_KODLARI: AsamaKodu[] = [
  'TEDARIKCI_SEC',
  'FORMU_GONDER',
  'TEKLIF_ALINDI',
  'YONETICI_BEKLIYOR',
  'SATIN_ALINACAK',
  'TESLIM_BEKLIYOR',
  'REDDEDILDI',
  'TAMAMLANDI',
];

type SekmeKodu = 'yapilacaklar' | 'yoneticiBekliyor' | 'bitenler' | 'tumu';

type SiralamaKodu = 'varsayilan' | 'yeni' | 'eski';

const YAPILACAKLAR_ASAMALARI: AsamaKodu[] = [
  'TEDARIKCI_SEC',
  'FORMU_GONDER',
  'TEKLIF_ALINDI',
  'SATIN_ALINACAK',
  'TESLIM_BEKLIYOR',
];

function sekmeAsamaKodlari(sekme: SekmeKodu): AsamaKodu[] {
  if (sekme === 'yapilacaklar') {
    return YAPILACAKLAR_ASAMALARI;
  }
  if (sekme === 'yoneticiBekliyor') {
    return ['YONETICI_BEKLIYOR'];
  }
  if (sekme === 'bitenler') {
    return ['REDDEDILDI', 'TAMAMLANDI'];
  }
  return ASAMA_KODLARI;
}

interface AsamaBilgisi {
  kod: AsamaKodu;
  gerekce?: string;
}

function asamaBul(talep: Talep): AsamaBilgisi {
  const d = talep.satinAlmaFormuDurumu;
  if (talep.durum === 'TESLIM_EDILDI' || talep.teslimEdildiMi || d === 'TESLIM_EDILDI') {
    return { kod: 'TAMAMLANDI' };
  }
  if (talep.durum === 'SATIN_ALINDI' || talep.satinAlindiMi) {
    return { kod: 'TESLIM_BEKLIYOR' };
  }
  if (d === 'REDDEDILDI') {
    return { kod: 'REDDEDILDI', gerekce: talep.redGerekcesi ?? talep.amirOnayNotu ?? undefined };
  }
  const bekleyenForm = talep.bekleyenFormSayisi ?? 0;
  if (bekleyenForm > 0 && d !== 'TEKLIF_ALINDI') {
    return { kod: 'YONETICI_BEKLIYOR' };
  }
  if (
    talep.etkinAmirFormDurumu === 'REDDEDILDI'
    && bekleyenForm === 0
    && d !== 'ONAYLANDI'
  ) {
    return { kod: 'REDDEDILDI', gerekce: talep.etkinAmirOnayNotu ?? undefined };
  }
  if (d === 'ONAYLANDI' || (talep.etkinAmirFormDurumu === 'ONAYLANDI' && bekleyenForm === 0)) {
    return { kod: 'SATIN_ALINACAK' };
  }
  if (d === 'AMIR_ONAYI_BEKLIYOR') {
    return { kod: 'YONETICI_BEKLIYOR' };
  }
  if (d === 'TEKLIF_ALINDI') {
    return { kod: 'TEKLIF_ALINDI' };
  }
  if (d === 'TEKLIF_GONDERILDI') {
    return { kod: 'FORMU_GONDER' };
  }
  return { kod: 'TEDARIKCI_SEC' };
}

function aciliyetOnceligi(aciliyet: string | undefined): number {
  if (aciliyet === 'YUKSEK') return 3;
  if (aciliyet === 'ORTA') return 2;
  if (aciliyet === 'DUSUK') return 1;
  return 0;
}

function beklemeGunuHesapla(createdAt: string | undefined): number | null {
  if (!createdAt) {
    return null;
  }
  const zaman = new Date(createdAt).getTime();
  if (Number.isNaN(zaman)) {
    return null;
  }
  const gun = Math.floor((Date.now() - zaman) / 86_400_000);
  return gun < 0 ? 0 : gun;
}

function enDusukTeklif(secimler: TedarikciSecim[]): number | null {
  const fiyatlar = secimler
    .map((secim) => secim.teklifFiyati)
    .filter((fiyat): fiyat is number => fiyat != null && fiyat > 0);
  return fiyatlar.length > 0 ? Math.min(...fiyatlar) : null;
}

function hesaplananTutar(talep: Talep, enDusukFiyat: number | null | undefined): number | null {
  if (talep.miktar == null || talep.miktar <= 0) {
    return null;
  }
  const adaylar = [enDusukFiyat, talep.teklifFiyati]
    .filter((fiyat): fiyat is number => fiyat != null && fiyat > 0);
  if (adaylar.length === 0) {
    return null;
  }
  return Math.min(...adaylar) * talep.miktar;
}

export function SatinAlmaPazarArastirma() {
  const { t, i18n } = useTranslation();
  const { kullanici } = useKimlik();
  const navigate = useNavigate();
  const dil = i18n.resolvedLanguage ?? i18n.language;

  const yetkili =
    kullanici?.rol === 'ADMIN' || kullanici?.rol === 'SATIN_ALMA';
  const birimAmiri = kullanici?.rol === 'BIRIM_AMIRI';

  const [yukleniyor, setYukleniyor] = useState(true);
  const [hata, setHata] = useState<unknown>(null);
  const [oturumSonaErdi, setOturumSonaErdi] = useState(false);
  const [asamaSecim, setAsamaSecim] = useState('');
  const [sekme, setSekme] = useState<SekmeKodu>('yapilacaklar');
  const [acikMenuId, setAcikMenuId] = useState<number | null>(null);
  const [birimSecim, setBirimSecim] = useState('');
  const [arama, setArama] = useState('');
  const [siralama, setSiralama] = useState<SiralamaKodu>('varsayilan');
  const [talepler, setTalepler] = useState<Talep[]>([]);
  const [bildirim, setBildirim] = useState<string | null>(null);

  const [islemde, setIslemde] = useState<number | null>(null);
  const [onayDialog, setOnayDialog] = useState<{ talep: Talep; onay: boolean } | null>(null);
  const [onayYazismalar, setOnayYazismalar] = useState<TedarikciFormYazisma[]>([]);
  const [onayGerekce, setOnayGerekce] = useState('');

  const [secimTalepId, setSecimTalepId] = useState<number | null>(null);
  const [yoneticiGonderimTalebi, setYoneticiGonderimTalebi] = useState<Talep | null>(null);
  const [tedarikciAdlari, setTedarikciAdlari] = useState<Record<number, string>>({});
  const [tedarikciEnDusukFiyatlari, setTedarikciEnDusukFiyatlari] = useState<Record<number, number | null>>({});
  const [tedarikciYuklenen, setTedarikciYuklenen] = useState<Set<number>>(new Set());
  const [formGonderimTalep, setFormGonderimTalep] = useState<Talep | null>(null);

  const [teklifTalep, setTeklifTalep] = useState<Talep | null>(null);
  const [teklifTedarikcileri, setTeklifTedarikcileri] = useState<TedarikciSecim[]>([]);
  const [teklifFormlari, setTeklifFormlari] = useState<Record<number, TeklifFormu>>({});
  const [teklifKaydedilen, setTeklifKaydedilen] = useState<number | null>(null);

  const [pdfDialog, setPdfDialog] = useState<{
    talep: Talep;
    tedarikciler: TedarikciSecim[];
    seciliId: number | null;
  } | null>(null);
  const [pdfIndiriliyor, setPdfIndiriliyor] = useState(false);

  const yukle = useCallback(async () => {
    if (!yetkili && !birimAmiri) {
      setYukleniyor(false);
      return;
    }
    setYukleniyor(true);
    setHata(null);
    setOturumSonaErdi(false);
    try {
      const liste = await kuyrukListele({
        birim: birimSecim || undefined,
        arama: arama.trim() || undefined,
      });
      const filtreli = birimAmiri
        ? liste.filter((t) => t.birim === kullanici?.birim)
        : liste;
      setTalepler(filtreli);

      const bekleyen = filtreli.filter(
        (t) => !tedarikciYuklenen.has(t.id)
          && ((t.satinAlmaFormuDurumu != null && t.satinAlmaFormuDurumu !== 'BEKLIYOR')
            || t.durum === 'TESLIM_EDILDI'
            || t.durum === 'SATIN_ALINDI'
            || t.teslimEdildiMi
            || t.satinAlindiMi
            || (t.miktar != null && t.miktar > 0)),
      );
      if (bekleyen.length > 0) {
        const adlar = { ...tedarikciAdlari };
        const fiyatlar = { ...tedarikciEnDusukFiyatlari };
        const yeniler = new Set(tedarikciYuklenen);
        await Promise.all(
          bekleyen.map(async (talep) => {
            try {
              const secimler = await talepTedarikcileri(talep.id);
              adlar[talep.id] = secimler.map((s) => s.ad).join(', ');
              fiyatlar[talep.id] = enDusukTeklif(secimler);
              yeniler.add(talep.id);
            } catch {
              if (talep.tedarikciListesi && talep.tedarikciListesi.trim()) {
                adlar[talep.id] = talep.tedarikciListesi.trim();
              }
              fiyatlar[talep.id] = fiyatlar[talep.id] ?? null;
            }
          }),
        );
        setTedarikciAdlari(adlar);
        setTedarikciEnDusukFiyatlari(fiyatlar);
        setTedarikciYuklenen(yeniler);
      }
    } catch (e) {
      if (e instanceof ApiHatasi && e.durumKodu === 401) {
        setOturumSonaErdi(true);
      }
      setHata(e);
    } finally {
      setYukleniyor(false);
    }
  }, [birimSecim, arama, yetkili, birimAmiri, kullanici?.birim, tedarikciYuklenen]);

  useEffect(() => {
    const oturumSonaErdiDinle = () => {
      setOturumSonaErdi(true);
      setYukleniyor(false);
    };
    window.addEventListener('musfar:oturum-suresi-doldu', oturumSonaErdiDinle);
    return () => window.removeEventListener('musfar:oturum-suresi-doldu', oturumSonaErdiDinle);
  }, []);

  useEffect(() => {
    if (acikMenuId === null) {
      return;
    }
    const kapat = (olay: MouseEvent | KeyboardEvent) => {
      if (olay instanceof KeyboardEvent) {
        if (olay.key === 'Escape') {
          setAcikMenuId(null);
        }
        return;
      }
      const hedef = olay.target as HTMLElement | null;
      if (!hedef?.closest('.pazar-islem-sarmal')) {
        setAcikMenuId(null);
      }
    };
    document.addEventListener('mousedown', kapat);
    document.addEventListener('keydown', kapat);
    return () => {
      document.removeEventListener('mousedown', kapat);
      document.removeEventListener('keydown', kapat);
    };
  }, [acikMenuId]);

  useEffect(() => {
    if (!kullanici) {
      return;
    }
    yukle();
  }, [kullanici, yukle]);

  const asamaMap = useMemo(() => {
    const map = new Map<number, AsamaBilgisi>();
    talepler.forEach((talep) => map.set(talep.id, asamaBul(talep)));
    return map;
  }, [talepler]);

  const sekmeSayaclari = useMemo(() => {
    let yapilacaklar = 0;
    let yoneticiBekliyor = 0;
    let bitenler = 0;
    asamaMap.forEach((bilgi) => {
      if (YAPILACAKLAR_ASAMALARI.includes(bilgi.kod)) {
        yapilacaklar += 1;
      } else if (bilgi.kod === 'YONETICI_BEKLIYOR') {
        yoneticiBekliyor += 1;
      } else if (bilgi.kod === 'TAMAMLANDI' || bilgi.kod === 'REDDEDILDI') {
        bitenler += 1;
      }
    });
    return { yapilacaklar, yoneticiBekliyor, bitenler, tumu: talepler.length };
  }, [asamaMap, talepler.length]);

  const mevcutAsamalar = useMemo(() => {
    const bulunan = new Set<AsamaKodu>();
    asamaMap.forEach((bilgi) => bulunan.add(bilgi.kod));
    const sekmedekiler = new Set<AsamaKodu>(sekmeAsamaKodlari(sekme));
    return ASAMA_KODLARI.filter((kod) => bulunan.has(kod) && sekmedekiler.has(kod));
  }, [asamaMap, sekme]);

  const siraliTalepler = useMemo(() => {
    const zamanAl = (talep: Talep): number | null => {
      if (!talep.createdAt) {
        return null;
      }
      const zaman = new Date(talep.createdAt).getTime();
      return Number.isNaN(zaman) ? null : zaman;
    };
    const filtreli = talepler.filter((talep) => {
      const bilgi = asamaMap.get(talep.id);
      if (!bilgi) {
        return false;
      }
      if (asamaSecim && bilgi.kod !== asamaSecim) {
        return false;
      }
      if (sekme === 'tumu') {
        return true;
      }
      return sekmeAsamaKodlari(sekme).includes(bilgi.kod);
    });
    if (siralama === 'yeni') {
      return filtreli.sort((a, b) => {
        const aZaman = zamanAl(a);
        const bZaman = zamanAl(b);
        if (aZaman === null && bZaman === null) {
          return b.id - a.id;
        }
        if (aZaman === null) {
          return 1;
        }
        if (bZaman === null) {
          return -1;
        }
        if (aZaman !== bZaman) {
          return bZaman - aZaman;
        }
        return b.id - a.id;
      });
    }
    if (siralama === 'eski') {
      return filtreli.sort((a, b) => {
        const aZaman = zamanAl(a);
        const bZaman = zamanAl(b);
        if (aZaman === null && bZaman === null) {
          return a.id - b.id;
        }
        if (aZaman === null) {
          return 1;
        }
        if (bZaman === null) {
          return -1;
        }
        if (aZaman !== bZaman) {
          return aZaman - bZaman;
        }
        return a.id - b.id;
      });
    }
    return filtreli.sort((a, b) => {
      const once = aciliyetOnceligi(b.aciliyet) - aciliyetOnceligi(a.aciliyet);
      if (once !== 0) {
        return once;
      }
      const aZaman = zamanAl(a);
      const bZaman = zamanAl(b);
      if (aZaman === null && bZaman === null) {
        return a.id - b.id;
      }
      if (aZaman === null) {
        return 1;
      }
      if (bZaman === null) {
        return -1;
      }
      if (aZaman !== bZaman) {
        return aZaman - bZaman;
      }
      return a.id - b.id;
    });
  }, [talepler, asamaMap, asamaSecim, sekme, siralama]);

  const birimler = [...new Set(talepler.map((talep) => talep.birim))].sort();

  const baslatPazarArastirmasi = (talep: Talep) => {
    setSecimTalepId(talep.id);
    setHata(null);
  };

  const onTedarikcilerSecili = async (idler: number[]) => {
    if (!secimTalepId) {
      return;
    }
    setIslemde(secimTalepId);
    setHata(null);
    try {
      await pazarArastirmaBaslat(secimTalepId, {
        tedarikciIdList: idler,
      });
      setBildirim(t('satinAlmaPazarArastirma.baslatildi'));
      setSecimTalepId(null);
      yukle();
    } catch (e) {
      setSecimTalepId(null);
      setHata(e);
    } finally {
      setIslemde(null);
    }
  };

  const kaydetTeklif = async (talep: Talep) => {
    setTeklifTalep(talep);
    setTeklifTedarikcileri([]);
    setTeklifFormlari({});
    setIslemde(talep.id);
    setHata(null);
    try {
      const secimler = await talepTedarikcileri(talep.id);
      setTeklifTedarikcileri(secimler);
      setTeklifFormlari(teklifFormlariOlustur(secimler));
    } catch (e) {
      setTeklifTalep(null);
      setHata(e);
    } finally {
      setIslemde(null);
    }
  };

  const teklifAlaniGuncelle = (tedarikciId: number, alan: keyof TeklifFormu, deger: string) => {
    setTeklifFormlari((mevcut) => ({
      ...mevcut,
      [tedarikciId]: { ...(mevcut[tedarikciId] ?? BOS_TEKLIF), [alan]: deger },
    }));
  };

  const teklifKaydetIslem = async (tedarikciId: number) => {
    if (!teklifTalep) {
      return;
    }
    const form = teklifFormlari[tedarikciId] ?? BOS_TEKLIF;
    const fiyat = Number(form.fiyat);
    if (!fiyat || fiyat <= 0) {
      setHata(t('satinAlmaPazarArastirma.hataFiyat'));
      return;
    }
    setTeklifKaydedilen(tedarikciId);
    setHata(null);
    try {
      await teklifKaydet(teklifTalep.id, {
        tedarikciId,
        fiyat,
        teslimSuresi: form.teslimSuresi.trim(),
        not: form.not.trim(),
      });
      const guncel = await talepTedarikcileri(teklifTalep.id);
      const kaydedilen = guncel.find((secim) => secim.id === tedarikciId);
      setTeklifTedarikcileri(guncel);
      setTeklifFormlari((mevcut) => {
        const sonraki = { ...mevcut };
        if (kaydedilen) {
          sonraki[tedarikciId] = {
            fiyat: kaydedilen.teklifFiyati != null ? String(kaydedilen.teklifFiyati) : form.fiyat,
            teslimSuresi: kaydedilen.teslimSuresi ?? form.teslimSuresi,
            not: kaydedilen.teklifNotu ?? form.not,
          };
        }
        return sonraki;
      });
      setBildirim(t('satinAlmaPazarArastirma.teklifKaydedildi'));
      yukle();
    } catch (e) {
      setHata(e);
    } finally {
      setTeklifKaydedilen(null);
    }
  };

  const formuOlustur = async (talep: Talep) => {
    setIslemde(talep.id);
    setHata(null);
    try {
      await satinalmaFormuOlustur(talep.id);
      setYoneticiGonderimTalebi(null);
      setBildirim(t('satinAlmaPazarArastirma.formOlusturuldu'));
      yukle();
    } catch (e) {
      setYoneticiGonderimTalebi(null);
      setHata(e);
    } finally {
      setIslemde(null);
    }
  };

  const onayIste = (talep: Talep, onay: boolean) => {
    setOnayDialog({ talep, onay });
    setOnayGerekce('');
    setOnayYazismalar([]);
    tedarikciFormlariGetir(talep.id)
      .then((y) => setOnayYazismalar(y))
      .catch(() => setOnayYazismalar([]));
  };

  const amirOnayIslem = async () => {
    if (!onayDialog) {
      return;
    }
    if (!onayDialog.onay && onayGerekce.trim().length < 5) {
      setHata(t('satinAlmaPazarArastirma.hataGerekceKisa'));
      return;
    }
    setIslemde(onayDialog.talep.id);
    setHata(null);
    try {
      await amirOnay(onayDialog.talep.id, {
        onay: onayDialog.onay,
        gerekce: onayGerekce.trim(),
      });
      setBildirim(
        onayDialog.onay
          ? t('satinAlmaPazarArastirma.amirOnaylandi')
          : t('satinAlmaPazarArastirma.amirReddedildi'),
      );
      setOnayDialog(null);
      setTalepler((mevcut) =>
        mevcut.map((t) =>
          t.id === onayDialog.talep.id
            ? { ...t, satinAlmaFormuDurumu: onayDialog.onay ? 'ONAYLANDI' : 'REDDEDILDI' }
            : t,
        ),
      );
      yukle();
    } catch (e) {
      setOnayDialog(null);
      setHata(e);
    } finally {
      setIslemde(null);
    }
  };

  const pdfIndir = async (talep: Talep, tedarikciId: number) => {
    setHata(null);
    setBildirim(null);
    setPdfIndiriliyor(true);
    try {
      await satinalmaFormuIndir(talep.id, tedarikciId);
      setPdfDialog(null);
      setBildirim(t('satinAlmaPazarArastirma.pdfIndirildi'));
    } catch (e) {
      if (e && typeof e === 'object' && 'kod' in e) {
        setHata(e);
      } else {
        setHata('satinAlmaPazarArastirma.pdfIndirmeHatasi');
      }
    } finally {
      setPdfIndiriliyor(false);
    }
  };

  const fkfSofIndirIslem = async (talep: Talep) => {
    setHata(null);
    setBildirim(null);
    setIslemde(talep.id);
    try {
      await fkfSofIndir(talep.id);
    } catch (e) {
      if (e && typeof e === 'object' && 'kod' in e) {
        setHata(e);
      } else {
        setHata('satinAlmaPazarArastirma.fkfSofIndirmeHatasi');
      }
    } finally {
      setIslemde(null);
    }
  };

  const indirPdf = async (talep: Talep) => {
    setHata(null);
    setBildirim(null);
    setIslemde(talep.id);
    try {
      const secimler = await talepTedarikcileri(talep.id);
      if (secimler.length === 0) {
        setHata(t('satinAlmaPazarArastirma.pdfTedarikciYok'));
        return;
      }
      if (secimler.length === 1) {
        await pdfIndir(talep, secimler[0].id);
        return;
      }
      setPdfDialog({ talep, tedarikciler: secimler, seciliId: null });
    } catch (e) {
      if (e && typeof e === 'object' && 'kod' in e) {
        setHata(e);
      } else {
        setHata('satinAlmaPazarArastirma.pdfIndirmeHatasi');
      }
    } finally {
      setIslemde(null);
    }
  };

  const tedarikciAdListesi = (talep: Talep): string[] => {
    const dtoListesi = talep.tedarikciListesi?.trim() ?? '';
    const ham = tedarikciAdlari[talep.id];
    const bitenSatir = talep.durum === 'TESLIM_EDILDI' || talep.teslimEdildiMi
      || talep.durum === 'SATIN_ALINDI' || talep.satinAlindiMi
      || talep.durum === 'REDDEDILDI';
    const kaynak = dtoListesi && dtoListesi !== '-'
      ? dtoListesi
      : ham && ham !== '-'
        ? ham
        : '';
    if (!kaynak) {
      return [];
    }
    if (!bitenSatir
      && (talep.satinAlmaFormuDurumu == null || talep.satinAlmaFormuDurumu === 'BEKLIYOR')
      && !dtoListesi) {
      return [];
    }
    return kaynak.split(/[,;]/).map((ad) => ad.trim()).filter(Boolean);
  };

  const anaIslemTuru = (talep: Talep): 'baslat' | 'formModal' | 'yonetici' | null => {
    if (!yetkili) {
      return null;
    }
    const kod = asamaBul(talep).kod;
    if (kod === 'TEDARIKCI_SEC' && eylemGorunur(talep, 'baslat')) {
      return 'baslat';
    }
    if (kod === 'FORMU_GONDER' && eylemGorunur(talep, 'mailGonder')) {
      return 'formModal';
    }
    if (kod === 'TEKLIF_ALINDI' && eylemGorunur(talep, 'form')) {
      return 'yonetici';
    }
    return null;
  };

  const eylemGorunur = (talep: Talep, eylem: string): boolean => {
    const d = talep.satinAlmaFormuDurumu;
    const anaDurum = talep.durum;
    switch (eylem) {
      case 'baslat':
        return anaDurum === 'ONAYLANDI' && (d == null || d === 'BEKLIYOR');
      case 'teklif':
        return d != null && d !== 'BEKLIYOR';
      case 'form':
        return d === 'TEKLIF_ALINDI';
      case 'mailGonder':
        return d === 'TEKLIF_GONDERILDI'
          || d === 'TEKLIF_ALINDI'
          || d === 'AMIR_ONAYI_BEKLIYOR'
          || d === 'ONAYLANDI'
          || d === 'REDDEDILDI';
      case 'amir':
        return d === 'AMIR_ONAYI_BEKLIYOR';
      case 'pdf':
        return d === 'ONAYLANDI';
      default:
        return false;
    }
  };

  if (!kullanici) {
    return null;
  }

  if (!yetkili && !birimAmiri) {
    return (
      <div className="sayfa">
        <div className="uyari uyari-hata">
          {t('satinAlmaPazarArastirma.yetkisiz')}
        </div>
      </div>
    );
  }

  const birimAmiriUyarisi = birimAmiri && !yetkili;
  const teklifDusukFiyat = enDusukTeklif(teklifTedarikcileri);
  const sekmeEtiketAnahtari =
    sekme === 'yapilacaklar'
      ? 'satinAlmaPazarArastirma.sekmeYapilacaklar'
      : sekme === 'yoneticiBekliyor'
        ? 'satinAlmaPazarArastirma.sekmeYoneticiBekliyor'
        : sekme === 'bitenler'
          ? 'satinAlmaPazarArastirma.sekmeBittenler'
          : 'satinAlmaPazarArastirma.sekmeTumu';

  return (
    <div className="sayfa">
      <div className="sayfa-baslik">
        <div>
          <h1>{t('satinAlmaPazarArastirma.baslik')}</h1>
          <p className="soluk">{t('satinAlmaPazarArastirma.altBaslik')}</p>
        </div>
      </div>

      {bildirim && <div className="uyari uyari-basari">{bildirim}</div>}
      {hata !== null && <div className="uyari uyari-hata">{hataMetni(hata, t)}</div>}
      {oturumSonaErdi && (
        <div className="uyari uyari-hata">{t('satinAlmaPazarArastirma.oturumSonaErdi')}</div>
      )}
      {birimAmiriUyarisi && (
        <div className="uyari uyari-bilgi">
          {t('satinAlmaPazarArastirma.birimAmiriUyari')}
        </div>
      )}

      <div className="pazar-sekmeler" role="tablist" aria-label={t('satinAlmaPazarArastirma.sekmelerAria')}>
        <button
          type="button"
          role="tab"
          aria-selected={sekme === 'yapilacaklar'}
          className={`pazar-sekme${sekme === 'yapilacaklar' ? ' aktif' : ''}`}
          onClick={() => setSekme('yapilacaklar')}
        >
          {t('satinAlmaPazarArastirma.sekmeYapilacaklar')} ({sekmeSayaclari.yapilacaklar})
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={sekme === 'yoneticiBekliyor'}
          className={`pazar-sekme${sekme === 'yoneticiBekliyor' ? ' aktif' : ''}`}
          onClick={() => setSekme('yoneticiBekliyor')}
        >
          {t('satinAlmaPazarArastirma.sekmeYoneticiBekliyor')} ({sekmeSayaclari.yoneticiBekliyor})
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={sekme === 'bitenler'}
          className={`pazar-sekme${sekme === 'bitenler' ? ' aktif' : ''}`}
          onClick={() => setSekme('bitenler')}
        >
          {t('satinAlmaPazarArastirma.sekmeBittenler')} ({sekmeSayaclari.bitenler})
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={sekme === 'tumu'}
          className={`pazar-sekme${sekme === 'tumu' ? ' aktif' : ''}`}
          onClick={() => setSekme('tumu')}
        >
          {t('satinAlmaPazarArastirma.sekmeTumu')} ({sekmeSayaclari.tumu})
        </button>
      </div>

      <div className="filtreler">
        <input
          type="search"
          value={arama}
          onChange={(e) => setArama(e.target.value)}
          placeholder={t('satinAlmaPazarArastirma.aramaPlaceholder')}
          aria-label={t('satinAlmaPazarArastirma.aramaPlaceholder')}
        />
        <select
          value={asamaSecim}
          onChange={(e) => setAsamaSecim(e.target.value)}
          aria-label={t('satinAlmaPazarArastirma.asamaFiltreAria')}
        >
          <option value="">{t('satinAlmaPazarArastirma.asamaTumu')}</option>
          {mevcutAsamalar.map((kod) => (
            <option key={kod} value={kod}>
              {t(`satinAlmaPazarArastirma.asama.${kod}`)}
            </option>
          ))}
        </select>
        <select value={birimSecim} onChange={(e) => setBirimSecim(e.target.value)} aria-label={t('satinAlmaPazarArastirma.birimFiltreAria')}>
          <option value="">{t('satinAlma.tumBirimler')}</option>
          {birimler.map((b) => (
            <option key={b} value={b}>{b}</option>
          ))}
        </select>
        <select
          value={siralama}
          onChange={(e) => setSiralama(e.target.value as SiralamaKodu)}
          aria-label={t('satinAlmaPazarArastirma.siralamaAria')}
        >
          <option value="varsayilan">{t('satinAlmaPazarArastirma.siralamaVarsayilan')}</option>
          <option value="yeni">{t('satinAlmaPazarArastirma.siralamaYeni')}</option>
          <option value="eski">{t('satinAlmaPazarArastirma.siralamaEski')}</option>
        </select>
      </div>

      <p className="sonuc-sayisi">
        {yukleniyor ? t('liste.yukleniyor') : t('liste.sonuc', { count: siraliTalepler.length })}
      </p>

      {!yukleniyor && hata === null && siraliTalepler.length === 0 && (
        <div className="bos-durum">
          {asamaSecim ? (
            <>
              <h2>{t('satinAlmaPazarArastirma.bosAsamaBaslik')}</h2>
              <p>
                {t('satinAlmaPazarArastirma.bosAsamaMetin', {
                  asama: t(`satinAlmaPazarArastirma.asama.${asamaSecim}`),
                  sekme: t(sekmeEtiketAnahtari),
                })}
              </p>
            </>
          ) : (
            <>
              <h2>{t('satinAlmaPazarArastirma.bos')}</h2>
              <p>{t('satinAlmaPazarArastirma.bosMetin')}</p>
            </>
          )}
        </div>
      )}

      <div className="tablo-sarmal">
        <table className="kuyruk-tablo pazar-tablo">
          <thead>
            <tr>
              <th>{t('satinAlmaPazarArastirma.tabloTalep')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloBirim')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloKategori')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloTutar')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloAsama')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloTedarikciler')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloTarih')}</th>
              <th>{t('satinAlmaPazarArastirma.tabloIslem')}</th>
            </tr>
          </thead>
          <tbody>
            {siraliTalepler.map((talep) => {
              const asama = asamaMap.get(talep.id) ?? asamaBul(talep);
              const adlar = tedarikciAdListesi(talep);
              const anaTur = anaIslemTuru(talep);
              const gun = beklemeGunuHesapla(talep.createdAt);
              const menuAcik = acikMenuId === talep.id;
              const bitenSatir = asama.kod === 'TAMAMLANDI' || asama.kod === 'REDDEDILDI';
              const teklifMenuGoster =
                !bitenSatir
                && asama.kod !== 'YONETICI_BEKLIYOR'
                && eylemGorunur(talep, 'teklif')
                && yetkili;
              const formMenuGoster =
                !bitenSatir
                && anaTur !== 'formModal'
                && eylemGorunur(talep, 'mailGonder')
                && yetkili;
              const baslatMenuGoster =
                anaTur !== 'baslat' && eylemGorunur(talep, 'baslat') && yetkili;
              const yoneticiMenuGoster =
                anaTur !== 'yonetici' && eylemGorunur(talep, 'form') && yetkili;
              const amirMenuGoster =
                eylemGorunur(talep, 'amir') && kullanici?.rol === 'ADMIN';
              const pdfMenuGoster = eylemGorunur(talep, 'pdf') && yetkili;
              const fkfSofMenuGoster = !bitenSatir && yetkili;
              const kuyrugaGitMenuGoster = asama.kod === 'SATIN_ALINACAK' && yetkili;
              const menuVarMi =
                baslatMenuGoster
                || teklifMenuGoster
                || formMenuGoster
                || yoneticiMenuGoster
                || amirMenuGoster
                || pdfMenuGoster
                || fkfSofMenuGoster
                || kuyrugaGitMenuGoster;
              return (
              <tr key={talep.id}>
                <td data-etiket={t('satinAlmaPazarArastirma.tabloTalep')}>
                  <Link to={`/talep/${talep.id}`} className="talep-baslik">
                    {talep.baslik}
                  </Link>
                  {talep.aciliyet ? (
                    <span className={`aciliyet-rozeti aciliyet-${talep.aciliyet.toLowerCase()}`}>
                      {t(`aciliyet.${talep.aciliyet}`, { defaultValue: talep.aciliyet })}
                    </span>
                  ) : (
                    <span className="soluk">{t('satinAlmaPazarArastirma.aciliyetYok')}</span>
                  )}
                  {gun != null && asama.kod !== 'TAMAMLANDI' && asama.kod !== 'REDDEDILDI' && (
                    <span className="soluk bekleme-metin">
                      {gun === 0
                        ? t('satinAlmaPazarArastirma.beklemeBugun')
                        : t('satinAlmaPazarArastirma.beklemeGun', { gun })}
                    </span>
                  )}
                </td>
                <td data-etiket={t('satinAlmaPazarArastirma.tabloBirim')}>{talep.birim}</td>
                <td data-etiket={t('satinAlmaPazarArastirma.tabloKategori')}>{t(`kategori.${talep.kategori}`, { defaultValue: talep.kategori })}</td>
                <td data-etiket={t('satinAlmaPazarArastirma.tabloTutar')}>
                  {tutarBicimle(hesaplananTutar(talep, tedarikciEnDusukFiyatlari[talep.id]), dil) ?? (
                    <span className="soluk">{t('satinAlmaPazarArastirma.tutarYok')}</span>
                  )}
                  {hesaplananTutar(talep, tedarikciEnDusukFiyatlari[talep.id]) != null && talep.miktar != null && (
                    <span className="soluk satir-miktar">
                      {' • '}{t('satinAlmaPazarArastirma.adetKisa', { miktar: talep.miktar })}
                    </span>
                  )}
                </td>
                <td data-etiket={t('satinAlmaPazarArastirma.tabloAsama')}>
                  <span className={`asama-etiketi asama-${asama.kod.toLowerCase().replace(/_/g, '-')}`}>
                    {t(`satinAlmaPazarArastirma.asama.${asama.kod}`)}
                  </span>
                  {asama.gerekce && (
                    <span className="soluk asama-gerekce">{asama.gerekce}</span>
                  )}
                </td>
                <td data-etiket={t('satinAlmaPazarArastirma.tabloTedarikciler')}>
                  {adlar.length === 0 ? (
                    <span className="soluk">{t('satinAlmaPazarArastirma.tedarikciYok')}</span>
                  ) : (
                    <span title={adlar.join(', ')}>
                      {t('satinAlmaPazarArastirma.tedarikciSayisi', { count: adlar.length })}
                      {': '}
                      {adlar.slice(0, 2).join(', ')}
                      {adlar.length > 2 && (
                        <span className="soluk">{` +${adlar.length - 2}`}</span>
                      )}
                    </span>
                  )}
                </td>
                <td data-etiket={t('satinAlmaPazarArastirma.tabloTarih')}>{tarihBicimle(talep.createdAt, dil)}</td>
                <td data-etiket={t('satinAlmaPazarArastirma.tabloIslem')} className="islem-hucresi">
                  <div className="pazar-islem-sarmal">
                    {anaTur === 'baslat' && (
                      <button
                        type="button"
                        className="dugme kucuk pazar-ana-dugme"
                        onClick={() => baslatPazarArastirmasi(talep)}
                        disabled={yukleniyor || islemde !== null}
                      >
                        {t('satinAlmaPazarArastirma.anaTedarikciSec')}
                      </button>
                    )}
                    {anaTur === 'formModal' && (
                      <button
                        type="button"
                        className="dugme kucuk pazar-ana-dugme"
                        onClick={() => {
                          setHata(null);
                          setFormGonderimTalep(talep);
                        }}
                        disabled={yukleniyor || islemde !== null}
                      >
                        {t('satinAlmaPazarArastirma.anaFormuGonder')}
                      </button>
                    )}
                    {anaTur === 'yonetici' && (
                      <button
                        type="button"
                        className="dugme kucuk pazar-ana-dugme"
                        onClick={() => {
                          setHata(null);
                          setYoneticiGonderimTalebi(talep);
                        }}
                        disabled={yukleniyor || islemde !== null}
                      >
                        {t('satinAlmaPazarArastirma.anaYoneticiyeGonder')}
                      </button>
                    )}
                    {menuVarMi ? (
                      <>
                        <button
                          type="button"
                          className="dugme kucuk ikincil pazar-menu-dugme"
                          aria-haspopup="menu"
                          aria-expanded={menuAcik}
                          aria-label={t('satinAlmaPazarArastirma.digerIslemler')}
                          onClick={() => setAcikMenuId(menuAcik ? null : talep.id)}
                          disabled={yukleniyor || islemde !== null}
                        >
                          …
                        </button>
                        {menuAcik && (
                          <div className="pazar-menu" role="menu" aria-label={t('satinAlmaPazarArastirma.digerIslemler')}>
                            {baslatMenuGoster && (
                              <button
                                type="button"
                                role="menuitem"
                                className="pazar-menu-oge"
                                onClick={() => {
                                  setAcikMenuId(null);
                                  baslatPazarArastirmasi(talep);
                                }}
                                disabled={yukleniyor || islemde !== null}
                              >
                                {t('satinAlmaPazarArastirma.anaTedarikciSec')}
                              </button>
                            )}
                            {teklifMenuGoster && (
                              <button
                                type="button"
                                role="menuitem"
                                className="pazar-menu-oge"
                                onClick={() => {
                                  setAcikMenuId(null);
                                  void kaydetTeklif(talep);
                                }}
                                disabled={yukleniyor || islemde !== null}
                              >
                                {t('satinAlmaPazarArastirma.teklifKaydet')}
                              </button>
                            )}
                            {formMenuGoster && (
                              <button
                                type="button"
                                role="menuitem"
                                className="pazar-menu-oge"
                                onClick={() => {
                                  setAcikMenuId(null);
                                  setHata(null);
                                  setFormGonderimTalep(talep);
                                }}
                                disabled={yukleniyor || islemde !== null}
                              >
                                {t('satinAlmaPazarArastirma.anaFormIslemleri')}
                              </button>
                            )}
                            {yoneticiMenuGoster && (
                              <button
                                type="button"
                                role="menuitem"
                                className="pazar-menu-oge"
                                onClick={() => {
                                  setAcikMenuId(null);
                                  setHata(null);
                                  setYoneticiGonderimTalebi(talep);
                                }}
                                disabled={yukleniyor || islemde !== null}
                              >
                                {t('satinAlmaPazarArastirma.anaYoneticiyeGonder')}
                              </button>
                            )}
                            {amirMenuGoster && (
                              <button
                                type="button"
                                role="menuitem"
                                className="pazar-menu-oge"
                                onClick={() => {
                                  setAcikMenuId(null);
                                  onayIste(talep, true);
                                }}
                                disabled={yukleniyor || islemde !== null}
                              >
                                {t('satinAlmaPazarArastirma.amirOnay')}
                              </button>
                            )}
                            {pdfMenuGoster && (
                              <button
                                type="button"
                                role="menuitem"
                                className="pazar-menu-oge"
                                onClick={() => {
                                  setAcikMenuId(null);
                                  void indirPdf(talep);
                                }}
                                disabled={yukleniyor || islemde !== null || pdfIndiriliyor}
                              >
                                {t('satinAlmaPazarArastarma.pdfIndir')}
                              </button>
                            )}
                            {fkfSofMenuGoster && (
                              <button
                                type="button"
                                role="menuitem"
                                className="pazar-menu-oge"
                                onClick={() => {
                                  setAcikMenuId(null);
                                  void fkfSofIndirIslem(talep);
                                }}
                                disabled={yukleniyor || islemde !== null}
                              >
                                {t('satinAlmaPazarArastirma.fkfSofIndir')}
                              </button>
                            )}
                            {kuyrugaGitMenuGoster && (
                              <button
                                type="button"
                                role="menuitem"
                                className="pazar-menu-oge"
                                onClick={() => {
                                  setAcikMenuId(null);
                                  navigate('/satin-alma/kuyruk');
                                }}
                              >
                                {t('satinAlmaPazarArastirma.kuyrugaGit')}
                              </button>
                            )}
                          </div>
                        )}
                      </>
                    ) : null}
                    {anaTur === null
                      && !eylemGorunur(talep, 'baslat')
                      && (bitenSatir || asama.kod === 'YONETICI_BEKLIYOR' || !eylemGorunur(talep, 'teklif'))
                      && (bitenSatir || !eylemGorunur(talep, 'mailGonder'))
                      && !eylemGorunur(talep, 'form')
                      && !fkfSofMenuGoster
                      && !kuyrugaGitMenuGoster
                      && !eylemGorunur(talep, 'pdf') && (
                        <span className="soluk">—</span>
                      )}
                  </div>
                </td>
              </tr>
              );
            })}
          </tbody>
        </table>
      </div>

      {secimTalepId != null && (
        <TedarikciSecimModal
          acik
          onKapat={() => setSecimTalepId(null)}
          onSecim={onTedarikcilerSecili}
        />
      )}

      {pdfDialog != null && (
        <TedarikciFormuIndirmeModal
          acik
          talepBaslik={pdfDialog.talep.baslik}
          tedarikciler={pdfDialog.tedarikciler}
          seciliId={pdfDialog.seciliId}
          indiriliyor={pdfIndiriliyor}
          onSecim={(id) => setPdfDialog((once) => (once == null ? once : { ...once, seciliId: id }))}
          onKapat={() => setPdfDialog(null)}
          onIndir={() => {
            if (pdfDialog.seciliId != null) {
              void pdfIndir(pdfDialog.talep, pdfDialog.seciliId);
            }
          }}
        />
      )}

      {formGonderimTalep != null && (
        <TedarikciFormGonderimModal
          talep={formGonderimTalep}
          acik
          onKapat={() => setFormGonderimTalep(null)}
          onUploaded={() => { void yukle(); }}
        />
      )}

      {yoneticiGonderimTalebi != null && (
        <div className="silme-dialog-arka" onClick={() => setYoneticiGonderimTalebi(null)}>
          <div className="silme-dialog" onClick={(e) => e.stopPropagation()}>
            <h2>{t('satinAlmaPazarArastirma.yoneticiGonderOnayBaslik')}</h2>
            <div className="uyari uyari-bilgi karar-baglam">
              <strong>{yoneticiGonderimTalebi.baslik}</strong>
              <span>{t('satinAlmaPazarArastirma.yoneticiGonderOnayMetin')}</span>
              <span>{t('satinAlmaPazarArastirma.yoneticiGonderOnayAdim')}</span>
            </div>
            <div className="form-alt" style={{ marginTop: 12 }}>
              <button
                type="button"
                className="dugme ikincil"
                onClick={() => setYoneticiGonderimTalebi(null)}
                disabled={islemde === yoneticiGonderimTalebi.id}
              >
                {t('detay.vazgec')}
              </button>
              <button
                type="button"
                className="dugme"
                onClick={() => void formuOlustur(yoneticiGonderimTalebi)}
                disabled={islemde === yoneticiGonderimTalebi.id}
              >
                {islemde === yoneticiGonderimTalebi.id
                  ? t('satinAlmaPazarArastirma.isleniyor')
                  : t('satinAlmaPazarArastirma.yoneticiGonderOnayDugme')}
              </button>
            </div>
          </div>
        </div>
      )}

      {teklifTalep != null && (
        <div className="silme-dialog-arka" onClick={() => setTeklifTalep(null)}>
          <div className="silme-dialog teklif-dialog" onClick={(e) => e.stopPropagation()}>
            <h2>{t('satinAlmaPazarArastirma.teklifFormu')}</h2>
            <p className="soluk">{teklifTalep.baslik}</p>
            {teklifTedarikcileri.length === 0 ? (
              <p className="soluk">{t('liste.yukleniyor')}</p>
            ) : (
              <div className="tablo-sarmal">
                <table className="kuyruk-tablo karsilastirma-tablo teklif-tablo">
                  <thead>
                    <tr>
                      <th>{t('formOnay.tabloTedarikci')}</th>
                      <th>{t('formOnay.tabloTeklifFiyati')}</th>
                      <th>{t('formOnay.tabloTeslimSuresi')}</th>
                      <th>{t('satinAlmaPazarArastirma.not')}</th>
                      <th>{t('formOnay.tabloFormDurumu')}</th>
                      <th>{t('satinAlmaPazarArastirma.tabloIslem')}</th>
                    </tr>
                  </thead>
                  <tbody>
                    {teklifTedarikcileri.map((secim) => {
                      const form = teklifFormlari[secim.id] ?? BOS_TEKLIF;
                      const enUygun = teklifDusukFiyat != null && secim.teklifFiyati === teklifDusukFiyat;
                      return (
                        <tr key={secim.id}>
                          <td data-etiket={t('formOnay.tabloTedarikci')}>
                            <strong>{secim.ad}</strong>
                            <span className="soluk yazisma-eposta">
                              {secim.ePosta ?? t('formGonderim.ePostaYok')}
                            </span>
                          </td>
                          <td data-etiket={t('formOnay.tabloTeklifFiyati')}>
                            <input
                              type="number"
                              min="0"
                              step="0.01"
                              className="teklif-girdi"
                              value={form.fiyat}
                              onChange={(e) => teklifAlaniGuncelle(secim.id, 'fiyat', e.target.value)}
                              placeholder={t('satinAlmaPazarArastirma.fiyatPlaceholder')}
                              aria-label={`${secim.ad} ${t('satinAlmaPazarArastirma.fiyat')}`}
                            />
                          </td>
                          <td data-etiket={t('formOnay.tabloTeslimSuresi')}>
                            <input
                              className="teklif-girdi"
                              value={form.teslimSuresi}
                              onChange={(e) => teklifAlaniGuncelle(secim.id, 'teslimSuresi', e.target.value)}
                              placeholder={t('satinAlmaPazarArastirma.teslimSuresiPlaceholder')}
                              aria-label={`${secim.ad} ${t('satinAlmaPazarArastirma.teslimSuresi')}`}
                            />
                          </td>
                          <td data-etiket={t('satinAlmaPazarArastirma.not')}>
                            <input
                              className="teklif-girdi"
                              value={form.not}
                              onChange={(e) => teklifAlaniGuncelle(secim.id, 'not', e.target.value)}
                              placeholder={t('satinAlmaPazarArastirma.notPlaceholder')}
                              aria-label={`${secim.ad} ${t('satinAlmaPazarArastirma.not')}`}
                            />
                          </td>
                          <td data-etiket={t('formOnay.tabloFormDurumu')}>
                            {enUygun ? (
                              <span className="en-uygun-rozet">{t('formOnay.enUygunFiyat')}</span>
                            ) : secim.teklifFiyati == null ? (
                              <span className="soluk teklif-bekleniyor">{t('formOnay.teklifBekleniyor')}</span>
                            ) : (
                              <span className="soluk">{t('satinAlmaFormuDurumu.TEKLIF_ALINDI')}</span>
                            )}
                          </td>
                          <td data-etiket={t('satinAlmaPazarArastirma.tabloIslem')}>
                            <button
                              type="button"
                              className="dugme kucuk"
                              onClick={() => teklifKaydetIslem(secim.id)}
                              disabled={teklifKaydedilen !== null}
                            >
                              {teklifKaydedilen === secim.id
                                ? t('satinAlmaPazarArastirma.isleniyor')
                                : t('satinAlmaPazarArastirma.kaydet')}
                            </button>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            )}
            <div className="form-alt" style={{ marginTop: 12 }}>
              <button
                type="button"
                className="dugme ikincil"
                onClick={() => setTeklifTalep(null)}
                disabled={teklifKaydedilen !== null}
              >
                {t('detay.vazgec')}
              </button>
            </div>
          </div>
        </div>
      )}

      {onayDialog != null && (
        <div className="silme-dialog-arka" onClick={() => setOnayDialog(null)}>
          <div className="silme-dialog" onClick={(e) => e.stopPropagation()}>
            <h2>
              {onayDialog.onay
                ? t('satinAlmaPazarArastirma.onayOnay')
                : t('satinAlmaPazarArastirma.onayRed')}
            </h2>
            <div className="uyari uyari-bilgi karar-baglam">
              <strong>{t('satinAlmaPazarArastirma.kararBaglam')}</strong>
              <span>{onayDialog.talep.baslik}</span>
              <span>
                {t('satinAlmaPazarArastirma.tabloTutar')}: {tutarBicimle(hesaplananTutar(onayDialog.talep, tedarikciEnDusukFiyatlari[onayDialog.talep.id]), dil) ?? t('genel.bosDeger')}
                {onayDialog.talep.miktar != null && (
                  <>{' • '}{t('satinAlmaPazarArastirma.adetKisa', { miktar: onayDialog.talep.miktar })}</>
                )}
              </span>
              <span>
                {t('satinAlmaPazarArastirma.tabloTedarikciler')}: {
                  onayYazismalar.length > 0
                    ? onayYazismalar.map((y) => y.tedarikciAdi).join(', ')
                    : (tedarikciAdlari[onayDialog.talep.id] ?? t('genel.bosDeger'))
                }
              </span>
              {onayYazismalar.some((y) => y.formlar.length > 0) && (
                <span>
                  {t('satinAlmaPazarArastirma.gelenFormlar')}: {
                    onayYazismalar
                      .flatMap((y) => (y.formlar[0] ? [`${y.tedarikciAdi}: ${y.formlar[0].dosyaAdi ?? t('formGonderim.dosya')}`] : []))
                      .join(' • ') || t('formOnay.formYok')
                  }
                </span>
              )}
            </div>
            {!onayDialog.onay && (
              <div className="form">
                <div className="alan">
                  <span>{t('detay.redGerekcesiEtiket')}</span>
                  <textarea
                    value={onayGerekce}
                    onChange={(e) => setOnayGerekce(e.target.value)}
                    placeholder={t('detay.redGerekcesiPlaceholder')}
                  />
                </div>
              </div>
            )}
            <div className="form-alt" style={{ marginTop: 12 }}>
              <button
                type="button"
                className="dugme ikincil"
                onClick={() => setOnayDialog(null)}
                disabled={islemde === onayDialog.talep.id}
              >
                {t('detay.vazgec')}
              </button>
              <button
                type="button"
                className={`dugme ${onayDialog.onay ? '' : 'tehlike'}`}
                onClick={amirOnayIslem}
                disabled={islemde === onayDialog.talep.id}
              >
                {islemde === onayDialog.talep.id ? t('satinAlmaPazarArastirma.isleniyor') : onayDialog.onay ? t('detay.onayla') : t('detay.reddet')}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
