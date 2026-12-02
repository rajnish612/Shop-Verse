import React from "react";
import { attributesApi } from "../../shared/services/attributes";
import { Link } from "react-router";
import { type Category, type ProductAttribute } from "../../shared/types";
import {
  productApis,
  type CreateProductRequest,
} from "../../shared/services/products";
import { categoriesApi } from "../../shared/services/category";
import CategoryTreeFilter from "../../shared/components/ui/CategoryTreeFilter";
import { validateProductCreationForm } from "../../shared/utils/helperFunctions";
import { uploadImage } from "../../shared/services/cloudinary";
import { toast } from "sonner";
import { ImagePlus, Loader2, PackagePlus, Trash2, UploadCloud } from "lucide-react";

const AddProduct: React.FC = () => {
  const [attributes, setAttributes] = React.useState<ProductAttribute[]>([]);
  const [categories, setCategories] = React.useState<Category[]>([]);
  const [formData, setFormData] = React.useState<CreateProductRequest>({
    name: "",
    description: "",
    categoryId: 0,
    mrpPrice: 0,
    discount: 0,
    stockQuantity: 0,
    imageUrls: [],
    attributeValueIds: new Set<number>(),
  });
  const [saving, setIsSaving] = React.useState<boolean>(false);
  const [selectedCategoryId, setSelectedCategoryId] = React.useState<
    number | null
  >(null);
  const [categoriesLoading, setCategoriesLoading] =
    React.useState<boolean>(true);
  const [attributesLoading, setAttributesLoading] =
    React.useState<boolean>(false);
  //For product image upload
  const [uploadingImages, setUploadingImages] = React.useState(false);
  const [uploadError, setUploadError] = React.useState("");
  //Fetch all attributes
  React.useEffect(() => {
    attributesApi
      .getAll()
      .then((data) => setAttributes(data))
      .catch((err) => console.log("err", err))
      .finally(() => setAttributesLoading(false));
  }, []);

  //Toggle attribute selection
  const toggleAttribute = (valueId: number) => {
    setFormData((prev) => {
      const updated = new Set(prev.attributeValueIds);

      if (updated.has(valueId)) {
        updated.delete(valueId);
      } else {
        updated.add(valueId);
      }

      return {
        ...prev,
        attributeValueIds: updated,
      };
    });
  };
  //Handle change
  const handleChange = <K extends keyof CreateProductRequest>(
    field: K,
    value: CreateProductRequest[K],
  ) => {
    setFormData((prev) => ({
      ...prev,
      [field]: value,
    }));
  };

  //Fetch all categories
  React.useEffect(() => {
    categoriesApi
      .getAll()
      .then((data) => setCategories(data))
      .catch((err) => {
        console.error("Error fetching categories:", err);
      })
      .finally(() => setCategoriesLoading(false));
  }, []);
  //For image upload
  const handleImageUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(e.target.files || []);

    if (files.length === 0) return;

    setUploadError("");

    const validFiles = files.filter(
      (file) => file.type.startsWith("image/") && file.size <= 5 * 1024 * 1024,
    );

    if (validFiles.length !== files.length) {
      setUploadError("Only image files up to 5MB are allowed.");
    }

    if (validFiles.length === 0) {
      e.target.value = "";
      return;
    }

    try {
      setUploadingImages(true);

      const uploadedUrls = await Promise.all(
        validFiles.map((file) => uploadImage(file)),
      );

      handleChange("imageUrls", [...formData.imageUrls, ...uploadedUrls]);
    } catch (err) {
      console.error("Image upload failed:", err);
    } finally {
      setUploadingImages(false);
      e.target.value = "";
    }
  };

  //Remove image
  const removeImage = (index: number) => {
    handleChange(
      "imageUrls",
      formData.imageUrls.filter((_, i) => i !== index),
    );
  };
  //Create product
  const handleCreateProduct = async () => {
    const validationErrors = validateProductCreationForm(formData);

    if (Object.keys(validationErrors).length > 0) {
      return;
    }

    setIsSaving(true);

    try {
      const data = await productApis.create({
        ...formData,
        attributeValueIds: Array.from(formData.attributeValueIds),
      });
      toast.success("Product created successfully");
    } catch (err) {
      console.error("Error creating product", err);
    } finally {
      setIsSaving(false);
    }
  };

  return (
    <div className="mx-auto max-w-5xl space-y-7 pb-8">
      {/* Header */}

      <div className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-slate-950 via-slate-900 to-emerald-950 px-6 py-8 text-white shadow-xl shadow-slate-900/10 sm:px-9 sm:py-10">
        <div className="absolute -right-12 -top-20 h-64 w-64 rounded-full bg-emerald-400/10 blur-3xl" />
        <div className="relative">
          <div className="mb-4 inline-flex items-center gap-2 rounded-full border border-white/10 bg-white/5 px-3 py-1.5 text-xs font-semibold uppercase tracking-[0.16em] text-emerald-200">
            <PackagePlus className="h-3.5 w-3.5" /> Product catalog
          </div>
          <h1 className="text-3xl font-bold tracking-tight sm:text-4xl">Add a product</h1>
          <p className="mt-2 max-w-xl text-sm leading-6 text-slate-300 sm:text-base">
            Create a polished listing with clear details, beautiful imagery, and accurate inventory.
          </p>
        </div>
      </div>
      {/* Create or edit product section */}
      <section className="space-y-7 overflow-hidden rounded-3xl border border-slate-200/80 bg-white p-6 shadow-lg shadow-slate-900/[0.04] sm:p-8">
        <div>
          <label className="mb-2 block text-sm font-semibold text-slate-700">
            Product Name <span className="text-emerald-700">*</span>
          </label>
          <input
            required
            value={formData.name}
            onChange={(e) => handleChange("name", e.target.value)}
            placeholder="Enter product name"
            className="w-full rounded-xl border border-slate-200 bg-slate-50/70 px-4 py-3 text-sm text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-emerald-500 focus:bg-white focus:ring-4 focus:ring-emerald-500/10"
          />
        </div>

        {/* Input for description */}
        <div>
          <label className="mb-2 block text-sm font-semibold text-slate-700">
            Description <span className="text-emerald-700">*</span>
          </label>
          <textarea
            required
            value={formData.description}
            maxLength={2000}
            rows={4}
            onChange={(e) => handleChange("description", e.target.value)}
            placeholder="Describe your product"
            className="w-full resize-y rounded-xl border border-slate-200 bg-slate-50/70 px-4 py-3 text-sm leading-6 text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-emerald-500 focus:bg-white focus:ring-4 focus:ring-emerald-500/10"
          />
          <p className="text-xs text-slate-400 text-right">
            {formData.description.length}/2000
          </p>
        </div>
        {/* Product Images */}
        <div>
          <label className="mb-3 block text-sm font-semibold text-slate-800">
            Product Images <span className="text-emerald-700">*</span>
          </label>

          <div className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6">
            <input
              type="file"
              accept="image/jpeg,image/png,image/webp"
              multiple
              onChange={handleImageUpload}
              disabled={uploadingImages}
              className="hidden"
              id="product-images"
            />

            <label
              htmlFor="product-images"
              className="group flex cursor-pointer flex-col items-center justify-center rounded-2xl border-2 border-dashed border-slate-200 bg-slate-50/70 px-5 py-8 text-center transition hover:border-emerald-400 hover:bg-emerald-50/50"
            >
              <span className="mb-3 flex h-12 w-12 items-center justify-center rounded-2xl bg-white text-emerald-700 shadow-sm ring-1 ring-slate-200 transition group-hover:scale-105">{uploadingImages ? <Loader2 className="h-5 w-5 animate-spin" /> : <UploadCloud className="h-5 w-5" />}</span>

              <span className="text-sm font-semibold text-slate-800">
                {uploadingImages
                  ? <span className="sr-only">Uploading images</span>
                  : "Click to upload product images"}
              </span>

              <span className="text-xs text-slate-500">
                PNG, JPG or WEBP (Maximum 5MB per image)
              </span>
            </label>
          </div>

          {uploadError && (
            <p className="mt-3 rounded-xl bg-red-50 px-4 py-3 text-sm text-red-700">{uploadError}</p>
          )}

          {/* Image Previews */}
          {formData.imageUrls.length > 0 && (
            <div className="mt-5 grid grid-cols-2 gap-3 sm:grid-cols-4">
              {formData.imageUrls.map((url, index) => (
                <div key={`${url}-${index}`} className="group relative aspect-[4/3] overflow-hidden rounded-xl border border-slate-200 bg-slate-100">
                  <img
                    src={url}
                    alt={`Product ${index + 1}`}
                    className="h-full w-full object-cover transition duration-300 group-hover:scale-105"
                  />

                  <button
                    type="button"
                    onClick={() => removeImage(index)}
                    disabled={uploadingImages}
                    className="absolute right-2 top-2 flex h-8 w-8 items-center justify-center rounded-lg bg-white/95 text-slate-600 shadow-sm transition hover:bg-red-600 hover:text-white disabled:opacity-50"
                    aria-label={`Remove image ${index + 1}`}
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>
        {/* Input for mrp price */}
        <div className="rounded-2xl bg-slate-50/80 p-5 sm:p-6">
          <div className="mb-4">
            <h2 className="font-semibold text-slate-900">Pricing & inventory</h2>
            <p className="mt-1 text-sm text-slate-500">Set the list price, promotion, and available quantity.</p>
          </div>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
          <div>
            <label className="block text-sm font-medium mb-2">
              MRP Price (₹) *
            </label>
            <input
              required
              type="number"
              min="0.01"
              step="0.01"
              value={formData.mrpPrice}
              onChange={(e) => handleChange("mrpPrice", Number(e.target.value))}
              placeholder="0.00"
              className="w-full rounded-xl border border-slate-200 bg-slate-50/70 px-4 py-3 text-sm text-slate-900 outline-none transition focus:border-emerald-500 focus:bg-white focus:ring-4 focus:ring-emerald-500/10"
            />
          </div>

          {/* Input for discount */}
          <div>
            <label className="block text-sm font-medium mb-2">
              Discount (%)
            </label>
            <input
              type="number"
              min="0"
              max="100"
              step="0.01"
              value={formData.discount}
              onChange={(e) => handleChange("discount", Number(e.target.value))}
              className="w-full rounded-xl border border-slate-200 bg-slate-50/70 px-4 py-3 text-sm text-slate-900 outline-none transition focus:border-emerald-500 focus:bg-white focus:ring-4 focus:ring-emerald-500/10"
            />
          </div>

          {/* Input for stock  */}
          <div>
            <label className="block text-sm font-medium mb-2">
              Stock Quantity *
            </label>
            <input
              required
              type="number"
              min="0"
              step="1"
              value={formData.stockQuantity}
              onChange={(e) =>
                handleChange("stockQuantity", Number(e.target.value))
              }
              className="w-full rounded-xl border border-slate-200 bg-slate-50/70 px-4 py-3 text-sm text-slate-900 outline-none transition focus:border-emerald-500 focus:bg-white focus:ring-4 focus:ring-emerald-500/10"
            />
          </div>
        </div>
        </div>

        <div className="rounded-2xl border border-slate-200 p-5 sm:p-6">
          <label className="mb-2 block text-sm font-semibold text-slate-700">Category <span className="text-emerald-700">*</span></label>
          {categoriesLoading ? (
            <div
              className="flex items-center justify-center py-3"
              role="status"
              aria-label="Loading categories"
            >
              <Loader2 className="h-4 w-4 animate-spin" />
            </div>
          ) : (
            <CategoryTreeFilter
              categories={categories}
              selectedIds={
                selectedCategoryId !== null
                  ? new Set([selectedCategoryId])
                  : new Set<number>()
              }
              onChange={(categoryId: number) => {
                setSelectedCategoryId(categoryId);
                handleChange("categoryId", categoryId);
              }}
            />
          )}
        </div>

        <div className="rounded-2xl border border-slate-200 p-5 sm:p-6">
          <h2 className="mb-3 text-sm font-semibold text-slate-800">Product Attributes <span className="text-emerald-700">*</span></h2>
          <p className="text-sm text-slate-500 mb-4">
            Select the applicable values for your product.
          </p>

          {/* Select Attributes */}
          {attributesLoading ? (
            <div
              className="flex justify-center py-3"
              role="status"
              aria-label="Loading attributes"
            >
              <Loader2 className="h-5 w-5 animate-spin text-primary" />
            </div>
          ) : attributes.length === 0 ? (
            <p className="text-sm text-slate-500">
              No attributes available. Ask an admin to create them.
            </p>
          ) : (
            <div className="space-y-4">
              {attributes.map((attribute) => (
                <div key={attribute.id}>
                  <p className="text-sm font-medium mb-2">{attribute.name}</p>

                  <div className="flex flex-wrap gap-2">
                    {Object.entries(attribute.values).map(([id, value]) => {
                      const selected = formData.attributeValueIds.has(
                        Number(id),
                      );

                      return (
                        <button
                          key={id}
                          type="button"
                          onClick={() => toggleAttribute(Number(id))}
                          className={`rounded-xl border px-3 py-2 text-sm font-medium transition ${
                            selected
                              ? "border-emerald-700 bg-emerald-700 text-white shadow-sm"
                              : "border-slate-200 bg-white text-slate-600 hover:border-emerald-300 hover:bg-emerald-50"
                          }`}
                        >
                          {value}
                        </button>
                      );
                    })}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Navigate back to admin products page */}
        <div className="flex flex-col-reverse gap-3 border-t border-slate-100 pt-6 sm:flex-row sm:justify-end">
          <Link
            to="/admin/products"
            className="inline-flex items-center justify-center rounded-xl border border-slate-200 px-5 py-3 text-sm font-semibold text-slate-600 transition hover:bg-slate-50"
          >
            Cancel
          </Link>

          <button
            type="button"
            onClick={handleCreateProduct}
            disabled={saving || uploadingImages}
            className="inline-flex min-w-[180px] items-center justify-center gap-2 rounded-xl bg-emerald-700 px-5 py-3 text-sm font-semibold text-white shadow-lg shadow-emerald-700/15 transition hover:bg-emerald-800 disabled:cursor-not-allowed disabled:opacity-60"
          >
            {saving ? (
              <>
                <Loader2 className="h-4 w-4 animate-spin" />
                <span className="sr-only">Publishing product</span>
              </>
            ) : uploadingImages ? (
              <>
                <Loader2 className="h-4 w-4 animate-spin" />
                <span className="sr-only">Uploading images</span>
              </>
            ) : (
              <><ImagePlus className="h-4 w-4" /> Publish product</>
            )}
          </button>
        </div>
      </section>
    </div>
  );
};

export default AddProduct;
