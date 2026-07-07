import Link from 'next/link'
import { Button } from '@/components/ui/button'

export default function Home() {
  return (
    <div className="min-h-screen flex flex-col">
      {/* Hero Section */}
      <main className="flex-1">
        <section className="py-20 px-4 text-center">
          <div className="container mx-auto max-w-5xl">
            <h1 className="text-5xl md:text-6xl font-bold mb-6">
              Never Double-Book Your Inventory Again
            </h1>
            <p className="text-xl text-muted-foreground mb-8 max-w-2xl mx-auto">
              Simple rental management software for tent, party, and event rental companies.
              Easier than Excel, setup in under 10 minutes.
            </p>
            <div className="flex gap-4 justify-center">
              <Link href="/register">
                <Button size="lg" className="text-lg px-8">
                  Start Free Trial
                </Button>
              </Link>
              <Link href="/login">
                <Button size="lg" variant="outline" className="text-lg px-8">
                  Sign In
                </Button>
              </Link>
            </div>
            <p className="mt-4 text-sm text-muted-foreground">
              30-day free trial • No credit card required
            </p>
          </div>
        </section>

        {/* Features Section */}
        <section className="py-20 px-4 bg-muted/50">
          <div className="container mx-auto max-w-6xl">
            <h2 className="text-3xl font-bold text-center mb-12">
              Everything you need to manage rentals
            </h2>
            <div className="grid md:grid-cols-3 gap-8">
              <FeatureCard 
                title="Real-Time Availability"
                description="Check what's available instantly. Our system prevents double-booking automatically."
              />
              <FeatureCard 
                title="Simple Booking Calendar"
                description="Drag-and-drop calendar makes scheduling easy. See all your bookings at a glance."
              />
              <FeatureCard 
                title="Inventory Management"
                description="Track your tents, chairs, tables, and equipment. Know what's damaged, lost, or in use."
              />
            </div>
          </div>
        </section>
      </main>

      {/* Footer */}
      <footer className="py-8 px-4 border-t">
        <div className="container mx-auto text-center text-sm text-muted-foreground">
          © 2025 Rental SaaS. All rights reserved.
        </div>
      </footer>
    </div>
  )
}

function FeatureCard({ title, description }: { title: string; description: string }) {
  return (
    <div className="p-6 bg-card rounded-lg border">
      <h3 className="text-xl font-semibold mb-3">{title}</h3>
      <p className="text-muted-foreground">{description}</p>
    </div>
  )
}