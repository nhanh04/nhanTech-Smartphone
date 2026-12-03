import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AdminLayout } from './components/AdminLayout';
import { ProtectedRoute } from './components/ProtectedRoute';
import { StorefrontLayout } from './components/StorefrontLayout';
import { AuthProvider, useAuth } from './context/AuthContext';
import { CartProvider } from './context/CartContext';
import { AccountPage } from './pages/AccountPage';
import { AdminCatalogPage } from './pages/AdminCatalogPage';
import { AdminDashboardPage } from './pages/AdminDashboardPage';
import { AdminInventoryPage } from './pages/AdminInventoryPage';
import { AdminOrdersPage } from './pages/AdminOrdersPage';
import { CartPage } from './pages/CartPage';
import { CheckoutPage } from './pages/CheckoutPage';
import { ForgotPasswordPage } from './pages/ForgotPasswordPage';
import { HomePage } from './pages/HomePage';
import { LoginPage } from './pages/LoginPage';
import { OrderDetailPage } from './pages/OrderDetailPage';
import { OrdersPage } from './pages/OrdersPage';
import { ProductDetailPage } from './pages/ProductDetailPage';
import { ProductsPage } from './pages/ProductsPage';
import { RegisterPage } from './pages/RegisterPage';
import { VerifyEmailPage } from './pages/VerifyEmailPage';
import { VnpayReturnPage } from './pages/VnpayReturnPage';

function AdminIndexRoute() {
  const { hasRole } = useAuth();
  if (hasRole('ADMIN')) {
    return <AdminDashboardPage />;
  }
  return <Navigate to="/admin/orders" replace />;
}

export function App() {
  return (
    <AuthProvider>
      <CartProvider>
        <BrowserRouter>
          <Routes>
            <Route element={<StorefrontLayout />}>
              <Route path="/" element={<HomePage />} />
              <Route path="/san-pham" element={<ProductsPage />} />
              <Route path="/san-pham/:slug" element={<ProductDetailPage />} />
              <Route path="/dang-ky" element={<RegisterPage />} />
              <Route path="/xac-minh-email" element={<VerifyEmailPage />} />
              <Route path="/dang-nhap" element={<LoginPage />} />
              <Route path="/quen-mat-khau" element={<ForgotPasswordPage />} />
              <Route
                path="/gio-hang"
                element={
                  <ProtectedRoute disallowRoles={['ADMIN']} redirectOnDisallowTo="/admin">
                    <CartPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/checkout"
                element={
                  <ProtectedRoute disallowRoles={['ADMIN']} redirectOnDisallowTo="/admin">
                    <CheckoutPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/thanh-toan/vnpay-return"
                element={
                  <ProtectedRoute disallowRoles={['ADMIN']} redirectOnDisallowTo="/admin">
                    <VnpayReturnPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/don-hang"
                element={
                  <ProtectedRoute disallowRoles={['ADMIN']} redirectOnDisallowTo="/admin">
                    <OrdersPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/don-hang/:id"
                element={
                  <ProtectedRoute disallowRoles={['ADMIN']} redirectOnDisallowTo="/admin">
                    <OrderDetailPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/tai-khoan"
                element={
                  <ProtectedRoute>
                    <AccountPage />
                  </ProtectedRoute>
                }
              />
            </Route>

            <Route
              path="/admin"
              element={
                <ProtectedRoute allowedRoles={['ADMIN', 'STAFF']}>
                  <AdminLayout />
                </ProtectedRoute>
              }
            >
              <Route index element={<AdminIndexRoute />} />
              <Route
                path="orders"
                element={
                  <ProtectedRoute allowedRoles={['ADMIN', 'STAFF']}>
                    <AdminOrdersPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="catalog"
                element={
                  <ProtectedRoute allowedRoles={['ADMIN', 'STAFF']}>
                    <AdminCatalogPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="inventory"
                element={
                  <ProtectedRoute allowedRoles={['ADMIN']}>
                    <AdminInventoryPage />
                  </ProtectedRoute>
                }
              />
            </Route>

            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </BrowserRouter>
      </CartProvider>
    </AuthProvider>
  );
}

export default App;
