import { Link } from "react-router";

const Footer = () => (
  <footer className="border-t border-slate-800 bg-slate-950 text-white">
    <div className="mx-auto flex max-w-7xl flex-col gap-5 px-4 py-7 sm:flex-row sm:items-center sm:justify-between sm:px-6 lg:px-8">
      <Link to="/" className="text-lg font-bold tracking-tight">
        ShopVerse<span className="text-primary">.</span>
      </Link>

      <nav aria-label="Footer navigation" className="flex flex-wrap gap-x-6 gap-y-2">
        <Link to="/shop" className="text-sm text-slate-400 transition-colors hover:text-white">
          Shop
        </Link>
        <Link to="/deals" className="text-sm text-slate-400 transition-colors hover:text-white">
          Deals
        </Link>
        <Link to="/cart" className="text-sm text-slate-400 transition-colors hover:text-white">
          Cart
        </Link>
      </nav>

      <p className="text-xs text-slate-500">
        © {new Date().getFullYear()} ShopVerse
      </p>
    </div>
  </footer>
);

export default Footer;
