import request from './request'

export interface LoginResult {
  token: string
  username: string
  realName: string
  role: string
  permissions: string[]
}

export const authApi = {
  login(username: string, password: string) {
    return request.post<LoginResult>('/auth/login', { username, password })
  },
  register(username: string, password: string, realName: string) {
    return request.post<LoginResult>('/auth/register', { username, password, realName })
  },
  current() {
    return request.get<LoginResult>('/auth/current')
  }
}
