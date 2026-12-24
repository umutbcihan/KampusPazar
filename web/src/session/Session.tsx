import { onAuthStateChanged, signOut } from 'firebase/auth';
import { createContext, useCallback, useContext, useEffect, useRef, useState, type ReactNode } from 'react';
import { getOrCreateUser } from '../data/users';
import type { UserProfile } from '../data/models';
import { auth } from '../firebase';
import { isStudentEmail } from '../util/campusEmail';

export type SessionState =
  | { kind: 'loading' }
  | { kind: 'signedOut' }
  | { kind: 'unverified'; email: string }
  | { kind: 'signedIn'; profile: UserProfile };

interface SessionValue {
  state: SessionState;
  refresh: () => Promise<void>;
  onProfileChanged: (p: UserProfile) => void;
}

const SessionContext = createContext<SessionValue | null>(null);

/**
 * Sitenin tek doğruluk kaynağı olan oturum durumu. Hangi sayfaların gösterileceğine
 * (giriş, e-posta doğrulama, ana uygulama) bu durum karar verir (Android'deki SessionManager).
 */
export function SessionProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<SessionState>({ kind: 'loading' });
  const run = useRef(0);

  const refresh = useCallback(async () => {
    const id = ++run.current;
    const user = auth.currentUser;
    let next: SessionState;
    if (!user) next = { kind: 'signedOut' };
    // Kurallar zaten engeller; yine de öğrenci olmayan bir hesap oturumda tutulmaz.
    else if (!isStudentEmail(user.email)) {
      await signOut(auth);
      next = { kind: 'signedOut' };
    } else if (!user.emailVerified) next = { kind: 'unverified', email: user.email ?? '' };
    else next = { kind: 'signedIn', profile: await getOrCreateUser(user) };
    if (id === run.current) setState(next);
  }, []);

  useEffect(() => onAuthStateChanged(auth, () => void refresh()), [refresh]);

  const onProfileChanged = useCallback(
    (profile: UserProfile) => setState((s) => (s.kind === 'signedIn' ? { kind: 'signedIn', profile } : s)),
    [],
  );

  return <SessionContext.Provider value={{ state, refresh, onProfileChanged }}>{children}</SessionContext.Provider>;
}

export function useSession() {
  const v = useContext(SessionContext);
  if (!v) throw new Error('SessionProvider eksik');
  return v;
}

/** Ana uygulama sayfalarında kullanılır; o noktada kullanıcı mutlaka giriş yapmıştır. */
export function useProfile(): UserProfile {
  const { state } = useSession();
  if (state.kind !== 'signedIn') throw new Error('Oturum açık değil.');
  return state.profile;
}
