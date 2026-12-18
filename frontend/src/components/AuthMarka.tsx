import { Link } from 'react-router-dom';

export function AuthMarka() {
  return (
    <div className="auth-marka-satir">
      <Link to="/giris" className="marka buyuk">
        <span className="marka-isaret">M</span>
        <span>Musfar Talep</span>
      </Link>
    </div>
  );
}
