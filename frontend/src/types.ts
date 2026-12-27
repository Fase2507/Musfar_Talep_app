export type Rol = 'CALISAN' | 'BIRIM_AMIRI' | 'SATIN_ALMA' | 'ADMIN';

export interface Kullanici {
  id: number;
  adSoyad: string;
  email: string;
  rol: Rol;
  rolEtiketi: string;
  birim: string;
}

export interface Talep {
  id: number;
  baslik: string;
  aciklama: string;
  kategori: string;
  kategoriEtiketi: string;
  durum: string;
  durumEtiketi: string;
  talepEdenId: number;
  talepEdenAd: string;
  birim: string;
  tutarTahmini: number | null;
  fotoUrl: string | null;
  fotoAdi: string | null;
  createdAt: string;
  updatedAt: string;
  kararVerenId: number | null;
  kararVerenAd: string | null;
  kararTarihi: string | null;
  kararNotu: string | null;
  redGerekcesi: string | null;
  satinAlindiMi: boolean;
  teslimEdildiMi: boolean;
  satinAlmaTarihi: string | null;
  teslimTarihi: string | null;
  satinAlanId: number | null;
  satinAlanAd: string | null;
  teslimEdenId: number | null;
  teslimEdenAd: string | null;
  onay2Id: number | null;
  onay2Tarihi: string | null;
  onay2Ad: string | null;
  onay2Notu: string | null;
  sira: number | null;
  miktar?: number;
  aciliyet?: string;
  mukerrerTalep?: boolean;
  satinAlmaFormuDurumu?: string | null;
  tedarikciListesi?: string | null;
  teklifFiyati?: number | null;
  teklifTeslimSuresi?: string | null;
  teklifNotu?: string | null;
  amirOnayTarihi?: string | null;
  amirOnayNotu?: string | null;
  bekleyenFormSayisi?: number | null;
  etkinAmirFormDurumu?: string | null;
  etkinAmirOnayTarihi?: string | null;
  etkinAmirOnayNotu?: string | null;
  etkinAmirOnayVerenAd?: string | null;
}

export interface SatinAlmaOzet {
  toplamTutar: number | null;
  bekleyenTutar: number | null;
  satinAlinanTutar: number | null;
  teslimEdilenTutar: number | null;
  bekleyenSayisi: number;
  satinAlinanSayisi: number;
  teslimEdilenSayisi: number;
  filtreliTutar: number;
  filtreliAdet: number;
}

export type DashboardDonem = '30g' | '90g' | 'tumu';

export interface BirimMaliyetSatiri {
  birim: string;
  toplamTutar: number;
  talepAdedi: number;
  yuzdePayi: number;
}

export interface KategoriDagilimSatiri {
  kategori: string;
  toplamTutar: number;
  talepAdedi: number;
}

export interface AylikTrendSatiri {
  ay: string;
  toplamTutar: number;
  talepAdedi: number;
}

export interface SatinAlmaDashboard {
  donem: DashboardDonem;
  toplamHarcama: number;
  bekleyenTutar: number;
  tamamlananAdet: number;
  bekleyenAdet: number;
  reddedilenAdet: number;
  ortalamaTalepTutari: number;
  birimMaliyetleri: BirimMaliyetSatiri[];
  kategoriDagilimi: KategoriDagilimSatiri[];
  aylikTrend: AylikTrendSatiri[];
}

export interface SatinAlmaKuyruguFiltresi {
  durum?: string;
  birim?: string;
  arama?: string;
}

export interface CopKutusuTalebi {
  id: number;
  baslik: string;
  aciklama: string;
  kategori: string;
  durum: string;
  aciliyet?: string;
  talepEdenId: number;
  talepEdenAd: string;
  birim: string;
  tutarTahmini: number | null;
  fotoUrl: string | null;
  createdAt: string;
  silinmeTarihi: string;
  silenId: number | null;
  silenAd: string | null;
}

export interface TopluCopeTasimaAtlanan {
  id: number;
  baslik: string | null;
  neden: string;
}

export interface TopluCopeTasimaSonucu {
  tasinan: number;
  atlananlar: TopluCopeTasimaAtlanan[];
}

export interface TopluGeriYuklemeAtlanan {
  id: number;
  baslik: string | null;
  neden: string;
}

export interface TopluGeriYuklemeSonucu {
  geriYuklenen: number;
  atlananlar: TopluGeriYuklemeAtlanan[];
}

export interface TalepFiltresi {
  durum?: string;
  kategori?: string;
  arama?: string;
  birim?: string;
  talepEdenId?: number;
}

export interface TalepGuncellemeIstegi {
  baslik: string;
  aciklama: string;
  kategori: string;
  miktar: number;
  tutarTahmini: number | null;
  aciliyet: string;
}

export const ACILIYET_KODLARI = ['DUSUK', 'ORTA', 'YUKSEK'] as const;

export function aciliyetSinifi(aciliyet: string | null | undefined): string {
  return aciliyet ? `oncelik-${aciliyet.toLowerCase()}` : '';
}

export const DURUM_KODLARI = [
  'YENI',
  'ONAY_BEKLIYOR',
  'ONAYLANDI',
  'REDDEDILDI',
  'SATIN_ALINDI',
  'TESLIM_EDILDI',
] as const;

export interface Tedarikci {
  id: number;
  ad: string;
  sektor: string;
  yetkiliKisi: string | null;
  iletisimBilgisi: string;
  ePosta: string | null;
  aktif: boolean;
  olusturulmaTarihi: string | null;
}

export interface TedarikciIstek {
  ad: string;
  sektor: string;
  yetkiliKisi: string | null;
  iletisimBilgisi: string;
  ePosta: string | null;
  aktif?: boolean;
}

export interface TedarikciSecim {
  id: number;
  ad: string;
  sektor: string;
  iletisimBilgisi: string;
  ePosta: string | null;
  teklifIstemeTarihi: string | null;
  teklifFiyati: number | null;
  teslimSuresi: string | null;
  teklifNotu: string | null;
  teklifKayitTarihi: string | null;
}

export interface PazarArastirmaIstegi {
  tedarikciIdList: number[];
}

export interface TeklifIstegi {
  tedarikciId: number;
  fiyat: number;
  teslimSuresi: string;
  not: string;
}

export interface TedarikciFiltresi {
  sektor?: string;
  arama?: string;
  aktif?: boolean;
}

export interface AmirFormKararIstegi {
  onay: boolean;
  not: string;
}

export interface TedarikciFormGonderimSonucu {
  tedarikciId: number;
  tedarikciAdi: string;
  ePosta: string | null;
  gonderildiMi: boolean;
  gonderimTarihi: string | null;
  hataMesaji: string | null;
}

export interface TalepTedarikciFormu {
  id: number;
  tedarikciId: number | null;
  tedarikciAdi: string;
  yukleyenAd: string | null;
  yuklenmeTarihi: string;
  dosyaAdi: string | null;
  dosyaUrl: string | null;
  satinAlmaNotu: string | null;
  amirDurumu: 'BEKLIYOR' | 'ONAYLANDI' | 'REDDEDILDI';
  amirNotu: string | null;
  amirKararTarihi: string | null;
  amirKararVerenAd: string | null;
}

export interface TedarikciFormYazisma {
  tedarikciId: number;
  tedarikciAdi: string;
  ePosta: string | null;
  formGonderildiMi: boolean;
  formGonderimTarihi: string | null;
  formHataMesaji: string | null;
  simulasyon: boolean;
  teklifIstemeTarihi: string | null;
  teklifFiyati: number | null;
  teslimSuresi: string | null;
  teklifNotu: string | null;
  teklifKayitTarihi: string | null;
  formlar: TalepTedarikciFormu[];
}

export interface FkfSofBelgeDurumu {
  durum: 'YOK' | 'YONETICIDE' | 'ONAYLANDI';
  gonderilenDosyaAdi: string | null;
  gonderenAd: string | null;
  gonderimTarihi: string | null;
  onayliDosyaAdi: string | null;
  onaylayanAd: string | null;
  onayTarihi: string | null;
}

export const SATIN_ALMA_FORMU_DURUM_KODLARI = [
  'BEKLIYOR',
  'TEKLIF_GONDERILDI',
  'TEKLIF_ALINDI',
  'AMIR_ONAYI_BEKLIYOR',
  'ONAYLANDI',
  'REDDEDILDI',
  'TESLIM_EDILDI',
] as const;

export const KATEGORI_KODLARI = [
  'SARF_MALZEME',
  'KIRTASIYE',
  'IT_EKIPMAN',
  'ATOLYE_IG',
  'TEMIZLIK',
  'DIGER',
] as const;

export function dilKodu(dil: string | undefined): string {
  return dil?.toLowerCase().startsWith('en') ? 'en-US' : 'tr-TR';
}

export function tarihBicimle(iso: string | null | undefined, dil: string | undefined): string | null {
  if (!iso) {
    return null;
  }
  const tarih = new Date(iso);
  if (Number.isNaN(tarih.getTime())) {
    return null;
  }
  return new Intl.DateTimeFormat(dilKodu(dil), {
    dateStyle: 'medium',
    timeStyle: 'short',
    timeZone: 'Europe/Istanbul',
  }).format(tarih);
}

export function tutarBicimle(
  tutar: number | null | undefined,
  dil: string | undefined,
): string | null {
  if (tutar === null || tutar === undefined) {
    return null;
  }
  return new Intl.NumberFormat(dilKodu(dil), {
    style: 'currency',
    currency: 'TRY',
    currencyDisplay: 'narrowSymbol',
    maximumFractionDigits: 2,
  }).format(tutar);
}
