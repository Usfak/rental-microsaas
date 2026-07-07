'use client'

import { useState } from 'react'
import { availabilityApi, type AvailabilityResponse, type ItemQuantityRequest } from '@/lib/api/availability'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'

export default function AvailabilityCheckPage() {
  const [itemId, setItemId] = useState('')
  const [quantity, setQuantity] = useState(1)
  const [startDate, setStartDate] = useState('')
  const [endDate, setEndDate] = useState('')
  const [result, setResult] = useState<AvailabilityResponse | null>(null)
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState('')

  const handleCheck = async () => {
    if (!itemId || !startDate || !endDate) {
      setError('Please fill in all fields')
      return
    }

    try {
      setIsLoading(true)
      setError('')
      setResult(null)

      const items: ItemQuantityRequest[] = [
        {
          itemId,
          quantity,
        },
      ]

      const response = await availabilityApi.checkAvailability({
        items,
        startDate,
        endDate,
      })

      setResult(response.data)
    } catch (err: any) {
      setError(err.response?.data?.error?.message || 'Failed to check availability')
    } finally {
      setIsLoading(false)
    }
  }

  return (
    <div className="container mx-auto px-4 py-8 max-w-3xl">
      <div className="mb-6">
        <h1 className="text-3xl font-bold">Availability Checker</h1>
        <p className="text-muted-foreground">
          Check if items are available for a date range
        </p>
      </div>

      <Card className="mb-6">
        <CardHeader>
          <CardTitle>Check Availability</CardTitle>
          <CardDescription>
            Enter item details and date range
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          {error && (
            <div className="p-3 text-sm text-red-600 bg-red-50 border border-red-200 rounded-md">
              {error}
            </div>
          )}

          <div className="space-y-2">
            <Label htmlFor="itemId">Item ID (UUID)</Label>
            <Input
              id="itemId"
              value={itemId}
              onChange={(e) => setItemId(e.target.value)}
              placeholder="e.g., 123e4567-e89b-12d3-a456-426614174000"
            />
            <p className="text-xs text-muted-foreground">
              Get item ID from the inventory list
            </p>
          </div>

          <div className="space-y-2">
            <Label htmlFor="quantity">Quantity</Label>
            <Input
              id="quantity"
              type="number"
              min="1"
              value={quantity}
              onChange={(e) => setQuantity(parseInt(e.target.value))}
            />
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-2">
              <Label htmlFor="startDate">Start Date</Label>
              <Input
                id="startDate"
                type="date"
                value={startDate}
                onChange={(e) => setStartDate(e.target.value)}
              />
            </div>

            <div className="space-y-2">
              <Label htmlFor="endDate">End Date</Label>
              <Input
                id="endDate"
                type="date"
                value={endDate}
                onChange={(e) => setEndDate(e.target.value)}
              />
            </div>
          </div>

          <Button onClick={handleCheck} disabled={isLoading} className="w-full">
            {isLoading ? 'Checking...' : 'Check Availability'}
          </Button>
        </CardContent>
      </Card>

      {/* Results */}
      {result && (
        <Card>
          <CardHeader>
            <CardTitle>
              {result.available ? (
                <span className="text-green-600">✅ Available</span>
              ) : (
                <span className="text-red-600">❌ Not Available</span>
              )}
            </CardTitle>
            <CardDescription>{result.message}</CardDescription>
          </CardHeader>
          <CardContent>
            {result.items.map((item) => (
              <div key={item.itemId} className="border rounded-lg p-4 space-y-2">
                <h3 className="font-semibold">{item.itemName}</h3>
                {item.itemSku && <p className="text-sm text-muted-foreground">SKU: {item.itemSku}</p>}
                
                <div className="grid grid-cols-2 gap-2 text-sm">
                  <div>
                    <span className="text-muted-foreground">Requested:</span>{' '}
                    <span className="font-medium">{item.requestedQuantity}</span>
                  </div>
                  <div>
                    <span className="text-muted-foreground">Available:</span>{' '}
                    <span className={`font-medium ${item.isAvailable ? 'text-green-600' : 'text-red-600'}`}>
                      {item.availableQuantity}
                    </span>
                  </div>
                  <div>
                    <span className="text-muted-foreground">Total:</span>{' '}
                    <span className="font-medium">{item.totalQuantity}</span>
                  </div>
                  <div>
                    <span className="text-muted-foreground">Locked:</span>{' '}
                    <span className="font-medium">{item.lockedQuantity}</span>
                  </div>
                </div>

                {/* Conflicts */}
                {item.conflicts && item.conflicts.length > 0 && (
                  <div className="mt-4">
                    <h4 className="font-semibold text-sm mb-2">Conflicts:</h4>
                    <div className="space-y-2">
                      {item.conflicts.map((conflict, idx) => (
                        <div key={idx} className="bg-red-50 border border-red-200 rounded p-3 text-sm">
                          <div className="font-medium">
                            {conflict.customerName || 'Unknown Customer'}
                          </div>
                          <div className="text-muted-foreground">
                            {conflict.bookingNumber || conflict.quoteNumber} - {conflict.status}
                          </div>
                          <div className="text-muted-foreground">
                            {conflict.startDate} to {conflict.endDate}
                          </div>
                          <div className="text-muted-foreground">
                            Locked: {conflict.lockedQuantity} units
                          </div>
                        </div>
                      ))}
                    </div>
                  </div>
                )}
              </div>
            ))}
          </CardContent>
        </Card>
      )}
    </div>
  )
}
