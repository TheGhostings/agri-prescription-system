import request from './request'

export interface StatsVO {
  consultationCount: number
  prescriptionCount: number
  blockedCount: number
  pendingCount: number
  appointmentCount: number
  documentCount: number
}

export const statsApi = {
  overview() {
    return request.get<StatsVO>('/stats/overview')
  }
}
