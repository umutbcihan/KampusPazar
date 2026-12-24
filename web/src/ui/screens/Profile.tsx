import { ArrowLeft, BadgeCheck, GraduationCap, LogOut, MoreVertical, Pencil, Plus, HandCoins, Shield, Store, UserX } from 'lucide-react';
import { useEffect, useMemo, useState, type ReactNode } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { logout } from '../../data/auth';
import { observeMyListings } from '../../data/listings';
import type { Listing, UserProfile } from '../../data/models';
import { getUser, updateUser } from '../../data/users';
import { useFeed } from '../../session/AppData';
import { useProfile, useSession } from '../../session/Session';
import { toUserMessage } from '../../util/errors';
import { firstName } from '../../util/format';
import { ListingGrid } from '../components/ListingCard';
import { useToast } from '../components/Toast';
import { Avatar, Button, EmptyState, Modal, Spinner, TextField } from '../components/ui';

type ClosetFilter = 'active' | 'sold';

/** Kendi dolabın: satıştaki ve satılan ürünlerin, istatistikler ve profil işlemleri. */
export function ProfilePage() {
  const me = useProfile();
  const navigate = useNavigate();
  const [items, setItems] = useState<Listing[] | null>(null);
  const [menu, setMenu] = useState(false);
  const [dialog, setDialog] = useState<'edit' | 'logout' | 'tips' | null>(null);

  useEffect(() => observeMyListings(me.uid, setItems, () => setItems([])), [me.uid]);

  return (
    <div className="container">
      <div className="page-title spread">
        <h1>Profilim</h1>
        <div className="menu-wrap">
          <button className="icon-btn" onClick={() => setMenu((m) => !m)} aria-label="Diğer"><MoreVertical size={22} /></button>
          {menu && (
            <div className="menu" onMouseLeave={() => setMenu(false)}>
              <button onClick={() => { setMenu(false); setDialog('tips'); }}><Shield size={18} /> Güvenli alışveriş</button>
              <button className="danger" onClick={() => { setMenu(false); setDialog('logout'); }}><LogOut size={18} /> Çıkış yap</button>
            </div>
          )}
        </div>
      </div>
      <ClosetLayout
        profile={me}
        items={items}
        actions={
          <div className="profile-actions">
            <Button variant="secondary" icon={<Pencil size={16} />} onClick={() => setDialog('edit')}>Profili düzenle</Button>
            <Button icon={<Plus size={18} />} onClick={() => navigate('/sat')}>İlan ver</Button>
          </div>
        }
        emptyActive={
          <EmptyState icon={<Store size={32} />} title="Dolabın boş" text="Kullanmadığın eşyalar başka bir öğrencinin işine yarayabilir.">
            <Button icon={<Plus size={18} />} onClick={() => navigate('/sat')}>İlan ver</Button>
          </EmptyState>
        }
        emptySold={<EmptyState icon={<HandCoins size={32} />} title="Henüz satış yok" text={'Sattığın ürünleri "Satıldı" olarak işaretlediğinde burada görünür.'} />}
      />

      {dialog === 'edit' && <EditProfileDialog profile={me} onClose={() => setDialog(null)} />}
      {dialog === 'logout' && (
        <Modal
          title="Çıkış yapılsın mı?"
          onClose={() => setDialog(null)}
          footer={
            <>
              <Button variant="ghost" onClick={() => setDialog(null)}>Vazgeç</Button>
              <Button variant="danger" onClick={() => void logout()}>Çıkış yap</Button>
            </>
          }
        >
          <p>Tekrar giriş yapmak için öğrenci e-postan ve şifren gerekecek.</p>
        </Modal>
      )}
      {dialog === 'tips' && (
        <Modal title="Güvenli alışveriş" onClose={() => setDialog(null)} footer={<Button onClick={() => setDialog(null)}>Anladım</Button>}>
          <ul className="tips">
            <li>Buluşmaları kampüs içinde, kalabalık ve aydınlık yerlerde yap.</li>
            <li>Ürünü görmeden ön ödeme veya kapora gönderme.</li>
            <li>Kişisel bilgilerini (TC, adres, banka) paylaşma; yazışmayı site içinde tut.</li>
            <li>Şüpheli ilanları bayrak simgesiyle bildir.</li>
          </ul>
        </Modal>
      )}
    </div>
  );
}

/** Başka bir öğrencinin dolabı (ilan detayındaki "Dolabı gör"). */
export function SellerPage() {
  const { sellerId = '' } = useParams();
  const me = useProfile();
  const navigate = useNavigate();
  const feed = useFeed();
  const [profile, setProfile] = useState<UserProfile | null | undefined>(undefined);

  useEffect(() => {
    if (sellerId === me.uid) {
      navigate('/profil', { replace: true });
      return;
    }
    let alive = true;
    getUser(sellerId)
      .then((p) => alive && setProfile(p))
      .catch(() => alive && setProfile(null));
    return () => {
      alive = false;
    };
  }, [sellerId, me.uid, navigate]);

  // Satıcının ürünleri kampüs akışından süzülür (kapalı devre: yalnızca aynı kampüs).
  const items = useMemo(
    () => (feed.loading && feed.listings.length === 0 ? null : feed.listings.filter((l) => l.sellerId === sellerId)),
    [feed.listings, feed.loading, sellerId],
  );

  return (
    <div className="container">
      <div className="page-title">
        <button className="icon-btn" onClick={() => navigate(-1)} aria-label="Geri"><ArrowLeft size={22} /></button>
        <h1>{profile ? `${firstName(profile.name)} adlı satıcının dolabı` : 'Satıcının dolabı'}</h1>
      </div>
      {profile === undefined ? (
        <Spinner />
      ) : profile === null ? (
        <EmptyState icon={<UserX size={32} />} title="Satıcı bulunamadı" />
      ) : (
        <ClosetLayout
          profile={profile}
          items={items}
          emptyActive={<EmptyState icon={<Store size={32} />} title="Satışta ürün yok" text="Bu öğrencinin şu an satışta ürünü bulunmuyor." />}
          emptySold={<EmptyState icon={<HandCoins size={32} />} title="Henüz satış yok" text="Bu öğrencinin satılmış ürünü yok." />}
        />
      )}
    </div>
  );
}

function ClosetLayout({
  profile,
  items,
  actions,
  emptyActive,
  emptySold,
}: {
  profile: UserProfile;
  items: Listing[] | null;
  actions?: ReactNode;
  emptyActive: ReactNode;
  emptySold: ReactNode;
}) {
  const [filter, setFilter] = useState<ClosetFilter>('active');
  const active = items?.filter((l) => l.status === 'active') ?? [];
  const sold = items?.filter((l) => l.status === 'sold') ?? [];
  const likes = items?.reduce((sum, l) => sum + l.likeCount, 0) ?? 0;
  const shown = filter === 'active' ? active : sold;

  return (
    <>
      <section className="closet-head">
        <Avatar name={profile.name} size={88} />
        <div className="closet-info">
          <h2>{profile.name}</h2>
          <span className="verified"><BadgeCheck size={16} /> {profile.campus.toUpperCase()} · Doğrulanmış</span>
          {profile.department && <span className="muted"><GraduationCap size={16} /> {profile.department}</span>}
        </div>
        <div className="stats">
          <Stat label="Satışta" value={items ? active.length : null} />
          <Stat label="Satılan" value={items ? sold.length : null} />
          <Stat label="Beğeni" value={items ? likes : null} />
        </div>
        {actions}
      </section>

      <div className="tabs" role="tablist">
        <button role="tab" aria-selected={filter === 'active'} className={filter === 'active' ? 'on' : ''} onClick={() => setFilter('active')}>
          Satışta ({active.length})
        </button>
        <button role="tab" aria-selected={filter === 'sold'} className={filter === 'sold' ? 'on' : ''} onClick={() => setFilter('sold')}>
          Satıldı ({sold.length})
        </button>
      </div>

      {items === null ? <Spinner /> : shown.length === 0 ? (filter === 'active' ? emptyActive : emptySold) : <ListingGrid listings={shown} showSeller={false} />}
    </>
  );
}

function Stat({ label, value }: { label: string; value: number | null }) {
  return (
    <div className="stat">
      <b>{value ?? '–'}</b>
      <span>{label}</span>
    </div>
  );
}

function EditProfileDialog({ profile, onClose }: { profile: UserProfile; onClose: () => void }) {
  const { onProfileChanged } = useSession();
  const toast = useToast();
  const [name, setName] = useState(profile.name);
  const [department, setDepartment] = useState(profile.department);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const save = async () => {
    if (name.trim().length < 3) return setError('Ad soyad en az 3 karakter olmalı.');
    setSaving(true);
    try {
      await updateUser(profile.uid, name, department);
      onProfileChanged({ ...profile, name: name.trim(), department: department.trim() });
      toast('Profil güncellendi.');
      onClose();
    } catch (e) {
      setError(toUserMessage(e));
      setSaving(false);
    }
  };

  return (
    <Modal
      title="Profili düzenle"
      onClose={onClose}
      footer={
        <>
          <Button variant="ghost" onClick={onClose}>Vazgeç</Button>
          <Button loading={saving} onClick={save}>Kaydet</Button>
        </>
      }
    >
      <div className="stack">
        <TextField label="Ad soyad" value={name} maxLength={60} error={error} onChange={(e) => { setName(e.target.value); setError(null); }} />
        <TextField label="Bölüm" value={department} maxLength={80} onChange={(e) => setDepartment(e.target.value)} />
        <p className="muted small">E-posta ve kampüs değiştirilemez.</p>
      </div>
    </Modal>
  );
}
