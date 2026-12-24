import { Navigate, Route, Routes } from 'react-router-dom';
import { AppDataProvider } from './session/AppData';
import { useSession } from './session/Session';
import { Spinner } from './ui/components/ui';
import { AppShell } from './ui/AppShell';
import { LoginPage, RegisterPage, VerifyPage } from './ui/screens/Auth';
import { HomePage } from './ui/screens/Home';
import { ListingDetailPage } from './ui/screens/ListingDetail';
import { CreateListingPage } from './ui/screens/CreateListing';
import { FavoritesPage } from './ui/screens/Favorites';
import { ChatsPage } from './ui/screens/Chats';
import { ProfilePage, SellerPage } from './ui/screens/Profile';

/** Oturum durumuna göre giriş, e-posta doğrulama ya da ana uygulama gösterilir. */
export default function App() {
  const { state } = useSession();
  switch (state.kind) {
    case 'loading':
      return <Spinner />;
    case 'signedOut':
      return (
        <Routes>
          <Route path="/kayit" element={<RegisterPage />} />
          <Route path="/giris" element={<LoginPage />} />
          <Route path="*" element={<Navigate to="/giris" replace />} />
        </Routes>
      );
    case 'unverified':
      return <VerifyPage email={state.email} />;
    case 'signedIn':
      return (
        <AppDataProvider key={state.profile.uid}>
          <Routes>
            <Route element={<AppShell />}>
              <Route index element={<HomePage />} />
              <Route path="favoriler" element={<FavoritesPage />} />
              <Route path="mesajlar" element={<ChatsPage />} />
              <Route path="mesajlar/:chatId" element={<ChatsPage />} />
              <Route path="profil" element={<ProfilePage />} />
              <Route path="sat" element={<CreateListingPage />} />
              <Route path="ilan/:listingId" element={<ListingDetailPage />} />
              <Route path="satici/:sellerId" element={<SellerPage />} />
            </Route>
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </AppDataProvider>
      );
  }
}
