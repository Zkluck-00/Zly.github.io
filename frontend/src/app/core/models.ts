export interface UserView { id: number; name: string; email: string; role: 'ADMIN' | 'SELLER' | 'WAREHOUSE'; enabled: boolean; createdAt: string; }
export interface Product { id: number; sku: string; name: string; category: string; description: string; price: number; stock: number; active: boolean; createdAt: string; brand?: string | null; unit?: string; costPrice?: number | null; minimumStock?: number; barcode?: string | null; supplierName?: string | null; wholesalePrice?:number|null; wholesaleMinQty?:number|null; }
export interface SaleItem { id?:number; discount?:number; unit?:string|null; productId: number; productName: string; quantity: number; unitPrice: number; subtotal: number; }
export type PaymentMethod = 'CASH' | 'CARD' | 'YAPE' | 'PLIN' | 'BANK_TRANSFER' | 'OTHER';
export interface SalePayment { paymentMethod: PaymentMethod; amount: number; }
export type CustomerDocumentType = 'DNI' | 'RUC';
export interface Sale { id: number; soldAt: string; customerName: string | null; customerDocumentType: CustomerDocumentType | null; customerDocumentNumber: string | null; paymentMethod: PaymentMethod; paymentConfirmed: boolean; sellerName: string; sellerEmail: string; total: number; items: SaleItem[]; payments: SalePayment[]; refundedTotal?:number; cashReceived?:number|null; cashChange?:number|null; cashSessionId?:number|null; quoteId?:number|null; }
export interface Dashboard { products: number; lowStock: number; sales: number; revenue: number; salesToday:number; revenueToday:number; salesThisMonth:number; revenueThisMonth:number; averageTicketToday:number; }
export interface ApiFailure { message?: string; fields?: Record<string, string>; }
