import apiClient from '../api-client'

// Auth API functions
export interface RegisterData {
  organizationName: string
  firstName: string
  lastName: string
  email: string
  password: string
  phone?: string
}

export interface LoginData {
  email: string
  password: string
}

export interface User {
  id: string
  firstName: string
  lastName: string
  email: string
  phone?: string
  role: string
}

export interface Organization {
  id: string
  name: string
  slug: string
  trialEndsAt: string
}

export interface AuthResponse {
  user: User
  organization: Organization
  accessToken: string
  refreshToken: string
  expiresIn: number
}

export const authApi = {
  register: async (data: RegisterData) => {
    const response = await apiClient.post<{ success: boolean; data: AuthResponse; message: string }>(
      '/auth/register',
      data
    )
    return response.data
  },

  login: async (data: LoginData) => {
    const response = await apiClient.post<{ success: boolean; data: AuthResponse; message: string }>(
      '/auth/login',
      data
    )
    return response.data
  },

  logout: async () => {
    const response = await apiClient.post('/auth/logout')
    return response.data
  },

  getCurrentUser: async () => {
    const response = await apiClient.get<{ success: boolean; data: User }>('/auth/me')
    return response.data
  },

  refreshToken: async (refreshToken: string) => {
    const response = await apiClient.post<{ success: boolean; data: AuthResponse }>(
      '/auth/refresh',
      { refreshToken }
    )
    return response.data
  },
}