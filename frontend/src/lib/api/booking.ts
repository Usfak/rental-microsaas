import apiClient from '../api-client'

export type BookingStatus = 'CONFIRMED' | 'IN_PREPARATION' | 'OUT_FOR_DELIVERY' | 'DELIVERED' | 'IN_USE' | 'PICKED_UP' | 'COMPLETED' | 'CANCELED'

export interface BookingItem {
  id: string
  itemId: string
  itemName: string
  itemSku?: string
  variantId?: string
  variantName?: string
  quantity: number
  unitPrice: number
  totalPrice: number
  notes?: string
}

export interface Booking {
  id: string
  bookingNumber: string
  customerName: string
  customerEmail: string
  customerPhone?: string
  eventName?: string
  eventDate?: string
  deliveryDate?: string
  pickupDate?: string
  status: BookingStatus
  totalAmount: number
  paidAmount?: number
  notes?: string
  items: BookingItem[]
  createdAt: string
  updatedAt: string
  createdByName?: string
}

export const bookingApi = {
  getBookings: async (page: number = 0, size: number = 20) => {
    const response = await apiClient.get<{ success: boolean; data: any }>('/bookings', {
      params: { page, size, sort: 'createdAt,desc' }
    })
    return response.data
  },

  searchBookings: async (status?: BookingStatus, page: number = 0, size: number = 20) => {
    const response = await apiClient.get<{ success: boolean; data: any }>('/bookings/search', {
      params: { status, page, size }
    })
    return response.data
  },

  getBookingById: async (id: string) => {
    const response = await apiClient.get<{ success: boolean; data: Booking }>(`/bookings/${id}`)
    return response.data
  },

  updateBookingStatus: async (id: string, status: BookingStatus) => {
    const response = await apiClient.patch<{ success: boolean; data: Booking; message: string }>(
      `/bookings/${id}/status`,
      null,
      { params: { status } }
    )
    return response.data
  },
}
