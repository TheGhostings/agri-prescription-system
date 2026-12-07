import request from './request'
import type { PrescriptionVO } from './consult'

export const prescriptionApi = {
  mine() {
    return request.get<PrescriptionVO[]>('/prescriptions/mine')
  },
  detail(id: number) {
    return request.get<PrescriptionVO>(`/prescriptions/${id}`)
  },
  review(id: number, status: string, reviewerNote: string) {
    return request.post<PrescriptionVO>(`/prescriptions/${id}/review`, { status, reviewerNote })
  }
}
