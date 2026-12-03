import type { ButtonHTMLAttributes, InputHTMLAttributes, ReactNode, SelectHTMLAttributes, TextareaHTMLAttributes } from 'react'
import { useId } from 'react'
import { Link, type LinkProps } from 'react-router-dom'

type Variant = 'gold' | 'pink' | 'cyan' | 'ghost' | 'subtle' | 'danger'
type Size = 'sm' | 'md' | 'lg' | 'xl'

const variants: Record<Variant, string> = {
  gold: 'bg-gold text-night-950 shadow-[0_5px_0_var(--color-gold-deep)] hover:brightness-105 active:translate-y-[3px] active:shadow-[0_2px_0_var(--color-gold-deep)]',
  pink: 'bg-pink text-white shadow-[0_5px_0_#c2185b] hover:brightness-105 active:translate-y-[3px] active:shadow-[0_2px_0_#c2185b]',
  cyan: 'bg-cyan text-night-950 shadow-[0_5px_0_#0e9ea2] hover:brightness-105 active:translate-y-[3px] active:shadow-[0_2px_0_#0e9ea2]',
  ghost: 'border border-night-500/70 text-night-200 hover:border-night-300 hover:bg-white/5',
  subtle: 'bg-night-700/70 text-night-200 hover:bg-night-600/80',
  danger: 'border border-ruby/50 text-ruby hover:bg-ruby/10',
}

const sizes: Record<Size, string> = {
  sm: 'h-9 px-3 text-sm rounded-lg gap-1.5',
  md: 'h-11 px-5 text-base rounded-xl gap-2',
  lg: 'h-14 px-7 text-lg rounded-2xl gap-2.5',
  xl: 'h-16 px-9 text-xl rounded-2xl gap-3',
}

export function buttonClasses(variant: Variant = 'gold', size: Size = 'md', extra = '') {
  return `inline-flex items-center justify-center font-semibold select-none transition-[transform,box-shadow,filter,background-color,border-color] disabled:opacity-50 disabled:pointer-events-none ${variants[variant]} ${sizes[size]} ${extra}`
}

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: Variant
  size?: Size
  busy?: boolean
}

export function Button({ variant = 'gold', size = 'md', busy = false, className = '', children, disabled, ...rest }: ButtonProps) {
  return (
    <button className={buttonClasses(variant, size, className)} disabled={disabled || busy} {...rest}>
      {busy && <Spinner className="size-4" />}
      {children}
    </button>
  )
}

export function ButtonLink({ variant = 'gold', size = 'md', className = '', ...rest }: LinkProps & { variant?: Variant; size?: Size }) {
  return <Link className={buttonClasses(variant, size, className)} {...rest} />
}

export function Card({ className = '', children }: { className?: string; children: ReactNode }) {
  return (
    <div className={`rounded-3xl border border-night-600/60 bg-night-800/70 p-5 shadow-[0_20px_60px_-30px_rgb(0_0_0/0.8)] backdrop-blur sm:p-6 ${className}`}>
      {children}
    </div>
  )
}

const fieldClasses =
  'w-full rounded-xl border border-night-600 bg-night-900/80 px-4 text-night-100 placeholder:text-night-400 outline-none transition focus:border-gold focus:ring-2 focus:ring-gold/30'

interface FieldShellProps {
  label: string
  hint?: string
  error?: string
  children: (id: string) => ReactNode
}

function FieldShell({ label, hint, error, children }: FieldShellProps) {
  const id = useId()
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={id} className="text-sm font-medium text-night-300">
        {label}
      </label>
      {children(id)}
      {error ? <p className="text-sm text-ruby">{error}</p> : hint ? <p className="text-xs text-night-400">{hint}</p> : null}
    </div>
  )
}

export function TextField({ label, hint, error, className = '', ...rest }: InputHTMLAttributes<HTMLInputElement> & { label: string; hint?: string; error?: string }) {
  return (
    <FieldShell label={label} hint={hint} error={error}>
      {(id) => <input id={id} className={`${fieldClasses} h-12 ${className}`} {...rest} />}
    </FieldShell>
  )
}

export function TextArea({ label, hint, error, className = '', ...rest }: TextareaHTMLAttributes<HTMLTextAreaElement> & { label: string; hint?: string; error?: string }) {
  return (
    <FieldShell label={label} hint={hint} error={error}>
      {(id) => <textarea id={id} className={`${fieldClasses} min-h-24 py-3 ${className}`} {...rest} />}
    </FieldShell>
  )
}

export function SelectField({ label, hint, error, className = '', children, ...rest }: SelectHTMLAttributes<HTMLSelectElement> & { label: string; hint?: string; error?: string }) {
  return (
    <FieldShell label={label} hint={hint} error={error}>
      {(id) => (
        <select id={id} className={`${fieldClasses} h-12 ${className}`} {...rest}>
          {children}
        </select>
      )}
    </FieldShell>
  )
}

const badgeTones = {
  gold: 'bg-gold/15 text-gold ring-gold/30',
  pink: 'bg-pink/15 text-pink ring-pink/30',
  cyan: 'bg-cyan/15 text-cyan ring-cyan/30',
  violet: 'bg-violet/20 text-violet-300 ring-violet/40',
  lime: 'bg-lime/15 text-lime ring-lime/30',
  muted: 'bg-night-700 text-night-300 ring-night-500/50',
}

export function Badge({ tone = 'muted', children, className = '' }: { tone?: keyof typeof badgeTones; children: ReactNode; className?: string }) {
  return (
    <span className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-semibold ring-1 ring-inset ${badgeTones[tone]} ${className}`}>
      {children}
    </span>
  )
}

export function Spinner({ className = 'size-6' }: { className?: string }) {
  return <span aria-hidden className={`inline-block animate-spin rounded-full border-2 border-current border-r-transparent ${className}`} />
}

export function FullPageSpinner({ label = 'Loading…' }: { label?: string }) {
  return (
    <div className="grid min-h-dvh place-items-center text-gold" role="status">
      <div className="flex flex-col items-center gap-4">
        <Spinner className="size-10" />
        <span className="text-sm text-night-300">{label}</span>
      </div>
    </div>
  )
}

export function EmptyState({ icon, title, children }: { icon?: ReactNode; title: string; children?: ReactNode }) {
  return (
    <div className="flex flex-col items-center gap-3 rounded-3xl border border-dashed border-night-600 px-6 py-12 text-center">
      {icon && <div className="text-night-400">{icon}</div>}
      <p className="text-lg font-semibold text-night-100">{title}</p>
      {children && <div className="max-w-md text-sm text-night-300">{children}</div>}
    </div>
  )
}

export function PageHeader({ title, subtitle, actions }: { title: string; subtitle?: ReactNode; actions?: ReactNode }) {
  return (
    <div className="mb-6 flex flex-col gap-4 sm:mb-8 sm:flex-row sm:items-end sm:justify-between">
      <div>
        <h1 className="font-display text-2xl text-white sm:text-3xl">{title}</h1>
        {subtitle && <p className="mt-1 text-night-300">{subtitle}</p>}
      </div>
      {actions && <div className="flex flex-wrap gap-2">{actions}</div>}
    </div>
  )
}
