import {
  ArrowLeft,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Flag,
  Heart,
  Lock,
  MessageCircle,
  PackageX,
  RotateCcw,
  Share2,
  ShieldCheck,
  Tag,
  Trash2,
} from 'lucide-react';
import { useEffect, useMemo, useRef, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { openChat, sendMessage } from '../../data/chats';
import { deleteListing, observeListing, reportListing, setStatus } from '../../data/listings';
import type { Listing } from '../../data/models';
import { categoryOf, conditionOf } from '../../data/models';
import { useFavorites, useFeed } from '../../session/AppData';
import { useProfile } from '../../session/Session';
import { toUserMessage } from '../../util/errors';
import { firstName, formatPrice, formatRelative } from '../../util/format';
import { ListingCard, ListingImage } from '../components/ListingCard';
import { useToast } from '../components/Toast';
import { Avatar, Button, EmptyState, FavoriteButton, Modal, Pill, Spinner } from '../components/ui';

const REPORT_REASONS = [
  'Sahte veya yanıltıcı ilan',
  'Dolandırıcılık şüphesi',
  'Yasaklı veya tehlikeli ürün',
  'Uygunsuz içerik',
  'Diğer',
];

type State =
  | { kind: 'loading' }
  | { kind: 'notFound' }
  | { kind: 'otherCampus' }
  | { kind: 'error'; message: string }
  | { kind: 'loaded'; listing: Listing };

export function ListingDetailPage() {
  const { listingId = '' } = useParams();
  const me = useProfile();
  const navigate = useNavigate();
  const toast = useToast();
  const feed = useFeed();
  const favorites = useFavorites();
  const [state, setState] = useState<State>({ kind: 'loading' });
  const [busy, setBusy] = useState(false);
  const [dialog, setDialog] = useState<'offer' | 'report' | 'delete' | null>(null);

  // İlan canlı dinlenir: satıcı "satıldı" işaretlerse veya biri beğenirse sayfa anında güncellenir.
  useEffect(() => {
    setState({ kind: 'loading' });
    return observeListing(
      listingId,
      (l) => setState(l ? { kind: 'loaded', listing: l } : { kind: 'notFound' }),
      // Güvenlik kuralları başka kampüsün ilanını okumayı reddeder (kapalı devre).
      (e) =>
        setState(
          (e as { code?: string }).code === 'permission-denied'
            ? { kind: 'otherCampus' }
            : { kind: 'error', message: toUserMessage(e) },
        ),
    );
  }, [listingId]);

  const listing = state.kind === 'loaded' ? state.listing : null;
  /** Satıcının diğer satıştaki ürünleri kampüs akışından süzülür (ek sorgu gerekmez). */
  const sellerItems = useMemo(
    () => (listing ? feed.listings.filter((l) => l.sellerId === listing.sellerId && l.id !== listing.id && l.status === 'active') : []),
    [feed.listings, listing],
  );

  if (state.kind === 'loading') return <Spinner />;
  if (state.kind === 'notFound')
    return (
      <div className="container">
        <EmptyState icon={<PackageX size={32} />} title="İlan bulunamadı" text="Bu ilan kaldırılmış olabilir.">
          <Button onClick={() => navigate('/')}>Ana sayfaya dön</Button>
        </EmptyState>
      </div>
    );
  if (state.kind === 'otherCampus')
    return (
      <div className="container">
        <EmptyState icon={<Lock size={32} />} title="Bu ilan başka bir kampüse ait" text="İlanlar yalnızca aynı kampüsteki doğrulanmış öğrencilere görünür.">
          <Button onClick={() => navigate('/')}>Kampüsümün ilanları</Button>
        </EmptyState>
      </div>
    );
  if (state.kind === 'error')
    return (
      <div className="container">
        <EmptyState icon={<PackageX size={32} />} title="İlan açılamadı" text={state.message} />
      </div>
    );

  const l = state.listing;
  const isOwner = l.sellerId === me.uid;
  const sold = l.status === 'sold';

  const run = async (block: () => Promise<void>) => {
    if (busy) return;
    setBusy(true);
    try {
      await block();
    } catch (e) {
      toast(toUserMessage(e));
    }
    setBusy(false);
  };

  const contact = () => run(async () => navigate(`/mesajlar/${await openChat(l, me)}`));

  /** Teklif, sohbete özel bir mesaj olarak gönderilir; satıcı mesajlarda kabul/ret edebilir. */
  const sendOffer = (amount: number) =>
    run(async () => {
      if (!(amount >= 1 && amount < l.price)) throw new Error('Teklif, ilan fiyatından düşük olmalı.');
      const chatId = await openChat(l, me);
      await sendMessage(chatId, me.uid, `${formatPrice(amount)} teklif ediyorum.`, amount);
      setDialog(null);
      navigate(`/mesajlar/${chatId}`);
    });

  const share = async () => {
    const text = `${l.title} – ${formatPrice(l.price)} | KampüsPazar`;
    if (navigator.share) await navigator.share({ title: l.title, text, url: location.href }).catch(() => {});
    else {
      await navigator.clipboard.writeText(location.href);
      toast('İlan bağlantısı kopyalandı.');
    }
  };

  const info: [string, string][] = [
    ...(l.brand ? ([['Marka', l.brand]] as [string, string][]) : []),
    ['Durum', conditionOf(l.condition).label],
    ['Kategori', categoryOf(l.category).label],
    ['Kampüs', l.campus.toUpperCase()],
    ['Yayınlanma', formatRelative(l.createdAt)],
  ];

  return (
    <div className="container detail">
      <button className="back-link" onClick={() => (history.length > 1 ? navigate(-1) : navigate('/'))}>
        <ArrowLeft size={18} /> Geri
      </button>

      <div className="detail-grid">
        <PhotoGallery images={l.images} title={l.title} sold={sold} />

        <div className="detail-side">
          <Link to={`/satici/${l.sellerId}`} className="seller-row">
            <Avatar name={l.sellerName} size={44} />
            <span className="seller-meta">
              <b>{isOwner ? 'Senin ilanın' : l.sellerName}</b>
              <span className="muted">{l.campus.toUpperCase()} · {formatRelative(l.createdAt)}</span>
            </span>
            <span className="seller-link">Dolabı gör <ChevronRight size={16} /></span>
          </Link>

          <div className="detail-head">
            <div>
              {l.brand && <div className="detail-brand">{l.brand}</div>}
              <h1 className="detail-title">{l.title}</h1>
            </div>
            <div className="detail-icons">
              <button className="icon-btn outline" onClick={share} aria-label="Paylaş"><Share2 size={18} /></button>
              {!isOwner && (
                <button className="icon-btn outline" onClick={() => setDialog('report')} aria-label="Şikayet et"><Flag size={18} /></button>
              )}
              {!isOwner && <FavoriteButton active={favorites.ids.has(l.id)} onClick={() => favorites.toggle(l)} size={40} />}
            </div>
          </div>

          <div className={`detail-price ${l.price === 0 ? 'free' : ''}`}>{formatPrice(l.price)}</div>
          <div className="pills">
            <Pill tone="mint">{conditionOf(l.condition).label}</Pill>
            <Pill>{categoryOf(l.category).label}</Pill>
            {l.likeCount > 0 && <Pill tone="heart"><Heart size={13} fill="currentColor" /> {l.likeCount} kişi beğendi</Pill>}
            {sold && <Pill tone="amber">Satıldı</Pill>}
          </div>

          <div className="actions">
            {isOwner ? (
              <>
                <Button variant="secondary" icon={<Trash2 size={18} />} onClick={() => setDialog('delete')} disabled={busy}>Sil</Button>
                <Button
                  loading={busy}
                  icon={sold ? <RotateCcw size={18} /> : <CheckCircle2 size={18} />}
                  onClick={() =>
                    run(async () => {
                      await setStatus(l.id, sold ? 'active' : 'sold');
                      toast(sold ? 'İlan tekrar satışta.' : 'İlan satıldı olarak işaretlendi.');
                    })
                  }
                >
                  {sold ? 'Tekrar satışa çıkar' : 'Satıldı olarak işaretle'}
                </Button>
              </>
            ) : sold ? (
              <Button disabled className="btn-block">Bu ürün satıldı</Button>
            ) : (
              <>
                {l.price > 0 && (
                  <Button variant="secondary" icon={<Tag size={18} />} onClick={() => setDialog('offer')} disabled={busy}>Teklif ver</Button>
                )}
                <Button icon={<MessageCircle size={18} />} loading={busy} onClick={contact}>Mesaj gönder</Button>
              </>
            )}
          </div>

          <section className="box">
            <h2 className="box-title">Ürün bilgileri</h2>
            <dl className="info-table">
              {info.map(([k, v]) => (
                <div key={k}><dt>{k}</dt><dd>{v}</dd></div>
              ))}
            </dl>
          </section>

          <section>
            <h2 className="box-title">Açıklama</h2>
            <p className="description">{l.description || 'Satıcı açıklama eklememiş.'}</p>
          </section>

          <div className="safety">
            <ShieldCheck size={22} />
            <div>
              <b>Güvenli alışveriş</b>
              <p>Buluşmayı kampüs içinde, kalabalık bir yerde ayarla. Ürünü görmeden ön ödeme veya kapora gönderme.</p>
            </div>
          </div>
        </div>
      </div>

      {sellerItems.length > 0 && (
        <section className="more">
          <div className="more-head">
            <h2 className="section-title">{isOwner ? 'Diğer ürünlerin' : `${firstName(l.sellerName)} adlı satıcının diğer ürünleri`}</h2>
            <Link to={`/satici/${l.sellerId}`} className="link">Tümünü gör</Link>
          </div>
          <div className="hscroll">
            {sellerItems.slice(0, 12).map((s) => (
              <div className="hscroll-item" key={s.id}><ListingCard listing={s} showSeller={false} /></div>
            ))}
          </div>
        </section>
      )}

      {dialog === 'offer' && <OfferDialog listing={l} busy={busy} onClose={() => setDialog(null)} onSubmit={sendOffer} />}
      {dialog === 'report' && (
        <ReportDialog
          onClose={() => setDialog(null)}
          onSubmit={(reason) =>
            run(async () => {
              await reportListing(l.id, me.uid, reason);
              setDialog(null);
              toast('Şikayetiniz alındı. Teşekkürler!');
            })
          }
        />
      )}
      {dialog === 'delete' && (
        <Modal
          title="İlan silinsin mi?"
          onClose={() => setDialog(null)}
          footer={
            <>
              <Button variant="ghost" onClick={() => setDialog(null)}>Vazgeç</Button>
              <Button variant="danger" loading={busy} onClick={() => run(async () => { await deleteListing(l); navigate('/profil', { replace: true }); })}>Sil</Button>
            </>
          }
        >
          <p>"{l.title}" kalıcı olarak silinecek. Bu işlem geri alınamaz.</p>
        </Modal>
      )}
    </div>
  );
}

/** Kaydırılabilir fotoğraf galerisi: oklar, noktalar, "n/N" sayacı ve küçük resimler. */
function PhotoGallery({ images, title, sold }: { images: string[]; title: string; sold: boolean }) {
  const [index, setIndex] = useState(0);
  const track = useRef<HTMLDivElement>(null);
  const count = Math.max(1, images.length);

  const go = (i: number) => {
    const next = (i + count) % count;
    track.current?.scrollTo({ left: next * track.current.clientWidth, behavior: 'smooth' });
  };

  return (
    <div className="gallery">
      <div className="gallery-main">
        <div
          className="gallery-track"
          ref={track}
          onScroll={(e) => setIndex(Math.round(e.currentTarget.scrollLeft / Math.max(1, e.currentTarget.clientWidth)))}
        >
          {(images.length ? images : [null]).map((src, i) => (
            <div className="gallery-slide" key={i}>
              <ListingImage src={src} alt={`${title} – fotoğraf ${i + 1}`} />
            </div>
          ))}
        </div>
        {sold && <div className="sold-overlay big">SATILDI</div>}
        {images.length > 1 && (
          <>
            <button className="gallery-arrow left" onClick={() => go(index - 1)} aria-label="Önceki fotoğraf"><ChevronLeft size={22} /></button>
            <button className="gallery-arrow right" onClick={() => go(index + 1)} aria-label="Sonraki fotoğraf"><ChevronRight size={22} /></button>
            <span className="gallery-count">{index + 1}/{images.length}</span>
            <div className="gallery-dots">
              {images.map((_, i) => <i key={i} className={i === index ? 'on' : ''} />)}
            </div>
          </>
        )}
      </div>
      {images.length > 1 && (
        <div className="gallery-thumbs">
          {images.map((src, i) => (
            <button key={i} className={i === index ? 'on' : ''} onClick={() => go(i)} aria-label={`Fotoğraf ${i + 1}`}>
              <ListingImage src={src} alt="" />
            </button>
          ))}
        </div>
      )}
    </div>
  );
}

function OfferDialog({
  listing,
  busy,
  onClose,
  onSubmit,
}: {
  listing: Listing;
  busy: boolean;
  onClose: () => void;
  onSubmit: (amount: number) => void;
}) {
  // %10, %15 ve %20 indirimli öneriler; 10 ₺'ye yuvarlanır.
  const suggestions = [10, 15, 20]
    .map((pct) => [pct, Math.round((listing.price * (100 - pct)) / 100 / 10) * 10] as const)
    .filter(([, v]) => v >= 1 && v < listing.price);
  const [amount, setAmount] = useState('');
  const [error, setError] = useState<string | null>(null);
  const value = Number(amount);

  const submit = () => {
    if (!amount || value < 1) return setError('Bir tutar girin.');
    if (value >= listing.price) return setError(`Teklif ${formatPrice(listing.price)} altında olmalı.`);
    onSubmit(value);
  };

  return (
    <Modal
      title="Teklif ver"
      onClose={onClose}
      footer={<Button className="btn-block" loading={busy} onClick={submit}>Teklifi gönder</Button>}
    >
      <div className="offer-item">
        <ListingImage src={listing.images[0] ?? null} alt="" />
        <div>
          <b>{listing.title}</b>
          <span className="muted">İlan fiyatı: {formatPrice(listing.price)}</span>
        </div>
      </div>
      <div className="offer-suggestions">
        {suggestions.map(([pct, v]) => (
          <button
            key={pct}
            className={value === v ? 'on' : ''}
            onClick={() => { setAmount(String(v)); setError(null); }}
          >
            <b>{formatPrice(v)}</b>
            <span>%{pct} indirim</span>
          </button>
        ))}
      </div>
      <label className={`field ${error ? 'field-error' : ''}`}>
        <span className="field-label">Teklifin (₺)</span>
        <span className="field-box">
          <input
            inputMode="numeric"
            autoFocus
            placeholder="Örn. 1500"
            value={amount}
            onChange={(e) => { setAmount(e.target.value.replace(/\D/g, '').slice(0, 7)); setError(null); }}
            onKeyDown={(e) => e.key === 'Enter' && submit()}
          />
        </span>
        <span className="field-help">{error ?? 'Teklifin satıcıya mesaj olarak iletilir; kabul ederse buluşmayı ayarlarsınız.'}</span>
      </label>
    </Modal>
  );
}

function ReportDialog({ onClose, onSubmit }: { onClose: () => void; onSubmit: (reason: string) => void }) {
  const [selected, setSelected] = useState(REPORT_REASONS[0]);
  return (
    <Modal
      title="İlanı şikayet et"
      onClose={onClose}
      footer={
        <>
          <Button variant="ghost" onClick={onClose}>Vazgeç</Button>
          <Button variant="danger" onClick={() => onSubmit(selected)}>Gönder</Button>
        </>
      }
    >
      <div className="radios">
        {REPORT_REASONS.map((r) => (
          <label key={r} className="radio">
            <input type="radio" name="reason" checked={selected === r} onChange={() => setSelected(r)} />
            {r}
          </label>
        ))}
      </div>
    </Modal>
  );
}
