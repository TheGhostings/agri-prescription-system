import request from './request'

export interface WeatherVO {
  crop: string
  disease: string
  window: string
  advice: string
  degraded: boolean
  degradeReason?: string
}

export interface ImageUploadVO {
  url: string
  filename: string
  size: number
}

export interface AppointmentVO {
  id: number
  expertName: string
  appointmentTime: string
  topic: string
  calendarTrace: string
  status: string
  degraded: boolean
  degradeReason?: string
}

export const toolApi = {
  weather(crop?: string, disease?: string) {
    return request.get<WeatherVO>('/tools/weather', { params: { crop, disease } })
  },
  appointments() {
    return request.get<AppointmentVO[]>('/tools/appointments')
  },
  createAppointment(data: { expertName: string; appointmentTime: string; topic: string }) {
    return request.post<AppointmentVO>('/tools/appointments', data)
  },
  uploadImage(file: File) {
    const formData = new FormData()
    formData.append('file', file)
    return request.post<ImageUploadVO>('/tools/images', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }
}
