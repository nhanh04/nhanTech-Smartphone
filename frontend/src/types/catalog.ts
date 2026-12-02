export type ProductStatus = 'DRAFT' | 'PUBLISHED' | 'DISCONTINUED';
export type VariantStatus = 'ACTIVE' | 'DISCONTINUED';
export type MovementType = 'INBOUND' | 'OUTBOUND' | 'ADJUSTMENT';

export interface BrandDto {
  id: number;
  name: string;
  slug: string;
  description: string | null;
  active: boolean;
}

export interface CategoryDto {
  id: number;
  parentId: number | null;
  name: string;
  slug: string;
  description: string | null;
  active: boolean;
}

export interface ProductImageDto {
  id: number;
  imageUrl: string;
  altText: string | null;
  primary: boolean;
  sortOrder: number;
}

export interface ProductVariantDto {
  id: number;
  productId: number;
  sku: string;
  name: string;
  attributesText: string | null;
  price: number;
  compareAtPrice: number | null;
  status: VariantStatus;
  createdAt: string;
}

export interface ProductSummaryDto {
  id: number;
  name: string;
  slug: string;
  brandId: number;
  brandName: string;
  categoryId: number;
  categoryName: string;
  status: ProductStatus;
  primaryImageUrl: string | null;
  minPrice: number | null;
  variantCount: number;
  updatedAt: string;
}

export interface ProductDetailDto {
  id: number;
  name: string;
  slug: string;
  brandId: number;
  brandName: string;
  categoryId: number;
  categoryName: string;
  shortDescription: string | null;
  description: string | null;
  specsText: string | null;
  status: ProductStatus;
  variants: ProductVariantDto[];
  images: ProductImageDto[];
  createdAt: string;
  updatedAt: string;
}

export interface WarehouseDto {
  id: number;
  code: string;
  name: string;
  address: string | null;
  active: boolean;
}

export interface InventoryItemDto {
  inventoryId: number;
  warehouseId: number;
  warehouseCode: string;
  variantId: number;
  sku: string;
  productName: string;
  variantName: string;
  onHandQuantity: number;
  reservedQuantity: number;
  availableQuantity: number;
  variantStatus: string;
  updatedAt: string;
}

export interface StockMovementDto {
  id: number;
  warehouseId: number;
  variantId: number;
  sku: string;
  movementType: string;
  quantityDelta: number;
  beforeOnHand: number;
  afterOnHand: number;
  reason: string;
  actorUserId: number | null;
  actorEmail: string | null;
  createdAt: string;
}
