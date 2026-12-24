import { Heart, ImageOff } from 'lucide-react';
import { useState } from 'react';
import { Link } from 'react-router-dom';
import type { Listing } from '../../data/models';
import { categoryOf, conditionOf, coverOf } from '../../data/models';
import { useFavorites } from '../../session/AppData';
import { useProfile } from '../../session/Session';
import { firstName, formatPrice } from '../../util/format';
import { Avatar, FavoriteButton } from './ui';

/** Fotoğraf yüklenemezse ya da yoksa kategori ikonlu yer tutucu gösterir. */
export function ListingImage({ src, alt, className = '' }: { src: string | null; alt: string; className?: string }) {
  const [failed, setFailed] = useState(false);
  if (!src || failed)
    return (
      <div className={`img-placeholder ${className}`}>
        <ImageOff size={28} />
      </div>
    );
  return <img className={className} src={src} alt={alt} loading="lazy" decoding="async" onError={() => setFailed(true)} />;
}

/**
 * Fotoğraf ağırlıklı ilan kartı: üstte satıcı, kalp butonu, fiyat + beğeni sayısı,
 * marka (yoksa kategori), başlık ve ürün durumu.
 */
export function ListingCard({ listing, showSeller = true }: { listing: Listing; showSeller?: boolean }) {
  const me = useProfile();
  const { ids, toggle } = useFavorites();
  const mine = listing.sellerId === me.uid;
  const sold = listing.status === 'sold';
  return (
    <Link to={`/ilan/${listing.id}`} className="card">
      {showSeller && (
        <div className="card-seller">
          <Avatar name={listing.sellerName} size={24} />
          <span>{mine ? 'Sen' : firstName(listing.sellerName)}</span>
        </div>
      )}
      <div className="card-photo">
        <ListingImage src={coverOf(listing)} alt={listing.title} />
        {listing.price === 0 && !sold && <span className="badge-free">Ücretsiz</span>}
        {sold && <div className="sold-overlay">SATILDI</div>}
        {!mine && (
          <div className="card-fav">
            <FavoriteButton active={ids.has(listing.id)} onClick={() => toggle(listing)} />
          </div>
        )}
      </div>
      <div className="card-body">
        <div className="card-price-row">
          <strong className="card-price">{formatPrice(listing.price)}</strong>
          {listing.likeCount > 0 && (
            <span className="card-likes">
              <Heart size={14} /> {listing.likeCount}
            </span>
          )}
        </div>
        <div className="card-brand">{listing.brand || categoryOf(listing.category).label}</div>
        <div className="card-title">{listing.title}</div>
        <div className="card-cond">{conditionOf(listing.condition).label}</div>
      </div>
    </Link>
  );
}

export function ListingGrid({ listings, showSeller = true }: { listings: Listing[]; showSeller?: boolean }) {
  return (
    <div className="grid">
      {listings.map((l) => (
        <ListingCard key={l.id} listing={l} showSeller={showSeller} />
      ))}
    </div>
  );
}
