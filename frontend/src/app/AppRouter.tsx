import {  Route, Routes } from "react-router";
import AdminLayout from "./layouts/AdminLayout";
import DashboardPage from "../features/admin/DashboardPage";
import UsersPage from "../features/admin/UsersPage";
import CategoriesPage from "../features/admin/CategoriesPage";
import AttributesPage from "../features/admin/AttributesPage";
import ProductsPage from "../features/admin/ProductsPage";
import CouponsPage from "../features/admin/CouponsPage";
import UserLayout from "./layouts/UserLayout";
import HomePage from "../features/HomePage";
import ShopPage from "../features/catalog/pages/ShopPage";
import ProductDetailsPage from "../features/catalog/pages/ProductDetailsPage";
import CartPage from "../features/cart/pages/CartPage";
import AddressPage from "../features/profile/pages/AddressPage";
import CheckoutPage from "../features/checkout/pages/CheckoutPage";
import OrdersPage from "../features/orders/pages/OrderPage";
import OrdersAdminPage from "../features/admin/OrdersAdminPage";
import AddProduct from "../features/admin/AddProduct";
import DealsPage from "../features/catalog/pages/DealsPage";
import LoginPage from "../features/auth/pages/LoginPage";
import RegisterPage from "../features/auth/pages/RegisterPage";
import RequireRole from "../features/auth/components/RequireRole";
import RequireAuth from "../features/auth/components/RequireAuth";
import ProfilePage from "../features/profile/pages/ProfilePage";
import UsedCouponsPage from "../features/profile/pages/UsedCouponsPage";
import VerifyEmailPage from "../features/auth/pages/VerifyEmailPage";4
import ForgotPasswordPage from "../features/profile/components/ForgotPasswordPage";
import ResetPasswordPage from "../features/auth/pages/ResetPasswordPage";
import ScrollReveal from "../shared/components/ui/ScrollReveal";
import GuestRoute from "../features/auth/components/GuestRoute";
const AppRouter = () => {
  return (
    <Routes>
      {/* Admin workspace */}
      <Route path="admin" element={<RequireRole allowedRoles={["ADMIN"]} />}>
        <Route element={<AdminLayout />}>
          <Route index element={<DashboardPage />} />
          <Route path="users" element={<UsersPage />} />
          <Route path="products" element={<ProductsPage />} />
          <Route path="products/create" element={<AddProduct />} />
          <Route path="orders" element={<OrdersAdminPage />} />
          <Route path="categories" element={<CategoriesPage />} />
          <Route path="coupons" element={<CouponsPage />} />
          <Route path="attributes" element={<AttributesPage />} />
        </Route>
      </Route>
      <Route element={<GuestRoute />}>
        <Route
          path="login"
          element={
            <ScrollReveal>
              <LoginPage />
            </ScrollReveal>
          }
        />
        <Route
          path="register"
          element={
            <ScrollReveal>
              <RegisterPage />
            </ScrollReveal>
          }
        />
      </Route>
      <Route
        path="verify-email"
        element={
          <ScrollReveal>
            <VerifyEmailPage />
          </ScrollReveal>
        }
      />
      <Route
        path="/forgot-password"
        element={
          <ScrollReveal>
            <ForgotPasswordPage />
          </ScrollReveal>
        }
      />
      <Route
        path="/reset-password"
        element={
          <ScrollReveal>
            <ResetPasswordPage />
          </ScrollReveal>
        }
      />
      {/* User interface */}
      <Route element={<UserLayout />}>
        <Route index element={<HomePage />} />
        <Route path="shop" element={<ShopPage />} />
        <Route path="deals" element={<DealsPage />} />
        <Route path="product/:id" element={<ProductDetailsPage />} />
        {/* Authenticated user routes */}
        <Route element={<RequireAuth />}>
          <Route path="cart" element={<CartPage />} />
          <Route path="profile" element={<ProfilePage />} />
          <Route path="addresses" element={<AddressPage />} />
          <Route path="checkout" element={<CheckoutPage />} />
          <Route path="orders" element={<OrdersPage />} />
          <Route path="coupons" element={<UsedCouponsPage />} />
        </Route>
      </Route>
    </Routes>
  );
};

export default AppRouter;
