import request from './request'

export interface StatsVO {
  consultationCount: number
  prescriptionCount: number
  blockedCount: number
  pendingCount: number
  appointmentCount: number
  documentCount: number
  handoffCount: number
}

export const statsApi = {
  overview() {
    return request.get<StatsVO>('/stats/overview')
  },
  async exportCsv() {
    const blob = await request.get<Blob>('/stats/export', { responseType: 'blob' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = 'prescriptions.csv'
    link.click()
    URL.revokeObjectURL(url)
  }
}
