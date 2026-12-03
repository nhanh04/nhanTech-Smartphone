export type OrderStatus =
  | 'PENDING'
  | 'CONFIRMED'
  | 'PROCESSING'
  | 'SHIPPED'
  | 'DELIVERED'
  | 'DELIVERY_FAILED'
  | 'COMPLETED'
  | 'CANCELLED'
  | 'RETURN_REQUESTED'
  | 'RETURNED'
  | 'REFUNDED';

export type PaymentStatus =
  | 'UNPAID'
  | 'PENDING'
  | 'PAID'
  | 'FAILED'
  | 'CANCELLED'
  | 'REFUND_REQUIRED'
  | 'REFUNDED';

export type PaymentMethod = 'COD' | 'VNPAY';
export type ShippingMethod = 'STANDARD' | 'EXPRESS';

export interface OrderItemDto {
  id: number;
  productId: number;
  variantId: number;
  productName: string;
  variantName: string;
  sku: string;
  unitPrice: number;
  quantity: number;
  lineTotal: number;
}

export interface OrderStatusHistoryDto {
  id: number;
  fromStatus: OrderStatus | null;
  toStatus: OrderStatus;
  note: string | null;
  actorEmail: string | null;
  createdAt: string;
}

export interface ShippingAddressSnapshot {
  recipientName: string;
  phone: string;
  province: string;
  district: string;
  ward: string;
  streetLine: string;
}

export interface OrderSummaryDto {
  id: number;
  orderCode: string;
  status: OrderStatus;
  paymentMethod: PaymentMethod;
  paymentStatus: PaymentStatus;
  shippingMethod: ShippingMethod;
  totalAmount: number;
  itemCount: number;
  reservationExpiresAt: string | null;
  createdAt: string;
  recipientName?: string;
  trackingCode?: string | null;
}

export interface OrderDetailDto {
  id: number;
  orderCode: string;
  userId: number;
  status: OrderStatus;
  paymentMethod: PaymentMethod;
  paymentStatus: PaymentStatus;
  shippingMethod: ShippingMethod;
  subtotalAmount: number;
  shippingFee: number;
  totalAmount: number;
  shippingAddress: ShippingAddressSnapshot;
  customerNote: string | null;
  cancelReason: string | null;
  trackingCode: string | null;
  carrierName: string | null;
  reservationExpiresAt: string | null;
  items: OrderItemDto[];
  histories: OrderStatusHistoryDto[];
  createdAt: string;
  updatedAt: string;
}

export interface VnpayPaymentCreatedResponse {
  paymentId: number;
  orderId: number;
  orderCode: string;
  vnpTxnRef: string;
  amount: number;
  paymentUrl: string;
  devSimulatorEnabled: boolean;
}

export interface PaymentDto {
  id: number;
  orderId: number;
  orderCode: string;
  paymentMethod: PaymentMethod;
  amount: number;
  status: PaymentStatus;
  vnpTxnRef: string | null;
  vnpTransactionNo: string | null;
  vnpResponseCode: string | null;
  paidAt: string | null;
  createdAt: string;
}
