export interface UserView { id: number; name: string; email: string; role: 'ADMIN' | 'SELLER'; enabled: boolean; createdAt: string; }
export interface Product { id: number; sku: string; name: string; category: string; description: string; price: number; stock: number; active: boolean; createdAt: string; }
export interface SaleItem { productId: number; productName: string; quantity: number; unitPrice: number; subtotal: number; }
export interface Sale { id: number; soldAt: string; customerName: string | null; sellerName: string; sellerEmail: string; total: number; items: SaleItem[]; }
export interface Dashboard { products: number; lowStock: number; sales: number; revenue: number; }
export interface ApiFailure { message?: string; fields?: Record<string, string>; }
