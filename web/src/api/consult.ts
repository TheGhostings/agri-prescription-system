import request from './request'

export interface ConsultRequest {
  cropName: string
  diseaseGuess?: string
  symptomText?: string
  imageUrls?: string[]
  leafRate?: number
  diseaseIndex?: number
  inputType?: string
  leafLevel?: string
  severityLevel?: string
}

export interface KnowledgeHit {
  docNo: string
  title: string
  quote: string
  score: number
  degraded: boolean
  sourceText?: string
  keyThreshold?: string
}

export interface PrescriptionVO {
  id: number
  diseaseName: string
  startCondition: string
  agentName: string
  formulation: string
  concentration: string
  dosagePerMu: string
  applicationWindow: string
  precautions: string
  ragRefs: string[]
  status: string
  reviewerNote?: string
  createTime: string
}

export interface HandoffVO {
  handoffId: number
  traceId: string
  status: string
  reason: string
  calendarTrace: string
}

export interface ConsultResponse {
  traceId: string
  status: string
  reason?: string
  prescription?: PrescriptionVO
  references: KnowledgeHit[]
  degraded: boolean
  degradeReason?: string
  aiExplanation?: string
  hint: string
  handoff?: HandoffVO
}

export const consultApi = {
  consult(data: ConsultRequest) {
    return request.post<ConsultResponse>('/consult', data)
  }
}
