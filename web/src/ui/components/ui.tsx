import { Heart, Loader2, X } from 'lucide-react';
import { useEffect, useState, type ButtonHTMLAttributes, type InputHTMLAttributes, type ReactNode } from 'react';
import { initialsOf } from '../../util/format';

type Variant = 'primary' | 'secondary' | 'ghost' | 'danger' | 'dark';

export function Button({
  variant = 'primary',
  loading,
  icon,
  children,
  className = '',
  ...rest
}: ButtonHTMLAttributes<HTMLButtonElement> & { variant?: Variant; loading?: boolean; icon?: ReactNode }) {
  return (
    <button className={`btn btn-${variant} ${className}`} disabled={loading || rest.disabled} {...rest}>
      {loading ? <Loader2 className="spin" size={18} /> : icon}
      {children && <span>{children}</span>}
    </button>
  );
}

export function TextField({
  label,
  error,
  supporting,
  icon,
  multiline,
  counter,
  ...rest
}: InputHTMLAttributes<HTMLInputElement & HTMLTextAreaElement> & {
  label: string;
  error?: string | null;
  supporting?: string;
  icon?: ReactNode;
  multiline?: boolean;
  counter?: string;
}) {
  return (
    <label className={`field ${error ? 'field-error' : ''}`}>
      <span className="field-label">{label}</span>
      <span className="field-box">
        {icon && <span className="field-icon">{icon}</span>}
        {multiline ? <textarea rows={5} {...rest} /> : <input {...rest} />}
      </span>
      {(error || supporting || counter) && (
        <span className="field-help">
          <span>{error ?? supporting}</span>
          {counter && <span>{counter}</span>}
        </span>
      )}
    </label>
  );
}

const AVATAR_GRADIENTS = [
  ['#059669', '#14b8a6'],
  ['#14b8a6', '#0ea5e9'],
  ['#8b5cf6', '#6366f1'],
  ['#f59e0b', '#ef4444'],
  ['#ec4899', '#8b5cf6'],
  ['#0ea5e9', '#6366f1'],
];

/** İsme göre sabit renkli, baş harfli avatar. */
export function Avatar({ name, size = 40 }: { name: string; size?: number }) {
  let h = 0;
  for (const ch of name) h = (h * 31 + ch.charCodeAt(0)) | 0;
  const [a, b] = AVATAR_GRADIENTS[Math.abs(h) % AVATAR_GRADIENTS.length];
  return (
    <span
      className="avatar"
      style={{ width: size, height: size, fontSize: size * 0.38, background: `linear-gradient(135deg, ${a}, ${b})` }}
      aria-hidden
    >
      {initialsOf(name)}
    </span>
  );
}

export function FavoriteButton({
  active,
  onClick,
  size = 36,
}: {
  active: boolean;
  onClick: () => void;
  size?: number;
}) {
  const [pop, setPop] = useState(false);
  useEffect(() => {
    if (!pop) return;
    const t = setTimeout(() => setPop(false), 300);
    return () => clearTimeout(t);
  }, [pop]);
  return (
    <button
      type="button"
      className={`fav-btn ${active ? 'on' : ''} ${pop ? 'pop' : ''}`}
      style={{ width: size, height: size }}
      aria-label={active ? 'Favorilerden çıkar' : 'Favorilere ekle'}
      aria-pressed={active}
      onClick={(e) => {
        e.preventDefault();
        e.stopPropagation();
        setPop(true);
        onClick();
      }}
    >
      <Heart size={size * 0.5} fill={active ? 'currentColor' : 'none'} />
    </button>
  );
}

export function EmptyState({
  icon,
  title,
  text,
  children,
}: {
  icon: ReactNode;
  title: string;
  text?: string;
  children?: ReactNode;
}) {
  return (
    <div className="empty">
      <div className="empty-icon">{icon}</div>
      <h3>{title}</h3>
      {text && <p>{text}</p>}
      {children}
    </div>
  );
}

export function Modal({
  title,
  onClose,
  children,
  footer,
  wide,
}: {
  title: string;
  onClose: () => void;
  children: ReactNode;
  footer?: ReactNode;
  wide?: boolean;
}) {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => e.key === 'Escape' && onClose();
    window.addEventListener('keydown', onKey);
    document.body.classList.add('no-scroll');
    return () => {
      window.removeEventListener('keydown', onKey);
      document.body.classList.remove('no-scroll');
    };
  }, [onClose]);
  return (
    <div className="modal-backdrop" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div className={`modal ${wide ? 'modal-wide' : ''}`} role="dialog" aria-modal aria-label={title}>
        <div className="modal-head">
          <h2>{title}</h2>
          <button className="icon-btn" onClick={onClose} aria-label="Kapat">
            <X size={20} />
          </button>
        </div>
        <div className="modal-body">{children}</div>
        {footer && <div className="modal-foot">{footer}</div>}
      </div>
    </div>
  );
}

export const Spinner = () => (
  <div className="center-fill">
    <Loader2 className="spin" size={32} color="var(--emerald)" />
  </div>
);

export function Pill({ children, tone = 'neutral' }: { children: ReactNode; tone?: 'neutral' | 'mint' | 'amber' | 'heart' }) {
  return <span className={`pill pill-${tone}`}>{children}</span>;
}
