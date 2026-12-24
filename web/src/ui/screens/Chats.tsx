import { AlertCircle, ArrowLeft, Check, Clock, MessageSquare, Send, ShieldCheck, Tag, X } from 'lucide-react';
import { useEffect, useMemo, useRef, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { observeChat, observeMessages, observeMyChats, sendMessage } from '../../data/chats';
import type { Chat, Message } from '../../data/models';
import { otherNameOf } from '../../data/models';
import { useFeed } from '../../session/AppData';
import { useProfile } from '../../session/Session';
import { toUserMessage } from '../../util/errors';
import { formatClock, formatPrice, formatRelative } from '../../util/format';
import { ListingImage } from '../components/ListingCard';
import { Avatar, Button, EmptyState, Spinner } from '../components/ui';

/** Masaüstünde sohbet listesi ve açık sohbet yan yana; telefonda tek tek gösterilir. */
export function ChatsPage() {
  const { chatId } = useParams();
  const me = useProfile();
  const [chats, setChats] = useState<Chat[] | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(
    () =>
      observeMyChats(
        me.uid,
        // Henüz mesaj yazılmamış (sadece açılmış) sohbetler gizlenir.
        (list) => setChats(list.filter((c) => c.lastMessage)),
        (e) => setError(toUserMessage(e)),
      ),
    [me.uid],
  );

  return (
    <div className={`container chats ${chatId ? 'has-open' : ''}`}>
      <aside className="chat-list">
        <h1 className="chat-list-title">Mesajlar</h1>
        {error ? (
          <EmptyState icon={<AlertCircle size={32} />} title="Mesajlar yüklenemedi" text={error} />
        ) : chats === null ? (
          <Spinner />
        ) : chats.length === 0 ? (
          <EmptyState
            icon={<MessageSquare size={32} />}
            title="Henüz mesajın yok"
            text={'Beğendiğin bir ilanda "Mesaj gönder" ile satıcıyla konuşmaya başla.'}
          />
        ) : (
          <ul>
            {chats.map((c) => (
              <ChatRow key={c.id} chat={c} me={me.uid} active={c.id === chatId} />
            ))}
          </ul>
        )}
      </aside>
      <section className="chat-pane">
        {chatId ? (
          <ChatView key={chatId} chatId={chatId} />
        ) : (
          <div className="chat-placeholder">
            <MessageSquare size={40} />
            <p>Bir sohbet seç</p>
          </div>
        )}
      </section>
    </div>
  );
}

function ChatRow({ chat, me, active }: { chat: Chat; me: string; active: boolean }) {
  const feed = useFeed();
  // Gömülü fotoğraflar sohbete kopyalanmadığı için kapak, kampüs akışındaki ilandan alınır.
  const image = chat.listingImage ?? feed.listings.find((l) => l.id === chat.listingId)?.images[0] ?? null;
  const iAmSeller = chat.sellerId === me;
  const name = otherNameOf(chat, me);
  return (
    <li>
      <Link to={`/mesajlar/${chat.id}`} className={`chat-row ${active ? 'on' : ''}`}>
        <Avatar name={name} size={48} />
        <span className="chat-row-main">
          <span className="chat-row-top">
            <b>{name}</b>
            <span className="muted small">{formatRelative(chat.updatedAt)}</span>
          </span>
          <span className="chat-row-listing">
            <span className={`role ${iAmSeller ? 'seller' : 'buyer'}`}>{iAmSeller ? 'Alıcı' : 'Satıcı'}</span>
            <span className="ellipsis">{chat.listingTitle}</span>
          </span>
          <span className="chat-row-last ellipsis">
            {chat.lastSenderId === me && 'Sen: '}
            {chat.lastMessage}
          </span>
        </span>
        <span className="chat-thumb"><ListingImage src={image} alt="" /></span>
      </Link>
    </li>
  );
}

function ChatView({ chatId }: { chatId: string }) {
  const me = useProfile();
  const navigate = useNavigate();
  const feed = useFeed();
  const [chat, setChat] = useState<Chat | null | undefined>(undefined);
  const [messages, setMessages] = useState<Message[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [draft, setDraft] = useState('');
  const [sendError, setSendError] = useState<string | null>(null);
  const bottom = useRef<HTMLDivElement>(null);

  useEffect(() => observeChat(chatId, setChat, (e) => setError(toUserMessage(e))), [chatId]);
  useEffect(() => observeMessages(chatId, setMessages, (e) => setError(toUserMessage(e))), [chatId]);
  useEffect(() => {
    bottom.current?.scrollIntoView({ block: 'end' });
  }, [messages.length]);

  const lastMine = useMemo(() => messages.map((m) => m.senderId).lastIndexOf(me.uid), [messages, me.uid]);

  // Firestore yazımı önce yerel önbelleğe uygular; mesaj anında (saat simgesiyle) görünür.
  const post = (text: string) => {
    setSendError(null);
    sendMessage(chatId, me.uid, text).catch((e) => setSendError(toUserMessage(e)));
  };
  const send = () => {
    const text = draft.trim();
    if (!text) return;
    setDraft('');
    post(text);
  };
  /** Satıcının teklife hızlı yanıtı; normal bir mesaj olarak gönderilir. */
  const respond = (offer: number, accept: boolean) =>
    post(
      accept
        ? `✅ ${formatPrice(offer)} teklifini kabul ettim. Ne zaman buluşalım?`
        : 'Teklifini kabul edemiyorum, biraz daha yükseltebilir misin?',
    );

  if (error) return <EmptyState icon={<AlertCircle size={32} />} title="Sohbet açılamadı" text={error} />;
  if (chat === undefined) return <Spinner />;
  if (chat === null) return <EmptyState icon={<MessageSquare size={32} />} title="Sohbet bulunamadı" />;

  const iAmSeller = chat.sellerId === me.uid;
  const name = otherNameOf(chat, me.uid);
  const listing = feed.listings.find((l) => l.id === chat.listingId);
  const image = chat.listingImage ?? listing?.images[0] ?? null;

  return (
    <div className="chat">
      <header className="chat-head">
        <button className="icon-btn chat-back" onClick={() => navigate('/mesajlar')} aria-label="Geri"><ArrowLeft size={22} /></button>
        <Avatar name={name} size={40} />
        <div className="chat-head-main">
          <b>{name}</b>
          <span className="muted small">{iAmSeller ? 'Alıcı' : 'Satıcı'}</span>
        </div>
      </header>
      <Link to={`/ilan/${chat.listingId}`} className="chat-listing">
        <span className="chat-thumb"><ListingImage src={image} alt="" /></span>
        <span className="chat-listing-main">
          <b className="ellipsis">{chat.listingTitle}</b>
          {listing && <span className="muted small">{formatPrice(listing.price)}{listing.status === 'sold' ? ' · Satıldı' : ''}</span>}
        </span>
        <span className="link small">İlana git</span>
      </Link>

      <div className="messages">
        <div className="chat-safety"><ShieldCheck size={16} /> Ön ödeme yapma; buluşmayı kampüste, kalabalık bir yerde ayarla.</div>
        {messages.map((m, i) => {
          const mine = m.senderId === me.uid;
          if (m.offer != null) {
            const canRespond = iAmSeller && !mine && i > lastMine;
            return (
              <div key={m.id} className={`msg-row ${mine ? 'mine' : ''}`}>
                <div className="offer-bubble">
                  <span className="offer-label"><Tag size={14} /> {mine ? 'Teklifin' : 'Fiyat teklifi'}</span>
                  <b className="offer-amount">{formatPrice(m.offer)}</b>
                  {listing && listing.price > 0 && <span className="muted small">İlan fiyatı {formatPrice(listing.price)}</span>}
                  {canRespond && (
                    <div className="offer-actions">
                      <Button variant="secondary" icon={<X size={16} />} onClick={() => respond(m.offer!, false)}>Reddet</Button>
                      <Button icon={<Check size={16} />} onClick={() => respond(m.offer!, true)}>Kabul et</Button>
                    </div>
                  )}
                  <span className="msg-time">{formatClock(m.createdAt)}</span>
                </div>
              </div>
            );
          }
          return (
            <div key={m.id} className={`msg-row ${mine ? 'mine' : ''}`}>
              <div className="bubble">
                <span className="bubble-text">{m.text}</span>
                <span className="msg-time">
                  {formatClock(m.createdAt)}
                  {m.pending && mine && <Clock size={11} aria-label="Gönderiliyor" />}
                </span>
              </div>
            </div>
          );
        })}
        <div ref={bottom} />
      </div>

      {sendError && <div className="alert alert-error compact">{sendError}</div>}
      <form
        className="composer"
        onSubmit={(e) => {
          e.preventDefault();
          send();
        }}
      >
        <textarea
          rows={1}
          value={draft}
          placeholder="Mesaj yaz…"
          maxLength={1000}
          onChange={(e) => setDraft(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === 'Enter' && !e.shiftKey) {
              e.preventDefault();
              send();
            }
          }}
          aria-label="Mesaj"
        />
        <button className="send-btn" type="submit" disabled={!draft.trim()} aria-label="Gönder"><Send size={20} /></button>
      </form>
    </div>
  );
}
