// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
import http, { type ApiResponse } from './http'

export type SaleMode = 'IN_STOCK' | 'PREORDER' | 'CUSTOM'

export interface MerchantProduct {
  id: number
  name: string
  subtitle?: string
  categoryId: number
  categoryName?: string
  status: 'ON' | 'OFF'
  mainImage?: string
  priceMin: number
  priceMax: number
  stock: number
  salesCount: number
  saleMode: SaleMode
  leadDays?: number
  /** 定金比例，基点：3000 = 30% */
  depositRate: number
  skus: { id: number; price: number; stock: number; spec: string }[]
}

export interface ProductPayload {
  name: string
  subtitle?: string
  description?: string
  categoryId: number
  price: number
  stock: number
  mainImage?: string
  saleMode?: SaleMode
  leadDays?: number
  /** 定金比例，基点：3000 = 30% */
  depositRate?: number
}

export async function fetchProducts(status?: string): Promise<MerchantProduct[]> {
  const { data } = await http.get<ApiResponse<MerchantProduct[]>>('/merchant/products', { params: { status } })
  return data.data
}

export async function createProduct(payload: ProductPayload): Promise<MerchantProduct> {
  const { data } = await http.post<ApiResponse<MerchantProduct>>('/merchant/products', payload)
  return data.data
}

export async function updateProduct(id: number, payload: ProductPayload): Promise<MerchantProduct> {
  const { data } = await http.put<ApiResponse<MerchantProduct>>(`/merchant/products/${id}`, payload)
  return data.data
}

export async function setProductStatus(id: number, status: 'ON' | 'OFF'): Promise<MerchantProduct> {
  const { data } = await http.post<ApiResponse<MerchantProduct>>(`/merchant/products/${id}/status`, { status })
  return data.data
}

export async function uploadImage(file: File): Promise<string> {
  const form = new FormData()
  form.append('file', file)
  const { data } = await http.post<ApiResponse<{ key: string }>>('/merchant/uploads/image', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
  return data.data.key
}

export interface ProductOption {
  id?: number
  name: string
  type: 'TEXT' | 'ENUM'
  required: boolean
  maxLength?: number | null
  choices: string[]
  priceDelta: number
  sort: number
}

export interface ProductOptionPayload {
  name: string
  type: 'TEXT' | 'ENUM'
  required: boolean
  maxLength?: number
  choices?: string[]
  priceDelta: number
  sort: number
}

export async function fetchProductOptions(productId: number): Promise<ProductOption[]> {
  const { data } = await http.get<ApiResponse<ProductOption[]>>(`/merchant/products/${productId}/options`)
  return data.data
}

export async function replaceProductOptions(
  productId: number,
  options: ProductOptionPayload[],
): Promise<ProductOption[]> {
  const { data } = await http.put<ApiResponse<ProductOption[]>>(
    `/merchant/products/${productId}/options`,
    options,
  )
  return data.data
}
