// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
import http, { type ApiResponse } from './http'

export type AfterSaleType = 'REFUND_ONLY' | 'RETURN_REFUND'
export type AfterSaleStatus =
  | 'APPLIED'
  | 'APPROVED'
  | 'REJECTED'
  | 'RETURNING'
  | 'RECEIVED'
  | 'INSPECTED'
  | 'REFUNDED'
  | 'CLOSED'
  | 'ESCALATED'

export interface AfterSaleLog {
  fromStatus?: string
  toStatus: string
  operatorType: string
  note?: string
  at: string
}

export interface AfterSaleItem {
  name: string
  spec: Record<string, string>
  price: number
  quantity: number
  subtotal: number
  flawAck: boolean
  options: { optionId: number; name: string; value: string; priceDelta: number }[]
}

export interface AfterSale {
  asNo: string
  orderNo: string
  subOrderNo: string
  merchantId: number
  shopName?: string
  customerName?: string
  type: AfterSaleType
  reasonCode: string
  description?: string
  evidence: string[]
  status: AfterSaleStatus
  refundAmount: number
  refundNo?: string
  returnCarrier?: string
  returnTrackingNo?: string
  returnShippedAt?: string
  returnDueAt?: string
  receivedAt?: string
  inspectDueAt?: string
  inspectResult?: 'GOOD' | 'DEFECTIVE'
  inspectNote?: string
  inspectImages: string[]
  responsibility?: 'MERCHANT' | 'LOGISTICS' | 'CUSTOMER'
  verdictNote?: string
  rejectReason?: string
  reapplyCount: number
  createdAt: string
  completedAt?: string
  items?: AfterSaleItem[]
  logs?: AfterSaleLog[]
}

export interface ApplyAfterSalePayload {
  type: AfterSaleType
  reasonCode: string
  description?: string
  evidence?: string[]
}

export const REASON_LABELS: Record<string, string> = {
  QUALITY: '质量问题',
  NOT_AS_DESCRIBED: '与描述不符',
  DAMAGED: '运输破损',
  WRONG_ITEM: '发错商品',
  NO_LONGER_NEEDED: '不想要了',
  OTHER: '其他',
}

export const AFTER_SALE_STATUS_LABELS: Record<string, string> = {
  APPLIED: '待商家处理',
  APPROVED: '商家已同意',
  REJECTED: '已驳回',
  RETURNING: '待寄回',
  RECEIVED: '商家已收货',
  INSPECTED: '已质检',
  REFUNDED: '已退款',
  CLOSED: '已关闭',
  ESCALATED: '平台介入',
}

export async function applyAfterSale(
  orderNo: string,
  subOrderNo: string,
  payload: ApplyAfterSalePayload,
): Promise<AfterSale> {
  const { data } = await http.post<ApiResponse<AfterSale>>(
    `/orders/${encodeURIComponent(orderNo)}/sub-orders/${encodeURIComponent(subOrderNo)}/after-sales`,
    payload,
  )
  return data.data
}

export async function fetchMyAfterSales(): Promise<AfterSale[]> {
  const { data } = await http.get<ApiResponse<AfterSale[]>>('/me/after-sales')
  return data.data
}

export async function fetchMyAfterSale(asNo: string): Promise<AfterSale> {
  const { data } = await http.get<ApiResponse<AfterSale>>(`/me/after-sales/${asNo}`)
  return data.data
}

export async function reapplyAfterSale(asNo: string, payload: ApplyAfterSalePayload): Promise<AfterSale> {
  const { data } = await http.post<ApiResponse<AfterSale>>(`/me/after-sales/${asNo}/reapply`, payload)
  return data.data
}

export async function fetchMerchantAfterSales(status?: string): Promise<AfterSale[]> {
  const { data } = await http.get<ApiResponse<AfterSale[]>>('/merchant/after-sales', { params: { status } })
  return data.data
}

export async function fetchMerchantAfterSale(asNo: string): Promise<AfterSale> {
  const { data } = await http.get<ApiResponse<AfterSale>>(`/merchant/after-sales/${asNo}`)
  return data.data
}

export async function reviewAfterSale(
  asNo: string,
  approve: boolean,
  reason?: string,
): Promise<AfterSale> {
  const { data } = await http.post<ApiResponse<AfterSale>>(`/merchant/after-sales/${asNo}/review`, {
    approve,
    reason,
  })
  return data.data
}

export async function submitReturn(
  asNo: string,
  carrier: string,
  trackingNo: string,
): Promise<AfterSale> {
  const { data } = await http.post<ApiResponse<AfterSale>>(`/me/after-sales/${asNo}/return`, {
    carrier,
    trackingNo,
  })
  return data.data
}

export async function markAfterSaleReceived(asNo: string): Promise<AfterSale> {
  const { data } = await http.post<ApiResponse<AfterSale>>(`/merchant/after-sales/${asNo}/received`)
  return data.data
}

export async function inspectAfterSale(
  asNo: string,
  result: 'GOOD' | 'DEFECTIVE',
  note?: string,
  images?: string[],
): Promise<AfterSale> {
  const { data } = await http.post<ApiResponse<AfterSale>>(`/merchant/after-sales/${asNo}/inspect`, {
    result,
    note,
    images,
  })
  return data.data
}

export async function fetchAdminAfterSales(status?: string): Promise<AfterSale[]> {
  const { data } = await http.get<ApiResponse<AfterSale[]>>('/admin/after-sales', { params: { status } })
  return data.data
}

export async function verdictAfterSale(
  asNo: string,
  decision: 'APPROVE' | 'REJECT',
  responsibility: 'MERCHANT' | 'LOGISTICS' | 'CUSTOMER',
  note: string,
): Promise<AfterSale> {
  const { data } = await http.put<ApiResponse<AfterSale>>(`/admin/after-sales/${asNo}/verdict`, {
    decision,
    responsibility,
    note,
  })
  return data.data
}

export async function uploadEvidence(file: File): Promise<string> {
  const form = new FormData()
  form.append('file', file)
  const { data } = await http.post<ApiResponse<{ key: string }>>('/uploads/image', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
  return data.data.key
}
