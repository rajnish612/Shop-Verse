import React from "react";
import { Loader2, Package, Save, Trash2, UploadCloud, X } from "lucide-react";
import type { Category, Product, ProductAttribute } from "../../../shared/types";
import { productApis } from "../../../shared/services/products";
import { type UpdateProductRequest } from "../../../shared/services/products";
import { toast } from "sonner";
import { uploadImage } from "../../../shared/services/cloudinary";
import { motion } from "motion/react";
interface ProductEditModalProps {
  product: Product;
  categories: Category[];
  attributes: ProductAttribute[];
  onClose: () => void;
  onSave: (updatedProduct: Product) => void;
}

const ProductEditModal: React.FC<ProductEditModalProps> = ({
  product,
  categories,
  attributes,
  onClose,
  onSave,
}) => {
  const [name, setName] = React.useState(product.name);
  const [description, setDescription] = React.useState(product.description);
  const [categoryId, setCategoryId] = React.useState(
    String(product.categoryId),
  );
  const [mrpPrice, setMrpPrice] = React.useState(String(product.mrpPrice));
  const [discount, setDiscount] = React.useState(String(product.discount));
  const [stockQuantity, setStockQuantity] = React.useState(
    String(product.stockQuantity),
  );

  const [imageUrls, setImageUrls] = React.useState(
    product.imageUrls.join("\n"),
  );

  // Assumes product.attributes contains only the attribute values
  // currently assigned to this product.
  const [selectedAttributeValueIds, setSelectedAttributeValueIds] =
    React.useState<Set<number>>(
      new Set(
        product.attributes.flatMap((attribute) =>
          Object.keys(attribute.values).map(Number),
        ),
      ),
    );

  const [saving, setSaving] = React.useState(false);
  const [uploadingImages, setUploadingImages] = React.useState(false);
  const [error, setError] = React.useState("");

  const flattenedCategories = React.useMemo(() => {
    const result: { id: number; name: string; level: number }[] = [];

    const flatten = (items: Category[]) => {
      items.forEach((category) => {
        result.push({
          id: category.id,
          name: category.name,
          level: category.level,
        });

        if (category.children?.length) {
          flatten(category.children);
        }
      });
    };

    flatten(categories);
    return result;
  }, [categories]);

  const toggleAttributeValue = (valueId: number) => {
    setSelectedAttributeValueIds((current) => {
      const next = new Set(current);

      if (next.has(valueId)) {
        next.delete(valueId);
      } else {
        next.add(valueId);
      }

      return next;
    });
  };

  const currentImageUrls = imageUrls
    .split("\n")
    .map((url) => url.trim())
    .filter(Boolean);

  const handleImageUpload = async (
    event: React.ChangeEvent<HTMLInputElement>,
  ) => {
    const files = Array.from(event.target.files ?? []);
    if (!files.length) return;

    const validFiles = files.filter(
      (file) => file.type.startsWith("image/") && file.size <= 5 * 1024 * 1024,
    );
    if (validFiles.length !== files.length) {
      toast.error("Only image files up to 5MB are allowed.");
    }
    if (!validFiles.length) {
      event.target.value = "";
      return;
    }

    try {
      setUploadingImages(true);
      const uploadedUrls = await Promise.all(validFiles.map(uploadImage));
      setImageUrls((current) =>
        [
          ...current
            .split("\n")
            .map((url) => url.trim())
            .filter(Boolean),
          ...uploadedUrls,
        ].join("\n"),
      );
      toast.success(
        `${uploadedUrls.length} image${uploadedUrls.length === 1 ? "" : "s"} uploaded`,
      );
    } catch (uploadError) {
      console.error("Image upload failed:", uploadError);
      toast.error("Could not upload images. Please try again.");
    } finally {
      setUploadingImages(false);
      event.target.value = "";
    }
  };

  const removeImage = (index: number) => {
    setImageUrls(
      currentImageUrls
        .filter((_, imageIndex) => imageIndex !== index)
        .join("\n"),
    );
  };

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setError("");

    const parsedMrp = Number(mrpPrice);
    const parsedDiscount = Number(discount);
    const parsedStock = Number(stockQuantity);
    const parsedCategoryId = Number(categoryId);

    if (!name.trim() || !description.trim()) {
      toast.error("Name and description are required.");
      return;
    }

    if (!parsedCategoryId) {
      toast.error("Please select a category.");
      return;
    }

    if (!Number.isFinite(parsedMrp) || parsedMrp <= 0) {
      toast.error("MRP price must be greater than 0.");
      return;
    }

    if (
      !Number.isFinite(parsedDiscount) ||
      parsedDiscount < 0 ||
      parsedDiscount > 100
    ) {
      toast.error("Discount must be between 0 and 100.");
      return;
    }

    if (!Number.isInteger(parsedStock) || parsedStock < 0) {
      toast.error("Stock quantity cannot be negative.");
      return;
    }

    const request: UpdateProductRequest = {
      name: name.trim(),
      description: description.trim(),
      categoryId: parsedCategoryId,
      mrpPrice: parsedMrp,
      discount: parsedDiscount,
      stockQuantity: parsedStock,
      imageUrls: currentImageUrls,
      attributeValueIds: Array.from(selectedAttributeValueIds),
    };

    try {
      setSaving(true);

      const updatedProduct = await productApis.update(product.id, request);
      toast.success("Product updated successfully");
      onSave(updatedProduct);
    } catch {
      setError("Failed to update product.");
    } finally {
      setSaving(false);
    }
  };

  return (
    <motion.div
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      exit={{ opacity: 0 }}
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4"
    >
      <motion.div
        initial={{ opacity: 0, y: 16, scale: 0.97 }}
        animate={{ opacity: 1, y: 0, scale: 1 }}
        exit={{ opacity: 0, y: 10, scale: 0.98 }}
        transition={{ duration: 0.22, ease: "easeOut" }}
        className="max-h-[92vh] w-full max-w-4xl overflow-y-auto rounded-3xl border border-border bg-surface shadow-2xl shadow-black/20"
      >
        {/* Header */}
        <div className="sticky top-0 z-10 flex items-center justify-between border-b border-border bg-surface/95 px-6 py-5 backdrop-blur sm:px-8">
          <div className="flex items-center gap-4">
            <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-primary/10 text-primary">
              <Package className="h-6 w-6" />
            </div>
            <div>
              <p className="text-xs font-bold uppercase tracking-[0.18em] text-primary">
                Catalog management
              </p>
              <h2 className="mt-0.5 text-xl font-bold text-text-primary">
                Edit product
              </h2>
              <p className="mt-1 text-sm text-text-secondary">
                Update details, imagery, pricing, and options.
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={onClose}
            disabled={saving || uploadingImages}
            aria-label="Close edit product"
            className="rounded-xl p-2.5 text-text-secondary transition hover:bg-surface-hover hover:text-text-primary"
          >
            <X size={20} />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="space-y-6 p-6 sm:p-8">
          {/* Basic details */}
          <section className="space-y-5 rounded-2xl border border-border bg-surface p-5 shadow-sm sm:p-6">
            <div>
              <label className="mb-1 block text-sm font-medium text-text-primary">
                Product Name
              </label>
              <input
                required
                value={name}
                onChange={(e) => setName(e.target.value)}
                className="w-full rounded-lg border border-border bg-surface px-3 py-2 text-sm text-text-primary"
              />
            </div>

            <div>
              <label className="mb-1 block text-sm font-medium text-text-primary">
                Description
              </label>
              <textarea
                required
                rows={3}
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                className="w-full rounded-lg border border-border bg-surface px-3 py-2 text-sm text-text-primary"
              />
            </div>

            {/* Category */}
            <div>
              <label className="mb-1 block text-sm font-medium text-text-primary">
                Category
              </label>
              <select
                value={categoryId}
                onChange={(e) => setCategoryId(e.target.value)}
                required
                className="w-full rounded-lg border border-border bg-surface px-3 py-2 text-sm text-text-primary"
              >
                <option value="">Select category</option>

                {flattenedCategories.map((category) => (
                  <option key={category.id} value={category.id}>
                    {"— ".repeat(category.level)}
                    {category.name}
                  </option>
                ))}
              </select>
            </div>
          </section>

          {/* Pricing and stock */}
          <section className="space-y-4 rounded-2xl border border-border bg-surface p-5 shadow-sm sm:p-6">
            <div className="mb-1">
              <h3 className="font-semibold text-text-primary">
                Pricing & inventory
              </h3>
              <p className="mt-1 text-sm text-text-secondary">
                Set the selling price and available stock.
              </p>
            </div>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
              <div>
                <label className="mb-1 block text-sm font-medium text-text-primary">
                  MRP Price
                </label>
                <input
                  type="number"
                  min="0.01"
                  step="0.01"
                  required
                  value={mrpPrice}
                  onChange={(e) => setMrpPrice(e.target.value)}
                  className="w-full rounded-lg border border-border bg-surface px-3 py-2 text-sm text-text-primary"
                />
              </div>

              <div>
                <label className="mb-1 block text-sm font-medium text-text-primary">
                  Discount (%)
                </label>
                <input
                  type="number"
                  min="0"
                  max="100"
                  step="0.01"
                  value={discount}
                  onChange={(e) => setDiscount(e.target.value)}
                  className="w-full rounded-lg border border-border bg-surface px-3 py-2 text-sm text-text-primary"
                />
              </div>

              <div>
                <label className="mb-1 block text-sm font-medium text-text-primary">
                  Stock
                </label>
                <input
                  type="number"
                  min="0"
                  step="1"
                  required
                  value={stockQuantity}
                  onChange={(e) => setStockQuantity(e.target.value)}
                  className="w-full rounded-lg border border-border bg-surface px-3 py-2 text-sm text-text-primary"
                />
              </div>
            </div>
          </section>

          {/* Image URLs */}
          <section className="space-y-4 rounded-2xl border border-border bg-surface p-5 shadow-sm sm:p-6">
            <div>
              <h3 className="font-semibold text-text-primary">
                Product images
              </h3>
              <p className="mt-1 text-sm text-text-secondary">
                Upload new images or manage the current gallery.
              </p>
            </div>
            <label
              htmlFor="edit-product-images"
              className={`flex cursor-pointer flex-col items-center justify-center gap-2 rounded-2xl border-2 border-dashed border-border bg-surface-alt/60 px-5 py-7 text-center transition hover:border-primary/60 hover:bg-primary/5 ${uploadingImages ? "pointer-events-none opacity-60" : ""}`}
            >
              <span className="flex h-11 w-11 items-center justify-center rounded-xl bg-primary/10 text-primary">
                {uploadingImages ? (
                  <Loader2 className="h-5 w-5 animate-spin" />
                ) : (
                  <UploadCloud className="h-5 w-5" />
                )}
              </span>
              <span className="text-sm font-semibold text-text-primary">
                {uploadingImages
                  ? <span className="sr-only">Uploading images</span>
                  : "Click to upload product images"}
              </span>
              <span className="text-xs text-text-secondary">
                PNG, JPG or WEBP · up to 5MB each
              </span>
            </label>
            <input
              id="edit-product-images"
              type="file"
              accept="image/jpeg,image/png,image/webp"
              multiple
              disabled={uploadingImages || saving}
              onChange={handleImageUpload}
              className="sr-only"
            />
            {currentImageUrls.length > 0 && (
              <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-4">
                {currentImageUrls.map((url, index) => (
                  <div
                    key={`${url}-${index}`}
                    className="group relative aspect-square overflow-hidden rounded-xl border border-border bg-surface-alt"
                  >
                    <img
                      src={url}
                      alt={`Product image ${index + 1}`}
                      className="h-full w-full object-cover transition duration-300 group-hover:scale-105"
                    />
                    <button
                      type="button"
                      onClick={() => removeImage(index)}
                      disabled={uploadingImages || saving}
                      aria-label={`Remove image ${index + 1}`}
                      className="absolute right-2 top-2 rounded-lg bg-black/65 p-2 text-white opacity-100 transition hover:bg-red-600 sm:opacity-0 sm:group-hover:opacity-100"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                    {index === 0 && (
                      <span className="absolute bottom-2 left-2 rounded-md bg-black/65 px-2 py-1 text-[10px] font-semibold uppercase tracking-wide text-white">
                        Cover
                      </span>
                    )}
                  </div>
                ))}
              </div>
            )}
          </section>

          {/* Attributes */}
          <section className="space-y-4 rounded-2xl border border-border bg-surface p-5 shadow-sm sm:p-6">
            <div>
              <h3 className="font-semibold text-text-primary">
                Product attributes
              </h3>
              <p className="mt-1 text-sm text-text-secondary">
                Choose the options that describe this product.
              </p>
            </div>
            <div>
              <h3 className="mb-3 text-sm font-semibold text-text-primary">
                Product Attributes
              </h3>

              {attributes.length === 0 ? (
                <p className="text-xs text-text-secondary">
                  No attributes available.
                </p>
              ) : (
                <div className="space-y-4">
                  {attributes.map((attribute) => (
                    <fieldset key={attribute.id}>
                      <legend className="mb-2 text-sm font-medium text-text-secondary">
                        {attribute.name}
                      </legend>

                      <div className="flex flex-wrap gap-3">
                        {Object.entries(attribute.values).map(([id, value]) => {
                          const valueId = Number(id);

                          return (
                            <label
                              key={id}
                              className="flex items-center gap-2 text-sm text-text-primary"
                            >
                              <input
                                type="checkbox"
                                checked={selectedAttributeValueIds.has(valueId)}
                                onChange={() => toggleAttributeValue(valueId)}
                              />
                              {value}
                            </label>
                          );
                        })}
                      </div>
                    </fieldset>
                  ))}
                </div>
              )}
            </div>
          </section>

          {error && (
            <p className="rounded-lg bg-red-50 p-3 text-sm text-red-700">
              {error}
            </p>
          )}

          {/* Actions */}
          <div className="sticky bottom-0 -mx-6 -mb-6 flex justify-end gap-3 border-t border-border bg-surface/95 px-6 py-4 backdrop-blur sm:-mx-8 sm:-mb-8 sm:px-8">
            <button
              type="button"
              onClick={onClose}
              disabled={saving || uploadingImages}
              className="rounded-lg border border-border px-4 py-2 text-sm font-medium text-text-secondary hover:bg-surface-hover"
            >
              Cancel
            </button>

            <button
              type="submit"
              disabled={saving || uploadingImages}
              className="inline-flex min-w-[160px] items-center justify-center gap-2 rounded-xl bg-primary px-5 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-primary-dark disabled:cursor-not-allowed disabled:opacity-60"
            >
              {saving ? (
                <>
                  <Loader2 size={16} className="animate-spin" />
                  <span className="sr-only">Saving product</span>
                </>
              ) : (
                <>
                  <Save size={15} />
                  Save Changes
                </>
              )}
            </button>
          </div>
        </form>
      </motion.div>
    </motion.div>
  );
};

export default ProductEditModal;
