// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
import http, { type ApiResponse } from './http'

export interface AdminUser {
  id: number
  email: string
  phone?: string
  nickname: string
  status: string
  roles: string[]
  lastLoginAt?: string
  createdAt: string
}

export const ROLE_LABELS: Record<string, string> = {
  CUSTOMER: '顾客', MERCHANT: '商家', SUPPORT: '客服', OPERATOR: '运营', ADMIN: '管理员',
}

export async function fetchAdminUsers(params: { keyword?: string; status?: string }): Promise<AdminUser[]> {
  const { data } = await http.get<ApiResponse<AdminUser[]>>('/admin/users', { params })
  return data.data
}

export async function disableUser(id: number, reason: string): Promise<AdminUser> {
  const { data } = await http.post<ApiResponse<AdminUser>>(`/admin/users/${id}/disable`, { reason })
  return data.data
}

export async function enableUser(id: number): Promise<AdminUser> {
  const { data } = await http.post<ApiResponse<AdminUser>>(`/admin/users/${id}/enable`)
  return data.data
}

export async function assignRoles(id: number, roles: string[]): Promise<AdminUser> {
  const { data } = await http.post<ApiResponse<AdminUser>>(`/admin/users/${id}/roles`, { roles })
  return data.data
}

export interface AdminUserActivity {
  userId: number
  views: { productId: number; productName: string; viewedAt: string }[]
  purchases: { orderNo: string; status: string; payAmount: number; createdAt: string; paidAt?: string }[]
}

/** 平台端顾客详情：最近浏览日志 + 购买（订单）记录。 */
export async function fetchAdminUserActivity(id: number): Promise<AdminUserActivity> {
  const { data } = await http.get<ApiResponse<AdminUserActivity>>(`/admin/users/${id}/activity`)
  return data.data
}
