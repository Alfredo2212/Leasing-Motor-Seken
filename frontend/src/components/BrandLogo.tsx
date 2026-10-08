import { useEffect, useState } from 'react'
import { useBranding } from '../branding/BrandingContext'
import { BrandMark } from './BrandMark'

type BrandLogoProps = {
  className?: string
  size?: number
  /** Alt text; kosongkan untuk dekoratif. */
  alt?: string
}

/**
 * Logo perusahaan dari branding, fallback BrandMark jika belum ada / gagal load.
 */
export function BrandLogo({ className, size = 36, alt = '' }: BrandLogoProps) {
  const { logoUrl } = useBranding()
  const [failed, setFailed] = useState(false)

  useEffect(() => {
    setFailed(false)
  }, [logoUrl])

  if (!logoUrl || failed) {
    return <BrandMark className={className} size={size} />
  }

  return (
    <img
      className={className}
      src={logoUrl}
      alt={alt}
      width={size}
      height={size}
      onError={() => setFailed(true)}
      style={{ objectFit: 'contain', display: 'block', borderRadius: 8 }}
    />
  )
}
