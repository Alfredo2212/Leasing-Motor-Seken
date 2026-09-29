type BrandMarkProps = {
  className?: string
  size?: number
}

/** Ikon merek motor — dipakai Login & AppShell. */
export function BrandMark({ className, size = 36 }: BrandMarkProps) {
  return (
    <svg
      className={className}
      width={size}
      height={size}
      viewBox="0 0 40 40"
      fill="none"
      aria-hidden
    >
      <rect width="40" height="40" rx="10" fill="rgba(255,255,255,0.12)" />
      <path
        d="M8 26c2.5-1.2 5.2-2 8.2-2.2 1.4-3.8 4-6.3 7.3-7.3 1.8-.5 3.2.2 3.6 1.6.3 1.1-.2 2.2-1.2 2.8l1.8 1.2c1.3-.7 2.2-1.1 3.3-1.1 1.6 0 2.7 1 2.7 2.4 0 2.2-2.4 3.6-5.8 3.6-2.2 0-4.1-.5-5.7-1.3-.8 1.6-2.4 2.7-4.4 3.1C14.2 29.4 10.4 29 8 28.2V26Z"
        fill="#fff"
      />
      <circle cx="14.5" cy="27.5" r="2.3" fill="var(--mk-accent)" />
      <circle cx="27.5" cy="25.5" r="2.3" fill="var(--mk-accent)" />
    </svg>
  )
}
