// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
import http, { type ApiResponse } from './http'

export interface MerchantSubOrderItem {
  name: string
  spec: Record<string, string>
  price: number
  quantity: number
  subtotal: number
  image?: string
  options: { optionId: number; name: string; value: string; priceDelta: number }[]
}

export interface MerchantSubOrder {
  subOrderNo: string
  orderNo: string
  status: string
  goodsAmount: number
  discount: number
  shippingFee: number
  payAmount: number
  createdAt: string
  shippedAt?: string
  carrier?: string
  trackingNo?: string
  receiver?: string
  phone?: string
  address?: string
  isGift: boolean
  giftMessage?: string | null
  giftWrap: boolean
  items: MerchantSubOrderItem[]
}

export async function fetchSubOrders(status?: string): Promise<MerchantSubOrder[]> {
  const { data } = await http.get<ApiResponse<MerchantSubOrder[]>>('/merchant/sub-orders', { params: { status } })
  return data.data
}

export async function shipSubOrder(subOrderNo: string, carrier: string, trackingNo: string): Promise<MerchantSubOrder> {
  const { data } = await http.post<ApiResponse<MerchantSubOrder>>(`/merchant/sub-orders/${subOrderNo}/ship`, { carrier, trackingNo })
  return data.data
}
