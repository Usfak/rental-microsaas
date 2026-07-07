import apiClient from '../api-client'

export interface ItemQuantityRequest {
  itemId: string
  variantId?: string
  quantity: number
}

export interface AvailabilityConflict {
  bookingId?: string
  bookingNumber?: string
  quoteId?: string
  quoteNumber?: string
  customerName?: string
  startDate: string
  endDate: string
  lockedQuantity: number
  status?: string
}

export interface ItemAvailability {
  itemId: string
  itemName: string
  itemSku?: string
  variantId?: string
  variantName?: string
  requestedQuantity: number
  availableQuantity: number
  totalQuantity: number
  lockedQuantity: number
  isAvailable: boolean
  conflicts: AvailabilityConflict[]
}

export interface AvailabilityResponse {
  available: boolean
  items: ItemAvailability[]
  message?: string
}

export interface AvailabilityRequest {
  items: ItemQuantityRequest[]
  startDate: string  // YYYY-MM-DD
  endDate: string    // YYYY-MM-DD
  excludeBookingId?: string
}

export const availabilityApi = {
  checkAvailability: async (request: AvailabilityRequest) => {
    const response = await apiClient.post<{ success: boolean; data: AvailabilityResponse }>(
      '/availability/check',
      request
    )
    return response.data
  },
}
