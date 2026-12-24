import { Heart } from 'lucide-react';
import { useMemo } from 'react';
import { useNavigate } from 'react-router-dom';
import type { Listing } from '../../data/models';
import { useFavorites, useFeed } from '../../session/AppData';
import { ListingGrid } from '../components/ListingCard';
import { Button, EmptyState, Spinner } from '../components/ui';

/** Beğenilen ilanlar, en son beğenilen önce; kampüs akışından süzülür (ek sorgu gerekmez). */
export function FavoritesPage() {
  const feed = useFeed();
  const { ordered } = useFavorites();
  const navigate = useNavigate();
  const items = useMemo(() => {
    const byId = new Map(feed.listings.map((l) => [l.id, l]));
    return ordered.map((id) => byId.get(id)).filter((l): l is Listing => !!l);
  }, [feed.listings, ordered]);

  return (
    <div className="container">
      <div className="page-title">
        <h1>Favorilerim</h1>
        {items.length > 0 && <span className="muted">{items.length} ürün</span>}
      </div>
      {feed.loading && feed.listings.length === 0 ? (
        <Spinner />
      ) : items.length === 0 ? (
        <EmptyState
          icon={<Heart size={32} />}
          title="Henüz favorin yok"
          text="Beğendiğin ürünlerdeki kalbe dokun; fiyatı düşerse ya da satılırsa buradan takip et."
        >
          <Button onClick={() => navigate('/')}>Ürünleri keşfet</Button>
        </EmptyState>
      ) : (
        <ListingGrid listings={items} />
      )}
    </div>
  );
}
