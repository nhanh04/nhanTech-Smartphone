import type { ProductImageDto } from './catalog';

export interface StorefrontProductSummary {
  id: number;
  name: string;
  slug: string;
  brandId: number;
  brandName: string;
  brandSlug: string;
  categoryId: number;
  categoryName: string;
  categorySlug: string;
  shortDescription: string | null;
  primaryImageUrl: string | null;
  minPrice: number | null;
  compareAtPrice: number | null;
  totalAvailableStock: number;
  inStock: boolean;
}

export interface StorefrontVariant {
  id: number;
  sku: string;
  name: string;
  attributesText: string | null;
  price: number;
  compareAtPrice: number | null;
  availableQuantity: number;
  inStock: boolean;
}

export interface StorefrontProductDetail {
  id: number;
  name: string;
  slug: string;
  brandId: number;
  brandName: string;
  brandSlug: string;
  categoryId: number;
  categoryName: string;
  categorySlug: string;
  shortDescription: string | null;
  description: string | null;
  specsText: string | null;
  images: ProductImageDto[];
  variants: StorefrontVariant[];
  totalAvailableStock: number;
}

export interface CartItem {
  id: number;
  variantId: number;
  productId: number | null;
  productName: string;
  productSlug: string;
  variantName: string;
  sku: string;
  primaryImageUrl: string | null;
  unitPrice: number;
  quantity: number;
  lineTotal: number;
  availableQuantity: number;
  purchasable: boolean;
  unavailableReason: string | null;
}

export interface CartDto {
  cartId: number;
  items: CartItem[];
  totalQuantity: number;
  estimatedSubtotal: number;
  hasUnavailableItems: boolean;
  pricingNote: string;
}

export interface AddressDto {
  id: number;
  recipientName: string;
  phone: string;
  province: string;
  district: string;
  ward: string;
  streetLine: string;
  defaultAddress: boolean;
  latitude: number | null;
  longitude: number | null;
  locationSource: string;
  createdAt: string;
}

export interface SaveAddressPayload {
  recipientName: string;
  phone: string;
  province: string;
  district: string;
  ward: string;
  streetLine: string;
  defaultAddress: boolean;
  latitude: number | null;
  longitude: number | null;
  locationSource: 'MANUAL' | 'GPS';
}
