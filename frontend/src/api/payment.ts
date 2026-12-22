// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
import http, { type ApiResponse } from './http'

export interface PaymentView {
  paymentNo: string
  orderNo: string
  amount: number
  /** FULL 一次付清 / DEPOSIT 定金 / BALANCE 尾款 */
  purpose: 'FULL' | 'DEPOSIT' | 'BALANCE'
  status: 'PENDING' | 'SUCCESS' | 'FAILED' | 'CLOSED' | 'REFUNDED'
  payUrl: string
  expireAt: string
  paidAt?: string
}

export async function createPayment(orderNo: string): Promise<PaymentView> {
  const { data } = await http.post<ApiResponse<PaymentView>>('/payments', { orderNo })
  return data.data
}

export async function fetchPayment(paymentNo: string): Promise<PaymentView> {
  const { data } = await http.get<ApiResponse<PaymentView>>(`/payments/${paymentNo}`)
  return data.data
}

export async function completeMockPayment(paymentNo: string, success: boolean): Promise<PaymentView> {
  const { data } = await http.post<ApiResponse<PaymentView>>('/payments/mock/complete', { paymentNo, success })
  return data.data
}
