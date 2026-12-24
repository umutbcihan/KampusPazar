import { BadgeCheck, GraduationCap, Lock, Mail, MailCheck, ShieldCheck, User } from 'lucide-react';
import { useEffect, useState, type FormEvent, type ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { AppConfig } from '../../config';
import { login, logout, register, reloadAndCheckVerified, resendVerification, sendPasswordReset } from '../../data/auth';
import { USE_EMULATOR } from '../../firebase';
import { useSession } from '../../session/Session';
import { isStudentEmail } from '../../util/campusEmail';
import { toUserMessage } from '../../util/errors';
import { Button, TextField } from '../components/ui';

const EMAIL_HINT = `Yalnızca ${AppConfig.ALLOWED_EMAIL_SUFFIX} uzantılı öğrenci e-postaları kabul edilir.`;
const EMAIL_PLACEHOLDER = `ad.soyad@ogr.universite${AppConfig.ALLOWED_EMAIL_SUFFIX}`;

function AuthLayout({ title, subtitle, children }: { title: string; subtitle: string; children: ReactNode }) {
  return (
    <div className="auth">
      <section className="auth-hero">
        <div className="auth-hero-inner">
          <div className="auth-logo">kampüs<span>pazar</span></div>
          <h1>{title}</h1>
          <p>{subtitle}</p>
          <ul className="auth-points">
            <li><ShieldCheck size={20} /> Sadece doğrulanmış öğrenciler</li>
            <li><GraduationCap size={20} /> Yalnızca kendi kampüsünün ilanları</li>
            <li><BadgeCheck size={20} /> Telefon numarası paylaşmadan mesajlaş</li>
          </ul>
          <div className="auth-collage" aria-hidden>
            {['books', 'electronics', 'clothing', 'hobby'].map((c) => (
              <img key={c} src={`/img/cat_${c}.jpg`} alt="" />
            ))}
          </div>
        </div>
      </section>
      <section className="auth-panel">
        <div className="auth-card">{children}</div>
      </section>
    </div>
  );
}

export function LoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [info, setInfo] = useState<string | null>(null);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setInfo(null);
    if (!isStudentEmail(email)) return setError(EMAIL_HINT);
    if (!password) return setError('Şifrenizi girin.');
    setLoading(true);
    setError(null);
    try {
      await login(email, password);
    } catch (err) {
      setError(toUserMessage(err));
      setLoading(false);
    }
  };

  const forgot = async () => {
    setError(null);
    setInfo(null);
    try {
      await sendPasswordReset(email);
      setInfo(`Şifre sıfırlama bağlantısı ${email.trim()} adresine gönderildi.`);
    } catch (err) {
      setError(toUserMessage(err));
    }
  };

  return (
    <AuthLayout title="KampüsPazar" subtitle="Kampüsündeki öğrencilerle güvenle al, sat, takas et.">
      <form onSubmit={submit} className="stack">
        <h2>Tekrar hoş geldin 👋</h2>
        <TextField
          label="Öğrenci e-postası"
          type="email"
          autoComplete="email"
          icon={<Mail size={18} />}
          placeholder={EMAIL_PLACEHOLDER}
          value={email}
          onChange={(e) => { setEmail(e.target.value); setError(null); }}
        />
        <TextField
          label="Şifre"
          type="password"
          autoComplete="current-password"
          icon={<Lock size={18} />}
          value={password}
          onChange={(e) => { setPassword(e.target.value); setError(null); }}
        />
        <div className="row-end">
          <button type="button" className="link-btn" onClick={forgot} disabled={loading}>
            Şifremi unuttum
          </button>
        </div>
        {error && <div className="alert alert-error">{error}</div>}
        {info && <div className="alert alert-info">{info}</div>}
        <Button type="submit" loading={loading} className="btn-block">Giriş yap</Button>
        <p className="muted center">
          Hesabın yok mu? <Link to="/kayit" className="link">Kayıt ol</Link>
        </p>
        <p className="hint-chip"><GraduationCap size={16} /> Sadece {AppConfig.ALLOWED_EMAIL_SUFFIX} öğrenci hesapları</p>
        {USE_EMULATOR && (
          <p className="demo-note">
            Demo hesabı: <b>demo@ogr.ktu.edu.tr</b> / <b>demo1234</b>
          </p>
        )}
      </form>
    </AuthLayout>
  );
}

export function RegisterPage() {
  const [f, setF] = useState({ name: '', department: '', email: '', password: '', confirm: '' });
  const [errors, setErrors] = useState<Record<string, string | null>>({});
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const set = (k: keyof typeof f) => (e: { target: { value: string } }) => {
    setF({ ...f, [k]: e.target.value });
    setErrors({ ...errors, [k]: null });
    setError(null);
  };

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    const checked = {
      name: f.name.trim().length < 3 ? 'Ad soyad en az 3 karakter olmalı.' : null,
      email: !isStudentEmail(f.email) ? EMAIL_HINT : null,
      password: f.password.length < AppConfig.MIN_PASSWORD_LENGTH ? `Şifre en az ${AppConfig.MIN_PASSWORD_LENGTH} karakter olmalı.` : null,
      confirm: f.confirm !== f.password ? 'Şifreler eşleşmiyor.' : null,
    };
    setErrors(checked);
    if (Object.values(checked).some(Boolean)) return;
    setLoading(true);
    try {
      await register(f.name, f.department, f.email, f.password);
    } catch (err) {
      setError(toUserMessage(err));
      setLoading(false);
    }
  };

  return (
    <AuthLayout title="Hesap oluştur" subtitle="Üniversite e-postanla kaydol, kampüsündeki pazara katıl.">
      <form onSubmit={submit} className="stack">
        <h2>Hesap oluştur</h2>
        <TextField label="Ad soyad" icon={<User size={18} />} placeholder="Ayşe Yılmaz" value={f.name} onChange={set('name')} error={errors.name} maxLength={60} />
        <TextField label="Bölüm (isteğe bağlı)" icon={<GraduationCap size={18} />} placeholder="Bilgisayar Mühendisliği" value={f.department} onChange={set('department')} maxLength={80} />
        <TextField label="Öğrenci e-postası" type="email" autoComplete="email" icon={<Mail size={18} />} placeholder={EMAIL_PLACEHOLDER} value={f.email} onChange={set('email')} error={errors.email} />
        <TextField label="Şifre" type="password" autoComplete="new-password" icon={<Lock size={18} />} value={f.password} onChange={set('password')} error={errors.password} supporting={`En az ${AppConfig.MIN_PASSWORD_LENGTH} karakter`} />
        <TextField label="Şifre (tekrar)" type="password" autoComplete="new-password" icon={<Lock size={18} />} value={f.confirm} onChange={set('confirm')} error={errors.confirm} />
        {error && <div className="alert alert-error">{error}</div>}
        <Button type="submit" loading={loading} className="btn-block">Kayıt ol</Button>
        <p className="muted center">
          Zaten hesabın var mı? <Link to="/giris" className="link">Giriş yap</Link>
        </p>
      </form>
    </AuthLayout>
  );
}

export function VerifyPage({ email }: { email: string }) {
  const { refresh } = useSession();
  const [checking, setChecking] = useState(false);
  const [cooldown, setCooldown] = useState(0);
  const [message, setMessage] = useState<string | null>(null);

  useEffect(() => {
    if (cooldown <= 0) return;
    const t = setTimeout(() => setCooldown((c) => c - 1), 1000);
    return () => clearTimeout(t);
  }, [cooldown]);

  const check = async () => {
    setChecking(true);
    setMessage(null);
    try {
      if (await reloadAndCheckVerified()) await refresh();
      else setMessage('E-postanız henüz doğrulanmamış. Gelen kutunuzu (ve gereksiz klasörünü) kontrol edin.');
    } catch (err) {
      setMessage(toUserMessage(err));
    }
    setChecking(false);
  };

  const resend = async () => {
    try {
      await resendVerification();
      setMessage('Doğrulama e-postası tekrar gönderildi.');
      setCooldown(60);
    } catch (err) {
      setMessage(toUserMessage(err));
    }
  };

  return (
    <div className="verify">
      <div className="verify-card">
        <div className="verify-icon"><MailCheck size={40} /></div>
        <h1>E-postanı doğrula</h1>
        <p>
          Doğrulama bağlantısını <b>{email}</b> adresine gönderdik. Bağlantıya tıkladıktan sonra aşağıdaki butona bas.
        </p>
        {USE_EMULATOR && (
          <p className="demo-note">
            Emülatör modunda e-posta gönderilmez: bağlantı{' '}
            <a href="http://127.0.0.1:4000/auth" target="_blank" rel="noreferrer">Emulator UI</a> ve emülatör
            terminalinde görünür.
          </p>
        )}
        {message && <div className="alert alert-info">{message}</div>}
        <Button onClick={check} loading={checking} className="btn-block">Doğruladım, devam et</Button>
        <Button variant="secondary" onClick={resend} disabled={cooldown > 0} className="btn-block">
          {cooldown > 0 ? `Tekrar gönder (${cooldown} sn)` : 'E-postayı tekrar gönder'}
        </Button>
        <button className="link-btn" onClick={() => void logout()}>Farklı hesapla giriş yap</button>
      </div>
    </div>
  );
}
