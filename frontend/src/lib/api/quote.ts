import apiClient from '../api-client'

export type QuoteStatus = 'DRAFT' | 'SENT' | 'ACCEPTED' | 'REJECTED' | 'EXPIRED' | 'CONVERTED'

export interface QuoteItem {
  id?: string
  itemId: string
  itemName?: string
  itemSku?: string
  variantId?: string
  variantName?: string
  quantity: number
  unitPrice: number
  totalPrice?: number
  notes?: string
}

export interface Quote {
  id: string
  quoteNumber: string
  customerName: string
  customerEmail: string
  customerPhone?: string
  eventName?: string
  eventDate?: string
  deliveryDate?: string
  pickupDate?: string
  status: QuoteStatus
  totalAmount: number
  validUntil?: string
  convertedToBookingId?: string
  notes?: string
  items: QuoteItem[]
  createdAt: string
  updatedAt: string
  createdByName?: string
}

export interface CreateQuoteRequest {
  customerName: string
  customerEmail: string
  customerPhone?: string
  eventName?: string
  eventDate?: string
  deliveryDate?: string
  pickupDate?: string
  validUntil?: string
  notes?: string
  items: Array<{
    itemId: string
    quantity: number
    unitPrice?: number
    notes?: string
  }>
}

export const quoteApi = {
  getQuotes: async (page: number = 0, size: number = 20) => {
    const response = await apiClient.get<{ success: boolean; data: any }>('/quotes', {
      params: { page, size, sort: 'createdAt,desc' }
    })
    return response.data
  },

  searchQuotes: async (status?: QuoteStatus, page: number = 0, size: number = 20) => {
    const response = await apiClient.get<{ success: boolean; data: any }>('/quotes/search', {
      params: { status, page, size }
    })
    return response.data
  },

  getQuoteById: async (id: string) => {
    const response = await apiClient.get<{ success: boolean; data: Quote }>(`/quotes/${id}`)
    return response.data
  },

  createQuote: async (data: CreateQuoteRequest) => {
    const response = await apiClient.post<{ success: boolean; data: Quote; message: string }>(
      '/quotes',
      data
    )
    return response.data
  },

  updateQuote: async (id: string, data: Partial<CreateQuoteRequest>) => {
    const response = await apiClient.put<{ success: boolean; data: Quote; message: string }>(
      `/quotes/${id}`,
      data
    )
    return response.data
  },

  updateQuoteStatus: async (id: string, status: QuoteStatus) => {
    const response = await apiClient.patch<{ success: boolean; data: Quote; message: string }>(
      `/quotes/${id}/status`,
      null,
      { params: { status } }
    )
    return response.data
  },

  deleteQuote: async (id: string) => {
    const response = await apiClient.delete<{ success: boolean; message: string }>(
      `/quotes/${id}`
    )
    return response.data
  },

  convertToBooking: async (id: string) => {
    const response = await apiClient.post<{ success: boolean; data: Quote; message: string }>(
      `/quotes/${id}/convert`
    )
    return response.data
  },
}
