import { RotateCw } from 'lucide-react'
import { Button, Spinner } from './ui'

export function LoadError({ message, onRetry }: { message: string; onRetry: () => void }) {
  return (
    <div className="flex flex-col items-center gap-3 rounded-3xl border border-ruby/40 bg-ruby/5 px-6 py-10 text-center" role="alert">
      <p className="text-night-100">{message}</p>
      <Button variant="ghost" size="sm" onClick={onRetry}>
        <RotateCw className="size-4" /> Try again
      </Button>
    </div>
  )
}

export function Loading() {
  return (
    <div className="flex justify-center py-16 text-gold" role="status" aria-label="Loading">
      <Spinner className="size-8" />
    </div>
  )
}
