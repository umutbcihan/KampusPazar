const number = new Intl.NumberFormat('tr-TR', { maximumFractionDigits: 0 });
const dayMonth = new Intl.DateTimeFormat('tr-TR', { day: 'numeric', month: 'short' });
const clock = new Intl.DateTimeFormat('tr-TR', { hour: '2-digit', minute: '2-digit' });

export const formatPrice = (price: number) => (price === 0 ? 'Ücretsiz' : `${number.format(price)} ₺`);

export function formatRelative(date: Date | null, now = Date.now()): string {
  if (!date) return 'şimdi';
  const minutes = Math.floor(Math.max(0, now - date.getTime()) / 60000);
  if (minutes < 1) return 'az önce';
  if (minutes < 60) return `${minutes} dk önce`;
  if (minutes < 60 * 24) return `${Math.floor(minutes / 60)} sa önce`;
  if (minutes < 60 * 24 * 7) return `${Math.floor(minutes / (60 * 24))} gün önce`;
  return dayMonth.format(date);
}

/** Bugünün mesajları için "14:05", önceki günler için "4 Ara 14:05". */
export function formatClock(date: Date | null, now = new Date()): string {
  if (!date) return '';
  const sameDay = date.toDateString() === now.toDateString();
  return sameDay ? clock.format(date) : `${dayMonth.format(date)} ${clock.format(date)}`;
}

/** Türkçe büyük/küçük harf duyarsız arama için. */
export const searchKey = (s: string) => s.toLocaleLowerCase('tr-TR').trim();

export const initialsOf = (name: string) =>
  name
    .split(' ')
    .filter((w) => w.trim())
    .slice(0, 2)
    .map((w) => w[0].toLocaleUpperCase('tr-TR'))
    .join('') || '?';

export const firstName = (name: string) => name.split(' ')[0] || name;
