import { useEffect, useState } from 'react';

interface Ozellikler {
  url: string;
  alt: string;
  className?: string;
}

export function TokyleGorsel({ url, alt, className }: Ozellikler) {
  const [kaynak, setKaynak] = useState<string | null>(null);

  useEffect(() => {
    const token = localStorage.getItem('musfar.token');
    let iptal = false;
    setKaynak(null);
    fetch(url, { headers: token ? { Authorization: `Bearer ${token}` } : {} })
      .then(async (yanit) => {
        if (!yanit.ok) {
          throw new Error(`gorsel-${yanit.status}`);
        }
        const blob = await yanit.blob();
        if (!iptal) {
          setKaynak(URL.createObjectURL(blob));
        }
      })
      .catch(() => {
        if (!iptal) {
          setKaynak(null);
        }
      });
    return () => {
      iptal = true;
    };
  }, [url]);

  if (!kaynak) {
    return null;
  }
  return <img src={kaynak} alt={alt} className={className} />;
}
