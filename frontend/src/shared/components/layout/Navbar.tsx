import { Link, useLocation, useNavigate } from "react-router";
import {
  ShoppingBag,
  ShoppingCart,
  Menu,
  ChevronDown,
  Package,
  MapPin,
  UserCircle,
  Folder,
  X,
  LayoutDashboard,
  Ticket,
  Loader2,
} from "lucide-react";
import NavbarCategoryTree from "../ui/NavbarCategoryTree";
import UserAvatar from "../ui/UserAvatar";
import { useEffect, useRef, useState } from "react";
import { useAuth } from "../../../app/providers/AuthContext";
import { authApis } from "../../services/auth";
import { AnimatePresence, motion } from "motion/react";

const navLinks = [
  { label: "Home", href: "/" },
  { label: "Shop", href: "/shop" },
];

const userDropdownItems = [
  { label: "My Profile", href: "/profile", icon: UserCircle },
  { label: "My Orders", href: "/orders", icon: Package },
  { label: "My Addresses", href: "/addresses", icon: MapPin },
  { label: "Used Coupons", href: "/coupons", icon: Ticket },
];

export function Navbar() {
  const { user, loading, refreshUser } = useAuth();
  const navigate = useNavigate();
  const [isCategoryOpen, setIsCategoryOpen] = useState(false);
  const [isUserDropdownOpen, setIsUserDropdownOpen] = useState(false);
  const [isMobileMenuOpen, setIsMobileMenuOpen] = useState(false);
  const [isLoggingOut, setIsLoggingOut] = useState(false);

  const location = useLocation();

  const userDropdownRef = useRef<HTMLDivElement>(null);

  // Close user dropdown when clicking outside
  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      if (
        userDropdownRef.current &&
        !userDropdownRef.current.contains(event.target as Node)
      ) {
        setIsUserDropdownOpen(false);
      }
    };

    document.addEventListener("mousedown", handleClickOutside);

    return () => {
      document.removeEventListener("mousedown", handleClickOutside);
    };
  }, []);

  useEffect(() => {
    setIsMobileMenuOpen(false);
    setIsCategoryOpen(false);
    setIsUserDropdownOpen(false);
  }, [location.pathname]);

  if (loading) {
    return (
      <div
        className="flex h-16 items-center justify-center"
        role="status"
        aria-label="Loading navigation"
      >
        <Loader2 className="h-6 w-6 animate-spin text-primary" />
      </div>
    );
  }

  return (
    <nav className="sticky top-0 z-50 border-b border-slate-200 bg-white shadow-sm">
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <div className="flex h-16 items-center justify-between gap-4">
          {/* Logo + Mobile Menu */}
          <div className="flex items-center gap-3">
            <button
              onClick={() => setIsMobileMenuOpen((prev) => !prev)}
              className="rounded-lg p-2 text-slate-600 transition-colors hover:bg-slate-100 lg:hidden"
              aria-label="Toggle menu"
              aria-expanded={isMobileMenuOpen}
            >
              {isMobileMenuOpen ? (
                <X className="h-5 w-5" />
              ) : (
                <Menu className="h-5 w-5" />
              )}
            </button>

            <Link to="/" className="flex shrink-0 items-center gap-2">
              <ShoppingBag className="h-7 w-7 text-indigo-600" />
              <span className="text-xl font-bold tracking-tight text-slate-900">
                Shop<span className="text-indigo-600">Verse</span>
              </span>
            </Link>
          </div>

          {/* Desktop Navigation */}
          <div className="hidden max-w-2xl flex-1 items-center gap-1 lg:flex">
            {navLinks.map((link) => (
              <Link
                key={link.href}
                to={link.href}
                className={`relative rounded-lg px-3 py-2 text-sm font-medium transition-all duration-200 hover:-translate-y-px ${
                  location.pathname === link.href
                    ? "text-indigo-600"
                    : "text-slate-600 hover:bg-slate-50 hover:text-slate-900"
                }`}
              >
                {location.pathname === link.href && (
                  <motion.span
                    layoutId="desktop-nav-active"
                    className="absolute inset-0 -z-0 rounded-lg bg-indigo-50"
                    transition={{ type: "spring", stiffness: 500, damping: 38 }}
                  />
                )}
                <span className="relative z-10">{link.label}</span>
              </Link>
            ))}

            {/* Categories */}
            <div className="relative">
              <button
                onClick={() => setIsCategoryOpen((prev) => !prev)}
                className="flex items-center gap-1.5 rounded-lg px-3 py-2 text-sm font-medium text-slate-600 transition-all duration-200 hover:-translate-y-px hover:bg-slate-50 hover:text-slate-900"
                aria-expanded={isCategoryOpen}
              >
                <Folder className="h-4 w-4 text-indigo-600" />
                Categories
                <ChevronDown
                  className={`h-4 w-4 transition-transform ${
                    isCategoryOpen ? "rotate-180" : ""
                  }`}
                />
              </button>

              <AnimatePresence>
                {isCategoryOpen && (
                  <motion.div
                    initial={{ opacity: 0, y: 8, scale: 0.98 }}
                    animate={{ opacity: 1, y: 0, scale: 1 }}
                    exit={{ opacity: 0, y: 5, scale: 0.98 }}
                    transition={{ duration: 0.16, ease: "easeOut" }}
                    className="absolute left-0 top-full z-50 mt-2 w-72 origin-top-left rounded-xl border border-slate-200 bg-white p-3 shadow-xl"
                  >
                    <NavbarCategoryTree
                      onNavigate={() => setIsCategoryOpen(false)}
                    />
                  </motion.div>
                )}
              </AnimatePresence>
            </div>
          </div>
          {!loading && user?.roles.includes("ADMIN") && (
            <Link
              to="/admin"
              className={`hidden items-center gap-2 rounded-lg px-3 py-2 text-sm font-semibold transition-colors lg:flex ${
                location.pathname.startsWith("/admin")
                  ? "bg-indigo-50 text-indigo-600"
                  : "text-indigo-600 hover:bg-indigo-50"
              }`}
            >
              <LayoutDashboard className="h-4 w-4" />
              Admin Panel
            </Link>
          )}
          {/* Right Section */}
          <div className="flex items-center gap-1 sm:gap-2">
            {/* Cart */}
            {/* Cart */}
            <Link
              to="/cart"
              className="relative rounded-lg p-2 text-slate-600 transition-colors hover:bg-slate-100"
            >
              <ShoppingCart className="h-5 w-5" />

              {(user?.cartItemsCount ?? 0) > 0 && (
                <span className="absolute -right-1 -top-1 flex h-5 min-w-5 items-center justify-center rounded-full bg-red-500 px-1 text-[10px] font-bold text-white ring-2 ring-white">
                  {(user?.cartItemsCount ?? 0) > 99
                    ? "99+"
                    : (user?.cartItemsCount ?? 0)}
                </span>
              )}
            </Link>

            {/* User Dropdown */}
            {user ? (
              <div className="relative" ref={userDropdownRef}>
                <button
                  onClick={() => setIsUserDropdownOpen((prev) => !prev)}
                  className="flex items-center gap-2 rounded-lg p-1.5 transition-colors hover:bg-slate-100"
                  aria-expanded={isUserDropdownOpen}
                  aria-haspopup="true"
                >
                  <UserAvatar
                    name={user.name}
                    avatarUrl={user.avatar}
                    className="h-8 w-8 text-xs ring-2 ring-white shadow-sm"
                  />

                  <span className="hidden max-w-[120px] truncate text-sm font-medium text-slate-700 sm:block">
                    {user.name}
                  </span>

                  <ChevronDown
                    className={`hidden h-4 w-4 text-slate-400 transition-transform sm:block ${
                      isUserDropdownOpen ? "rotate-180" : ""
                    }`}
                  />
                </button>

                <AnimatePresence>
                  {isUserDropdownOpen && (
                    <motion.div
                      initial={{ opacity: 0, y: 8, scale: 0.98 }}
                      animate={{ opacity: 1, y: 0, scale: 1 }}
                      exit={{ opacity: 0, y: 5, scale: 0.98 }}
                      transition={{ duration: 0.16, ease: "easeOut" }}
                      className="absolute right-0 top-full z-50 mt-2 w-60 origin-top-right overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xl"
                    >
                      {/* Dropdown Header */}
                      <div className="border-b border-slate-100 bg-slate-50 px-4 py-3">
                        <p className="text-sm font-semibold text-slate-900">
                          {user.name}
                        </p>
                        <p className="truncate text-xs text-slate-500">
                          {user.email}
                        </p>
                      </div>

                      {/* Dropdown Links */}
                      <div className="p-2">
                        {userDropdownItems.map((item) => (
                          <Link
                            key={item.href}
                            to={item.href}
                            onClick={() => setIsUserDropdownOpen(false)}
                            className="flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium text-slate-600 transition-colors hover:bg-indigo-50 hover:text-indigo-600"
                          >
                            <item.icon className="h-4 w-4" />
                            {item.label}
                          </Link>
                        ))}
                      </div>

                      {/* Logout */}
                      <div className="border-t border-slate-100 p-2">
                        <button
                          onClick={async () => {
                            if (isLoggingOut) return;

                            setIsLoggingOut(true);

                            try {
                              await authApis.logout();

                              try {
                                await refreshUser();
                              } catch {
                                // Expected 401 after logout
                              }

                              navigate("/login", { replace: true });
                            } catch (error) {
                              console.error("Logout failed:", error);
                            } finally {
                              setIsLoggingOut(false);
                            }
                          }}
                          disabled={isLoggingOut}
                          aria-busy={isLoggingOut}
                          className="flex w-full items-center gap-2 rounded-lg px-3 py-2.5 text-left text-sm font-medium text-red-600 transition-colors hover:bg-red-50 disabled:cursor-not-allowed disabled:opacity-60"
                        >
                          {isLoggingOut ? (
                            <>
                              <Loader2 className="h-4 w-4 animate-spin" />
                              Logging out...
                            </>
                          ) : (
                            "Logout"
                          )}
                        </button>
                      </div>
                    </motion.div>
                  )}
                </AnimatePresence>
              </div>
            ) : (
              <div className="flex items-center gap-1.5 sm:gap-2">
                <Link
                  to="/login"
                  className="whitespace-nowrap rounded-lg px-2.5 py-2 text-xs font-semibold text-slate-600 transition-colors hover:bg-slate-100 hover:text-indigo-600 sm:px-4 sm:text-sm"
                >
                  Login
                </Link>

                <Link
                  to="/register"
                  className="whitespace-nowrap rounded-lg bg-indigo-600 px-2.5 py-2 text-xs font-semibold text-white shadow-sm transition-colors hover:bg-indigo-700 sm:px-4 sm:text-sm"
                >
                  Sign Up
                </Link>
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Mobile Drawer */}
      <AnimatePresence>
        {isMobileMenuOpen && (
          <motion.div
            key="mobile-navigation"
            initial={{ opacity: 1 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="pointer-events-none fixed inset-0 z-50 lg:hidden"
          >
            {/* Overlay */}
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              transition={{ duration: 0.18 }}
              className="pointer-events-auto absolute inset-x-0 bottom-0 top-16 bg-black/30"
              onClick={() => setIsMobileMenuOpen(false)}
            />

            <motion.div
              initial={{ x: "-100%" }}
              animate={{ x: 0 }}
              exit={{ x: "-100%" }}
              transition={{ type: "spring", stiffness: 360, damping: 34 }}
              className="pointer-events-auto fixed bottom-0 left-0 top-16 z-[60] flex w-80 max-w-[calc(100vw-1rem)] min-h-0 flex-col border-r border-slate-200 bg-white shadow-2xl"
            >
              {/* Mobile Navigation */}
              <div className="min-h-0 flex-1 overflow-y-auto overscroll-contain">
                <div className="space-y-1 px-2 py-3">
                  {navLinks.map((link) => (
                    <Link
                      key={link.href}
                      to={link.href}
                      onClick={() => setIsMobileMenuOpen(false)}
                      className={`block rounded-lg px-4 py-3 text-sm font-medium transition-all duration-200 active:scale-[0.99] ${
                        location.pathname === link.href
                          ? "bg-indigo-50 text-indigo-600 shadow-sm"
                          : "text-slate-700 hover:bg-slate-50"
                      }`}
                    >
                      {link.label}
                    </Link>
                  ))}
                </div>

                {/* Mobile Categories */}
                <div className="mt-2 border-t border-slate-100 px-3 pb-4 pt-3">
                  <p className="mb-3 px-1 text-xs font-semibold uppercase tracking-wider text-slate-400">
                    Categories
                  </p>

                  <Link
                    to="/shop"
                    onClick={() => setIsMobileMenuOpen(false)}
                    className="mb-2 block rounded-lg px-3 py-2 text-sm font-medium text-indigo-600 hover:bg-indigo-50"
                  >
                    Browse all products
                  </Link>

                  <NavbarCategoryTree
                    onNavigate={() => setIsMobileMenuOpen(false)}
                  />
                </div>
              </div>

              {/* Mobile User Section */}
              {user ? (
                <div className="shrink-0 border-t border-slate-200 bg-slate-50 p-4">
                  <div className="mb-3 flex items-center gap-3">
                    <UserAvatar
                      name={user.name}
                      avatarUrl={user.avatar}
                      className="h-10 w-10 text-sm"
                    />

                    <div className="min-w-0">
                      <p className="truncate text-sm font-semibold text-slate-900">
                        {user.name}
                      </p>
                      <p className="truncate text-xs text-slate-500">
                        {user.email}
                      </p>
                    </div>
                  </div>

                  {user.roles.includes("ADMIN") && (
                    <Link
                      to="/admin"
                      onClick={() => setIsMobileMenuOpen(false)}
                      className="mb-2 flex items-center gap-2 rounded-lg px-3 py-2 text-sm font-semibold text-indigo-600 transition-colors hover:bg-white"
                    >
                      <LayoutDashboard className="h-4 w-4" />
                      Admin Panel
                    </Link>
                  )}

                  <div className="grid grid-cols-2 gap-2">
                    {userDropdownItems.map((item) => (
                      <Link
                        key={item.href}
                        to={item.href}
                        onClick={() => setIsMobileMenuOpen(false)}
                        className="flex items-center gap-2 rounded-lg px-3 py-2 text-xs font-medium text-slate-600 transition-colors hover:bg-white hover:text-indigo-600"
                      >
                        <item.icon className="h-3.5 w-3.5" />
                        {item.label}
                      </Link>
                    ))}
                  </div>
                </div>
              ) : (
                <div className="flex shrink-0 items-center justify-center gap-2 border-t border-slate-200 bg-slate-50 p-4">
                  <Link
                    to="/login"
                    onClick={() => setIsMobileMenuOpen(false)}
                    className="rounded-lg px-4 py-2 text-sm font-semibold text-slate-600 transition-colors hover:bg-white hover:text-indigo-600"
                  >
                    Login
                  </Link>

                  <Link
                    to="/register"
                    onClick={() => setIsMobileMenuOpen(false)}
                    className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white shadow-sm transition-colors hover:bg-indigo-700"
                  >
                    Sign Up
                  </Link>
                </div>
              )}
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>
    </nav>
  );
}

export default Navbar;
