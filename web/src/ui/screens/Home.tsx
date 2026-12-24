import { AlertCircle, ArrowUpDown, LayoutGrid, PackageOpen, SearchX } from 'lucide-react';
import { useMemo } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import type { CategoryKey, Listing } from '../../data/models';
import { CATEGORIES, categoryOf } from '../../data/models';
import { useFeed } from '../../session/AppData';
import { searchKey } from '../../util/format';
import { ListingGrid } from '../components/ListingCard';
import { Button, EmptyState, Spinner } from '../components/ui';

export type SortOption = 'NEWEST' | 'POPULAR' | 'PRICE_ASC' | 'PRICE_DESC';
const SORTS: { key: SortOption; label: string }[] = [
  { key: 'NEWEST', label: 'En yeni' },
  { key: 'POPULAR', label: 'En çok beğenilen' },
  { key: 'PRICE_ASC', label: 'En düşük fiyat' },
  { key: 'PRICE_DESC', label: 'En yüksek fiyat' },
];

interface Filters {
  query: string;
  category: CategoryKey | null;
  sort: SortOption;
  freeOnly: boolean;
}

/** Akıştaki ilanlar arama, kategori, ücretsiz ve sıralamaya göre süzülür (Android'deki HomeViewModel). */
function applyFilters(list: Listing[], f: Filters): Listing[] {
  const key = searchKey(f.query);
  const filtered = list.filter(
    (l) =>
      l.status === 'active' &&
      (!f.category || l.category === f.category) &&
      (!f.freeOnly || l.price === 0) &&
      (!key || searchKey(`${l.title} ${l.brand} ${l.description}`).includes(key)),
  );
  switch (f.sort) {
    case 'POPULAR':
      return [...filtered].sort((a, b) => b.likeCount - a.likeCount);
    case 'PRICE_ASC':
      return [...filtered].sort((a, b) => a.price - b.price);
    case 'PRICE_DESC':
      return [...filtered].sort((a, b) => b.price - a.price);
    default:
      return filtered;
  }
}

export function HomePage() {
  const feed = useFeed();
  const navigate = useNavigate();
  const [params, setParams] = useSearchParams();
  const filters: Filters = {
    query: params.get('q') ?? '',
    category: (CATEGORIES.find((c) => c.key === params.get('kategori'))?.key ?? null) as CategoryKey | null,
    sort: (SORTS.find((s) => s.key === params.get('sirala'))?.key ?? 'NEWEST') as SortOption,
    freeOnly: params.get('ucretsiz') === '1',
  };
  const active = !!filters.query || !!filters.category || filters.freeOnly;

  const update = (patch: Record<string, string | null>) => {
    const next = new URLSearchParams(params);
    for (const [k, v] of Object.entries(patch)) v ? next.set(k, v) : next.delete(k);
    setParams(next, { replace: true });
  };

  const listings = useMemo(
    () => applyFilters(feed.listings, filters),
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [feed.listings, filters.query, filters.category, filters.sort, filters.freeOnly],
  );

  const title = filters.query
    ? 'Arama sonuçları'
    : filters.category
      ? categoryOf(filters.category).label
      : filters.freeOnly
        ? 'Ücretsiz ürünler'
        : 'Kampüsünde yeni';

  return (
    <div className="container">
      {!filters.query && (
        <div className="banners">
          <Banner
            title={'Dolabındakileri\nnakde çevir'}
            subtitle="Fotoğrafını çek, hemen sat."
            action="İlan ver"
            colors={['#047857', '#14B8A6']}
            photo="/img/cat_clothing.jpg"
            onClick={() => navigate('/sat')}
          />
          <Banner
            title="Ücretsiz köşe"
            subtitle="Mezunlardan bedava eşyalar."
            action="Göz at"
            colors={['#EA580C', '#F59E0B']}
            photo="/img/cat_dorm.jpg"
            onClick={() => update({ ucretsiz: '1', kategori: null })}
          />
          <Banner
            title="Sınav dönemi"
            subtitle="Ders kitaplarında öğrenci fiyatları."
            action="Kitaplar"
            colors={['#4F46E5', '#8B5CF6']}
            photo="/img/cat_books.jpg"
            onClick={() => update({ kategori: 'BOOKS', ucretsiz: null })}
          />
        </div>
      )}

      <div className="cats" role="tablist" aria-label="Kategoriler">
        <button className={`cat ${!filters.category ? 'on' : ''}`} onClick={() => update({ kategori: null })}>
          <span className="cat-circle cat-all"><LayoutGrid size={26} /></span>
          <span>Tümü</span>
        </button>
        {CATEGORIES.map((c) => (
          <button
            key={c.key}
            className={`cat ${filters.category === c.key ? 'on' : ''}`}
            onClick={() => update({ kategori: filters.category === c.key ? null : c.key })}
          >
            <span className="cat-circle"><img src={c.photo} alt="" /></span>
            <span>{c.short}</span>
          </button>
        ))}
      </div>

      <div className="filterbar">
        <div>
          <h1 className="section-title">{title}</h1>
          <span className="muted">{feed.loading ? 'Yükleniyor…' : `${listings.length} ürün`}</span>
          {active && (
            <button className="link-btn" onClick={() => setParams({}, { replace: true })}>Temizle</button>
          )}
        </div>
        <div className="filterbar-actions">
          <button
            className={`chip ${filters.freeOnly ? 'on' : ''}`}
            aria-pressed={filters.freeOnly}
            onClick={() => update({ ucretsiz: filters.freeOnly ? null : '1' })}
          >
            Ücretsiz
          </button>
          <label className="chip select-chip">
            <ArrowUpDown size={16} />
            <select value={filters.sort} onChange={(e) => update({ sirala: e.target.value === 'NEWEST' ? null : e.target.value })} aria-label="Sırala">
              {SORTS.map((s) => (
                <option key={s.key} value={s.key}>{s.label}</option>
              ))}
            </select>
          </label>
        </div>
      </div>

      {feed.loading && feed.listings.length === 0 ? (
        <Spinner />
      ) : feed.error ? (
        <EmptyState icon={<AlertCircle size={32} />} title="İlanlar yüklenemedi" text={feed.error}>
          <Button onClick={feed.retry}>Tekrar dene</Button>
        </EmptyState>
      ) : listings.length === 0 && active ? (
        <EmptyState icon={<SearchX size={32} />} title="Sonuç bulunamadı" text="Farklı bir kelime dene ya da filtreleri temizle.">
          <Button onClick={() => setParams({}, { replace: true })}>Filtreleri temizle</Button>
        </EmptyState>
      ) : listings.length === 0 ? (
        <EmptyState icon={<PackageOpen size={32} />} title="Henüz ilan yok" text="Kampüsündeki ilk ilanı sen ver!">
          <Button onClick={() => navigate('/sat')}>İlan ver</Button>
        </EmptyState>
      ) : (
        <ListingGrid listings={listings} />
      )}
    </div>
  );
}

function Banner(props: {
  title: string;
  subtitle: string;
  action: string;
  colors: [string, string];
  photo: string;
  onClick: () => void;
}) {
  return (
    <button
      className="banner"
      style={{ background: `linear-gradient(120deg, ${props.colors[0]}, ${props.colors[1]})` }}
      onClick={props.onClick}
    >
      <span className="banner-text">
        <strong>{props.title}</strong>
        <span>{props.subtitle}</span>
        <span className="banner-cta" style={{ color: props.colors[0] }}>{props.action}</span>
      </span>
      <img src={props.photo} alt="" />
    </button>
  );
}
