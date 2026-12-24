import React from "react";
import { productApis } from "../shared/services/products";
import { type Product } from "../shared/types";
import { ArrowRight, Flame } from "lucide-react";
import { Link } from "react-router";
import ScrollReveal from "../shared/components/ui/ScrollReveal";
import { resizeImage } from "../shared/utils/helperFunctions";
const Deals = () => {
  const [products, setProducts] = React.useState<Product[]>([]);
  const [loading, setLoading] = React.useState<boolean>(true);
  //Fetch All deals
  React.useEffect(() => {
    productApis
      .getDeals()
      .then((data) => setProducts(data.content))
      .catch((err) => console.log("err fetching product deals", err))
      .finally(() => setLoading(false));
  }, []);
  return (
    <section className="py-12 bg-surface border-y border-border">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <ScrollReveal className="mb-10 flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <div className="inline-flex items-center gap-1 text-xs font-bold text-danger uppercase tracking-wider mb-2">
              <Flame className="w-4 h-4" />
              Special Offers
            </div>

            <h2 className="text-2xl sm:text-3xl font-bold text-text-primary">
              Deals & Discounts
            </h2>

            <p className="text-text-secondary mt-2">
              Great prices on selected products. Grab your favorites for less.
            </p>
          </div>

          <Link
            to="/deals"
            className="inline-flex items-center gap-1.5 font-semibold text-primary hover:text-primary-dark transition-colors text-sm"
          >
            <span>View All Deals</span>
            <ArrowRight className="w-4 h-4" />
          </Link>
        </ScrollReveal>

        {loading ? (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
            {Array.from({ length: 4 }).map((_, index) => (
              <div
                key={index}
                className="animate-pulse rounded-2xl border border-border overflow-hidden"
              >
                <div className="aspect-square bg-surface-alt" />
                <div className="p-4 space-y-3">
                  <div className="h-3 w-1/3 rounded bg-surface-alt" />
                  <div className="h-4 w-3/4 rounded bg-surface-alt" />
                  <div className="h-5 w-1/2 rounded bg-surface-alt" />
                </div>
              </div>
            ))}
          </div>
        ) : (
          <div className="grid grid-cols-2 auto-rows-[145px] gap-3 sm:auto-rows-[190px] sm:gap-4 lg:grid-cols-4 lg:grid-rows-[210px_210px] lg:gap-5">
            {products.map((product, index) => {
              const placementClass = [
                "row-span-2 sm:col-span-1 lg:col-start-1 lg:row-start-1",
                "sm:col-span-2 lg:col-start-2 lg:col-span-2 lg:row-start-1",
                "row-span-2 sm:col-span-1 lg:col-start-4 lg:row-start-1",
                "sm:col-span-2 lg:col-start-2 lg:col-span-2 lg:row-start-2",
              ][index % 4];

              return (
                <ScrollReveal
                  key={product.id}
                  className={placementClass}
                  delay={(index % 4) * 0.06}
                >
                  <Link
                    to={`/product/${product.id}`}
                    aria-label={`View ${product.name}`}
                    className="group relative block h-full overflow-hidden rounded-2xl bg-surface-alt shadow-md ring-1 ring-border/70 transition-all duration-300 hover:-translate-y-1 hover:shadow-xl focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary"
                  >
                    <img
                      src={resizeImage(product.imageUrls[0])}
                      alt={product.name}
                      loading="lazy"
                      className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-105"
                    />
                  </Link>
                </ScrollReveal>
              );
            })}
          </div>
        )}
      </div>
    </section>
  );
};

export default Deals;
