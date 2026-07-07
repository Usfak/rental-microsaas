'use client'

import { useState, useEffect } from 'react'
import { useRouter } from 'next/navigation'
import Link from 'next/link'
import { quoteApi, Quote, QuoteStatus } from '@/lib/api/quote'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'

export default function QuotesPage() {
  const [quotes, setQuotes] = useState<Quote[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState('')
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const router = useRouter()

  const fetchQuotes = async () => {
    try {
      setIsLoading(true)
      setError('')
      const response = await quoteApi.getQuotes(page, 20)
      setQuotes(response.data.content)
      setTotalPages(response.data.totalPages)
    } catch (err: any) {
      setError(err.response?.data?.error?.message || 'Failed to load quotes')
    } finally {
      setIsLoading(false)
    }
  }

  useEffect(() => {
    fetchQuotes()
  }, [page])

  const getStatusColor = (status: QuoteStatus) => {
    const colors = {
      DRAFT: 'bg-gray-100 text-gray-800',
      SENT: 'bg-blue-100 text-blue-800',
      ACCEPTED: 'bg-green-100 text-green-800',
      REJECTED: 'bg-red-100 text-red-800',
      EXPIRED: 'bg-yellow-100 text-yellow-800',
      CONVERTED: 'bg-purple-100 text-purple-800',
    }
    return colors[status] || 'bg-gray-100 text-gray-800'
  }

  const handleConvert = async (quoteId: string, e: React.MouseEvent) => {
    e.stopPropagation()
    if (!confirm('Convert this quote to a booking?')) return

    try {
      await quoteApi.convertToBooking(quoteId)
      alert('Quote converted to booking successfully!')
      fetchQuotes()
    } catch (err: any) {
      alert(err.response?.data?.error?.message || 'Failed to convert quote')
    }
  }

  if (isLoading && quotes.length === 0) {
    return (
      <div className="p-8">
        <div className="flex justify-center items-center h-64">
          <p className="text-muted-foreground">Loading quotes...</p>
        </div>
      </div>
    )
  }

  return (
    <div className="p-8 space-y-6">
      <div className="flex justify-between items-center">
        <div>
          <h1 className="text-3xl font-bold">Quotes</h1>
          <p className="text-muted-foreground mt-1">Manage your rental quotes</p>
        </div>
        <Link href="/dashboard/quotes/new">
          <Button>Create Quote</Button>
        </Link>
      </div>

      {error && (
        <div className="p-4 text-sm text-red-600 bg-red-50 border border-red-200 rounded-md">
          {error}
        </div>
      )}

      <Card>
        <CardHeader>
          <CardTitle>All Quotes</CardTitle>
          <CardDescription>
            View and manage quotes for your customers
          </CardDescription>
        </CardHeader>
        <CardContent>
          {quotes.length === 0 ? (
            <div className="text-center py-12">
              <p className="text-muted-foreground mb-4">No quotes found</p>
              <Link href="/dashboard/quotes/new">
                <Button>Create Your First Quote</Button>
              </Link>
            </div>
          ) : (
            <>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Quote #</TableHead>
                    <TableHead>Customer</TableHead>
                    <TableHead>Event</TableHead>
                    <TableHead>Event Date</TableHead>
                    <TableHead>Amount</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead>Created</TableHead>
                    <TableHead>Actions</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {quotes.map((quote) => (
                    <TableRow
                      key={quote.id}
                      className="cursor-pointer hover:bg-muted/50"
                      onClick={() => router.push(`/dashboard/quotes/${quote.id}`)}
                    >
                      <TableCell className="font-medium">{quote.quoteNumber}</TableCell>
                      <TableCell>
                        <div>
                          <div className="font-medium">{quote.customerName}</div>
                          <div className="text-sm text-muted-foreground">{quote.customerEmail}</div>
                        </div>
                      </TableCell>
                      <TableCell>{quote.eventName || '-'}</TableCell>
                      <TableCell>
                        {quote.eventDate ? new Date(quote.eventDate).toLocaleDateString() : '-'}
                      </TableCell>
                      <TableCell>${quote.totalAmount.toFixed(2)}</TableCell>
                      <TableCell>
                        <span className={`px-2 py-1 text-xs font-medium rounded-full ${getStatusColor(quote.status)}`}>
                          {quote.status}
                        </span>
                      </TableCell>
                      <TableCell>
                        {new Date(quote.createdAt).toLocaleDateString()}
                      </TableCell>
                      <TableCell>
                        {quote.status === 'DRAFT' || quote.status === 'SENT' || quote.status === 'ACCEPTED' ? (
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={(e) => handleConvert(quote.id, e)}
                          >
                            Convert to Booking
                          </Button>
                        ) : quote.status === 'CONVERTED' && quote.convertedToBookingId ? (
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={(e) => {
                              e.stopPropagation()
                              router.push(`/dashboard/bookings/${quote.convertedToBookingId}`)
                            }}
                          >
                            View Booking
                          </Button>
                        ) : null}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>

              {totalPages > 1 && (
                <div className="flex justify-center gap-2 mt-4">
                  <Button
                    variant="outline"
                    size="sm"
                    onClick={() => setPage(p => Math.max(0, p - 1))}
                    disabled={page === 0}
                  >
                    Previous
                  </Button>
                  <span className="flex items-center px-4 text-sm text-muted-foreground">
                    Page {page + 1} of {totalPages}
                  </span>
                  <Button
                    variant="outline"
                    size="sm"
                    onClick={() => setPage(p => Math.min(totalPages - 1, p + 1))}
                    disabled={page >= totalPages - 1}
                  >
                    Next
                  </Button>
                </div>
              )}
            </>
          )}
        </CardContent>
      </Card>
    </div>
  )
}
