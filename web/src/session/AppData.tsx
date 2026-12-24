import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from 'react';
import { observeFavoriteIds, setFavorite } from '../data/favorites';
import { observeCampusFeed } from '../data/listings';
import type { Listing } from '../data/models';
import { toUserMessage } from '../util/errors';
import { useProfile } from './Session';
import { useToast } from '../ui/components/Toast';

interface Feed {
  loading: boolean;
  listings: Listing[];
  fromCache: boolean;
  error: string | null;
  retry: () => void;
}

interface Favorites {
  ordered: string[];
  ids: Set<string>;
  toggle: (listing: Listing) => void;
}

const FeedContext = createContext<Feed | null>(null);
const FavoritesContext = createContext<Favorites | null>(null);

/**
 * Oturum açıkken tüm sayfaların paylaştığı canlı veriler: kampüs akışı ve beğeniler.
 * Ana sayfa, ilan detayı, favoriler ve satıcı dolabı aynı tek dinleyiciden beslenir.
 */
export function AppDataProvider({ children }: { children: ReactNode }) {
  const me = useProfile();
  const toast = useToast();
  const [attempt, setAttempt] = useState(0);
  const [feed, setFeed] = useState<Omit<Feed, 'retry'>>({ loading: true, listings: [], fromCache: false, error: null });
  const [ordered, setOrdered] = useState<string[]>([]);
  const inFlight = useRef(new Set<string>());

  useEffect(() => {
    setFeed((f) => ({ ...f, loading: true, error: null }));
    return observeCampusFeed(
      me.campus,
      (listings, fromCache) => setFeed({ loading: false, listings, fromCache, error: null }),
      (e) => setFeed((f) => ({ ...f, loading: false, error: toUserMessage(e) })),
    );
  }, [me.campus, attempt]);

  useEffect(() => observeFavoriteIds(me.uid, setOrdered, () => setOrdered([])), [me.uid]);

  const ids = useMemo(() => new Set(ordered), [ordered]);
  const idsRef = useRef(ids);
  idsRef.current = ids;

  /** Kendi ilanını beğenemezsin; aynı ilana art arda basılırsa ikinci istek beklenir. */
  const toggle = useCallback(
    (listing: Listing) => {
      if (listing.sellerId === me.uid || inFlight.current.has(listing.id)) return;
      inFlight.current.add(listing.id);
      setFavorite(me.uid, listing.id, !idsRef.current.has(listing.id))
        .catch((e) => toast(toUserMessage(e)))
        .finally(() => inFlight.current.delete(listing.id));
    },
    [me.uid, toast],
  );

  const retry = useCallback(() => setAttempt((a) => a + 1), []);

  return (
    <FeedContext.Provider value={{ ...feed, retry }}>
      <FavoritesContext.Provider value={{ ordered, ids, toggle }}>{children}</FavoritesContext.Provider>
    </FeedContext.Provider>
  );
}

export function useFeed() {
  const v = useContext(FeedContext);
  if (!v) throw new Error('AppDataProvider eksik');
  return v;
}

export function useFavorites() {
  const v = useContext(FavoritesContext);
  if (!v) throw new Error('AppDataProvider eksik');
  return v;
}
