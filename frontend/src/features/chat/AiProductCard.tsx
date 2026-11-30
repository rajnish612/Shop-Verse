import { useNavigate } from "react-router";
import { ArrowUpRight, Package } from "lucide-react";
import type { Product } from "../../shared/types";

interface AiProductCardProps {
  product: Product;
}

function AiProductCard({ product }: AiProductCardProps) {
  const navigate = useNavigate();

  return (
    <button
      onClick={() => navigate(`/product/${product.id}`)}
      className="group flex w-full items-center gap-3 rounded-2xl border border-slate-200 bg-white p-2.5 text-left shadow-sm transition duration-200 hover:-translate-y-0.5 hover:border-indigo-200 hover:shadow-md focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500"
    >
      <div className="relative h-[72px] w-[72px] shrink-0 overflow-hidden rounded-xl bg-slate-100">
        {product.imageUrls?.[0] ? (
          <img
            src={product.imageUrls[0]}
            alt={product.name}
            className="h-full w-full object-cover transition duration-300 group-hover:scale-105"
          />
        ) : (
          <div className="flex h-full items-center justify-center text-slate-400">
            <Package className="h-6 w-6" />
          </div>
        )}
      </div>

      <div className="min-w-0 flex-1 py-0.5">
        <h4 className="line-clamp-2 text-xs font-bold leading-5 text-slate-900 sm:text-sm">
          {product.name}
        </h4>

        <p className="mt-1 text-sm font-bold text-indigo-950">
          ₹{product.mrpPrice}
        </p>

        <p className="mt-1">
          <span className={`inline-flex items-center gap-1.5 text-[10px] font-semibold ${product.stockQuantity > 0 ? "text-emerald-700" : "text-rose-600"}`}>
            <span className={`h-1.5 w-1.5 rounded-full ${product.stockQuantity > 0 ? "bg-emerald-500" : "bg-rose-500"}`} />
            {product.stockQuantity > 0 ? "In stock" : "Out of stock"}
          </span>
        </p>
      </div>
      <ArrowUpRight className="mr-1 h-4 w-4 shrink-0 text-slate-300 transition group-hover:text-indigo-600" />
    </button>
  );
}

export default AiProductCard;
