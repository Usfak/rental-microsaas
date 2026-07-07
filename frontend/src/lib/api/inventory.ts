import apiClient from '../api-client'

export interface Category {
  id: string
  name: string
  description?: string
  parentCategoryId?: string
  sortOrder?: number
  isActive: boolean
  createdAt: string
  updatedAt: string
  itemCount?: number
}

export interface ItemVariant {
  id?: string
  variantName: string
  variantType?: string
  sku?: string
  quantity: number
  priceAdjustment?: number
}

export interface Item {
  id: string
  categoryId?: string
  categoryName?: string
  name: string
  description?: string
  sku?: string
  totalQuantity: number
  availableQuantity: number
  damagedQuantity: number
  lostQuantity: number
  underRepairQuantity: number
  unitPrice?: number
  replacementCost?: number
  isActive: boolean
  imageUrl?: string
  notes?: string
  variants: ItemVariant[]
  createdAt: string
  updatedAt: string
  createdByName?: string
  updatedByName?: string
}

export interface InventoryTransaction {
  id: string
  itemId: string
  itemName: string
  itemSku?: string
  transactionType: 'ADDED' | 'REMOVED' | 'DAMAGED' | 'LOST' | 'REPAIRED' | 'ADJUSTED'
  quantity: number
  previousQuantity?: number
  newQuantity?: number
  reason?: string
  referenceType?: string
  referenceId?: string
  createdAt: string
  createdByName?: string
}

export const inventoryApi = {
  // Categories
  getCategories: async () => {
    const response = await apiClient.get<{ success: boolean; data: Category[] }>('/inventory/categories')
    return response.data
  },

  getCategoryById: async (id: string) => {
    const response = await apiClient.get<{ success: boolean; data: Category }>(`/inventory/categories/${id}`)
    return response.data
  },

  createCategory: async (data: Partial<Category>) => {
    const response = await apiClient.post<{ success: boolean; data: Category }>('/inventory/categories', data)
    return response.data
  },

  updateCategory: async (id: string, data: Partial<Category>) => {
    const response = await apiClient.put<{ success: boolean; data: Category }>(`/inventory/categories/${id}`, data)
    return response.data
  },

  deleteCategory: async (id: string) => {
    const response = await apiClient.delete(`/inventory/categories/${id}`)
    return response.data
  },

  // Items
  getItems: async (page: number = 0, size: number = 20) => {
    const response = await apiClient.get<{ success: boolean; data: any }>('/inventory/items', {
      params: { page, size }
    })
    return response.data
  },

  searchItems: async (categoryId?: string, search?: string, isActive?: boolean, page: number = 0, size: number = 20) => {
    const response = await apiClient.get<{ success: boolean; data: any }>('/inventory/items/search', {
      params: { categoryId, search, isActive, page, size }
    })
    return response.data
  },

  getItemById: async (id: string) => {
    const response = await apiClient.get<{ success: boolean; data: Item }>(`/inventory/items/${id}`)
    return response.data
  },

  createItem: async (data: Partial<Item>) => {
    const response = await apiClient.post<{ success: boolean; data: Item }>('/inventory/items', data)
    return response.data
  },

  updateItem: async (id: string, data: Partial<Item>) => {
    const response = await apiClient.put<{ success: boolean; data: Item }>(`/inventory/items/${id}`, data)
    return response.data
  },

  deleteItem: async (id: string) => {
    const response = await apiClient.delete(`/inventory/items/${id}`)
    return response.data
  },

  // Transactions
  getTransactions: async (page: number = 0, size: number = 20) => {
    const response = await apiClient.get<{ success: boolean; data: any }>('/inventory/transactions', {
      params: { page, size }
    })
    return response.data
  },

  getItemTransactions: async (itemId: string, page: number = 0, size: number = 20) => {
    const response = await apiClient.get<{ success: boolean; data: any }>(`/inventory/transactions/item/${itemId}`, {
      params: { page, size }
    })
    return response.data
  },
}
