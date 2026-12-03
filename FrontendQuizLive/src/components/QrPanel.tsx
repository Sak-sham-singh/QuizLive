import { Copy } from 'lucide-react'
import { QRCodeSVG } from 'qrcode.react'
import { useToast } from './Toast'

/** QR code plus copyable link, readable from the back of a classroom. */
export function QrPanel({ url, size = 200, caption }: { url: string; size?: number; caption?: string }) {
  const toast = useToast()
  return (
    <div className="flex flex-col items-center gap-3">
      <div className="rounded-2xl bg-white p-3 shadow-xl">
        <QRCodeSVG value={url} size={size} bgColor="#ffffff" fgColor="#07061a" level="M" />
      </div>
      {caption && <p className="text-sm text-night-300">{caption}</p>}
      <button
        onClick={() => {
          void navigator.clipboard?.writeText(url).then(() => toast.success('Link copied'))
        }}
        className="flex max-w-full items-center gap-2 rounded-xl bg-night-900/80 px-3 py-2 text-sm text-night-200 hover:bg-night-700"
        title="Copy link"
      >
        <span className="truncate font-mono">{url.replace(/^https?:\/\//, '')}</span>
        <Copy className="size-4 shrink-0" />
      </button>
    </div>
  )
}
