import { Select, Typography } from 'antd'

type Props = {
  value: string | null
  options: { label: string; value: string }[]
  loading?: boolean
  disabled?: boolean
  onChange: (kode: string) => void
  /** Lebar kontrol — default 120. */
  width?: number
}

/**
 * Dropdown Cabang bersama (Cabang §18.1) — label field Cabang, opsi angka saja.
 * Selalu tampil (meski 1 opsi). Mode semua memakai kode 000 (bukan label panjang).
 */
export function CabangFilterSelect({
  value,
  options,
  loading,
  disabled,
  onChange,
  width = 120,
}: Props) {
  return (
    <span style={{ display: 'inline-flex', alignItems: 'center', gap: 8 }}>
      <Typography.Text>Cabang</Typography.Text>
      <Select
        value={value ?? undefined}
        options={options}
        loading={loading}
        disabled={disabled || options.length === 0}
        style={{ width }}
        onChange={(v) => onChange(v)}
        placeholder="—"
      />
    </span>
  )
}
