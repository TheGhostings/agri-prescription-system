import request from './request'
import type { PrescriptionVO } from './consult'

export interface HandoffTicket {
  id: number
  userId: number
  farmerName: string
  traceId: string
  status: string
  reason: string
  crop: string
  disease: string
  symptom: string
  calendarTrace: string
  createTime: string
  messageCount: number
}

export interface HandoffMessage {
  id: number | null
  handoffId: number
  type: string
  senderRole: string
  senderName: string
  content: string
  createTime: string
  prescriptionId: number | null
}

export interface HandoffDetail {
  ticket: HandoffTicket
  messages: HandoffMessage[]
}

export interface HandoffPrescriptionPayload {
  diseaseName: string
  agentName: string
  formulation?: string
  concentration?: string
  dosagePerMu?: string
  applicationWindow?: string
  precautions?: string
  startCondition?: string
}

export const handoffApi = {
  list() {
    return request.get<HandoffTicket[]>('/handoffs')
  },
  detail(id: number) {
    return request.get<HandoffDetail>(`/handoffs/${id}`)
  },
  reply(id: number, content: string) {
    return request.post<HandoffMessage>(`/handoffs/${id}/reply`, { content })
  },
  createPrescription(id: number, data: HandoffPrescriptionPayload) {
    return request.post<PrescriptionVO>(`/handoffs/${id}/prescription`, data)
  }
}
