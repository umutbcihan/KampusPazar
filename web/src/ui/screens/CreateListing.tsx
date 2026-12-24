import { ArrowLeft, ImagePlus, Send, X } from 'lucide-react';
import { useEffect, useMemo, useRef, useState, type DragEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { AppConfig } from '../../config';
import { createListing } from '../../data/listings';
import type { CategoryKey, ConditionKey } from '../../data/models';
import { CATEGORIES, CONDITIONS } from '../../data/models';
import { useProfile } from '../../session/Session';
import { toUserMessage } from '../../util/errors';
import { Button, TextField } from '../components/ui';

const TITLE_MAX = 80;
const DESCRIPTION_MAX = 1000;
const PRICE_MAX = 1_000_000;
const BRAND_MAX = 40;

export function CreateListingPage() {
  const me = useProfile();
  const navigate = useNavigate();
  const [title, setTitle] = useState('');
  const [brand, setBrand] = useState('');
  const [price, setPrice] = useState('');
  const [category, setCategory] = useState<CategoryKey | null>(null);
  const [condition, setCondition] = useState<ConditionKey>('USED');
  const [description, setDescription] = useState('');
  const [photos, setPhotos] = useState<File[]>([]);
  const [errors, setErrors] = useState<{ title?: string | null; price?: string | null; category?: string | null }>({});
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const addPhotos = (files: FileList | File[] | null) => {
    const images = Array.from(files ?? []).filter((f) => f.type.startsWith('image/'));
    setPhotos((p) => {
      const known = new Set(p.map((f) => `${f.name}:${f.size}`));
      return [...p, ...images.filter((f) => !known.has(`${f.name}:${f.size}`))].slice(0, AppConfig.MAX_PHOTOS);
    });
  };

  const submit = async () => {
    if (submitting) return;
    const p = price === '' ? null : Number(price);
    const checked = {
      title: title.trim().length < 3 ? 'Başlık en az 3 karakter olmalı.' : null,
      price: p === null ? 'Fiyat girin (ücretsiz için 0).' : p > PRICE_MAX ? 'Fiyat en fazla 1.000.000 ₺ olabilir.' : null,
      category: category ? null : 'Bir kategori seçin.',
    };
    setErrors(checked);
    setError(null);
    if (checked.title || checked.price || checked.category) return;
    setSubmitting(true);
    try {
      const id = await createListing(
        { title, description, price: p!, category: category!, condition, brand, photos },
        me,
      );
      navigate(`/ilan/${id}`, { replace: true });
    } catch (e) {
      setError(toUserMessage(e));
      setSubmitting(false);
    }
  };

  return (
    <div className="container narrow">
      <div className="page-head">
        <button className="icon-btn" onClick={() => navigate(-1)} aria-label="Geri"><ArrowLeft size={22} /></button>
        <h1>Yeni ilan</h1>
      </div>

      <div className="create-grid">
        <section>
          <PhotoPicker
            photos={photos}
            onAdd={addPhotos}
            onRemove={(f) => setPhotos((p) => p.filter((x) => x !== f))}
            onMakeCover={(f) => setPhotos((p) => [f, ...p.filter((x) => x !== f)])}
          />
        </section>

        <section className="stack">
          <TextField
            label="Başlık"
            placeholder="Örn. Calculus 8. baskı ders kitabı"
            value={title}
            maxLength={TITLE_MAX}
            counter={`${title.length}/${TITLE_MAX}`}
            error={errors.title}
            onChange={(e) => { setTitle(e.target.value); setErrors({ ...errors, title: null }); }}
          />
          <div className="two-col">
            <TextField
              label="Marka (isteğe bağlı)"
              placeholder="Örn. Apple, IKEA, Pearson"
              value={brand}
              maxLength={BRAND_MAX}
              onChange={(e) => setBrand(e.target.value)}
            />
            <TextField
              label="Fiyat (₺)"
              inputMode="numeric"
              placeholder="0"
              value={price}
              error={errors.price}
              supporting="Ücretsiz vermek için 0 yaz"
              onChange={(e) => { setPrice(e.target.value.replace(/\D/g, '').slice(0, 7)); setErrors({ ...errors, price: null }); }}
            />
          </div>

          <div>
            <h3 className="label-title">Kategori</h3>
            <div className="choice-chips">
              {CATEGORIES.map((c) => (
                <button
                  key={c.key}
                  type="button"
                  className={`choice ${category === c.key ? 'on' : ''}`}
                  onClick={() => { setCategory(c.key); setErrors({ ...errors, category: null }); }}
                >
                  <img src={c.photo} alt="" /> {c.label}
                </button>
              ))}
            </div>
            {errors.category && <span className="error-text">{errors.category}</span>}
          </div>

          <div>
            <h3 className="label-title">Ürünün durumu</h3>
            <div className="segmented">
              {CONDITIONS.map((c) => (
                <button key={c.key} type="button" className={condition === c.key ? 'on' : ''} onClick={() => setCondition(c.key)}>
                  {c.label}
                </button>
              ))}
            </div>
          </div>

          <TextField
            label="Açıklama"
            multiline
            placeholder="Ürünün durumu, eksikleri, nerede teslim edebileceğin…"
            value={description}
            maxLength={DESCRIPTION_MAX}
            counter={`${description.length}/${DESCRIPTION_MAX}`}
            onChange={(e) => setDescription(e.target.value)}
          />

          {error && <div className="alert alert-error">{error}</div>}
          <Button className="btn-block btn-lg" icon={<Send size={18} />} loading={submitting} onClick={submit}>
            İlanı yayınla
          </Button>
        </section>
      </div>
    </div>
  );
}

function PhotoPicker({
  photos,
  onAdd,
  onRemove,
  onMakeCover,
}: {
  photos: File[];
  onAdd: (files: FileList | File[] | null) => void;
  onRemove: (f: File) => void;
  onMakeCover: (f: File) => void;
}) {
  const input = useRef<HTMLInputElement>(null);
  const [dragging, setDragging] = useState(false);
  const previews = useMemo(() => photos.map((f) => URL.createObjectURL(f)), [photos]);
  useEffect(() => () => previews.forEach(URL.revokeObjectURL), [previews]);

  const drop = (e: DragEvent) => {
    e.preventDefault();
    setDragging(false);
    onAdd(e.dataTransfer.files);
  };
  const dragProps = {
    onDragOver: (e: DragEvent) => { e.preventDefault(); setDragging(true); },
    onDragLeave: () => setDragging(false),
    onDrop: drop,
  };
  const full = photos.length >= AppConfig.MAX_PHOTOS;

  return (
    <div>
      <input
        ref={input}
        type="file"
        accept="image/*"
        multiple
        hidden
        onChange={(e) => { onAdd(e.target.files); e.target.value = ''; }}
      />
      {photos.length === 0 ? (
        <button type="button" className={`photo-drop ${dragging ? 'drag' : ''}`} onClick={() => input.current?.click()} {...dragProps}>
          <span className="photo-drop-icon"><ImagePlus size={30} /></span>
          <b>Fotoğraf ekle</b>
          <span className="muted">En fazla {AppConfig.MAX_PHOTOS} fotoğraf · fotoğraflı ilanlar daha hızlı satılır</span>
          <span className="muted small">Sürükleyip bırakabilir ya da tıklayıp seçebilirsin</span>
        </button>
      ) : (
        <>
          <div className="photo-grid" {...dragProps}>
            {photos.map((f, i) => (
              <div key={previews[i]} className="photo-tile">
                <button type="button" className="photo-tile-img" onClick={() => onMakeCover(f)} title="Kapak yap">
                  <img src={previews[i]} alt={`Fotoğraf ${i + 1}`} />
                </button>
                {i === 0 && <span className="cover-pill">Kapak</span>}
                <button type="button" className="photo-remove" onClick={() => onRemove(f)} aria-label="Fotoğrafı kaldır"><X size={16} /></button>
              </div>
            ))}
            {!full && (
              <button type="button" className={`photo-add ${dragging ? 'drag' : ''}`} onClick={() => input.current?.click()}>
                <ImagePlus size={24} />
                <span>{photos.length}/{AppConfig.MAX_PHOTOS}</span>
              </button>
            )}
          </div>
          <p className="muted small">İlk fotoğraf kapak olarak görünür. Kapak yapmak için bir fotoğrafa tıkla.</p>
        </>
      )}
    </div>
  );
}
