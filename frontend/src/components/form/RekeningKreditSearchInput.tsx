import { useEffect, useRef, useState } from 'react'
import { App, AutoComplete, Input, Spin } from 'antd'
import { lookupKredit, type KreditListItem } from '../../api/kredit'

const MIN_QUERY_LEN = 4
const DEBOUNCE_MS = 100
const NAMA_MAX = 15

function dash(v: string | null | undefined): string {
  const t = v?.trim()
  return t ? t : '—'
}

function truncateNama(nama: string | null | undefined): string {
  const t = nama?.trim()
  if (!t) return '—'
  if (t.length <= NAMA_MAX) return t
  return `${t.slice(0, NAMA_MAX)}...`
}

/** Label baris / display setelah pilih: `{norek} - {nama≤15…} ({cif})` */
export function formatRekeningKreditRow(item: {
  nomorRekeningKredit?: string | null
  debtorNama?: string | null
  debtorCif?: string | null
}): string {
  return `${dash(item.nomorRekeningKredit)} - ${truncateNama(item.debtorNama)} (${dash(item.debtorCif)})`
}

export type RekeningKreditSearchInputProps = {
  /** Norek terpilih; boleh kosong saat user masih mengetik query. */
  value?: string
  /** Hanya norek (atau '' saat clear / batal pilih) — bukan teks query. */
  onChange?: (norek: string) => void
  /** Setelah user klik satu baris hasil. */
  onPicked: (item: KreditListItem) => void | Promise<void>
  /** Clear / edit-after-pick — parent hapus lookup/alert/histori. */
  onCleared?: () => void
  /** Loading lookup detail di parent. */
  loading?: boolean
  disabled?: boolean
  placeholder?: string
  /** Default true — teller transaksi. Agunan boleh false. */
  activeOnly?: boolean
}

type OptionItem = {
  value: string
  label: string
  disabled?: boolean
  item?: KreditListItem
}

/**
 * Typeahead rekening kredit: min 4 karakter, debounce 100ms, klik baris untuk pilih.
 * Nilai form = norek saja; display = formatRekeningKreditRow.
 */
export function RekeningKreditSearchInput({
  value,
  onChange,
  onPicked,
  onCleared,
  loading = false,
  disabled = false,
  placeholder = 'Cari no. rekening / nama / CIF',
  activeOnly = true,
}: RekeningKreditSearchInputProps) {
  const { message } = App.useApp()
  const [text, setText] = useState('')
  const [open, setOpen] = useState(false)
  const [options, setOptions] = useState<OptionItem[]>([])
  const [searching, setSearching] = useState(false)

  const selectedNorekRef = useRef<string | null>(null)
  const pickedLabelRef = useRef<string | null>(null)
  const reqSeqRef = useRef(0)
  const skipNextSearchRef = useRef(false)
  /** AutoComplete memanggil onChange(option.value) setelah onSelect — abaikan. */
  const ignoreChangeRef = useRef(false)

  // Sinkron dari parent (Form reset, Agunan edit/hydrate, dll.)
  useEffect(() => {
    const v = value ?? ''

    if (selectedNorekRef.current != null) {
      if (v === selectedNorekRef.current) return
      if (v === '') {
        selectedNorekRef.current = null
        pickedLabelRef.current = null
        setText('')
        setOptions([])
        setOpen(false)
        return
      }
      // Parent mengganti value jadi label display — tetap terpilih.
      if (pickedLabelRef.current != null && v === pickedLabelRef.current) return
      // Parent ganti norek terpilih (bukan lewat onSelect).
      selectedNorekRef.current = v
      pickedLabelRef.current = v
      setText(v)
      return
    }

    if (!v) {
      // Parent clear setelah edit-after-pick (onChange('')) — biarkan teks query tetap.
      return
    }

    // Norek dari parent tanpa onSelect (Form / Agunan edit) — anggap terpilih
    // agar tidak auto-lookup, dan edit teks memanggil onCleared.
    selectedNorekRef.current = v
    pickedLabelRef.current = v
    setText(v)
  }, [value])

  // Debounced lookup
  useEffect(() => {
    if (skipNextSearchRef.current) {
      skipNextSearchRef.current = false
      return
    }

    // Jangan cari ulang saat menampilkan label terpilih.
    if (
      selectedNorekRef.current != null &&
      pickedLabelRef.current != null &&
      text === pickedLabelRef.current
    ) {
      setOptions([])
      setOpen(false)
      setSearching(false)
      return
    }

    const q = text.trim()
    if (q.length < MIN_QUERY_LEN) {
      reqSeqRef.current += 1
      setOptions([])
      setOpen(false)
      setSearching(false)
      return
    }

    const timer = window.setTimeout(() => {
      const seq = ++reqSeqRef.current
      setSearching(true)
      void (async () => {
        try {
          const list = await lookupKredit(q, { activeOnly })
          if (seq !== reqSeqRef.current) return
          if (list.length === 0) {
            setOptions([
              {
                value: '__empty__',
                label: 'Tidak ditemukan',
                disabled: true,
              },
            ])
          } else {
            setOptions(
              list.map((item) => ({
                value: `id:${item.id}`,
                label: formatRekeningKreditRow(item),
                item,
              })),
            )
          }
          setOpen(true)
        } catch (err) {
          if (seq !== reqSeqRef.current) return
          setOptions([])
          setOpen(false)
          message.error(err instanceof Error ? err.message : 'Gagal mencari rekening')
        } finally {
          if (seq === reqSeqRef.current) setSearching(false)
        }
      })()
    }, DEBOUNCE_MS)

    return () => {
      window.clearTimeout(timer)
    }
  }, [text, activeOnly, message])

  const invalidateSelection = () => {
    if (selectedNorekRef.current == null) return
    selectedNorekRef.current = null
    pickedLabelRef.current = null
    onChange?.('')
    onCleared?.()
  }

  const handleTextChange = (next: string) => {
    // Setelah pilih, AutoComplete mengirim value opsi (`id:…`) — jangan timpa label.
    if (ignoreChangeRef.current || next.startsWith('id:') || next === '__empty__') {
      ignoreChangeRef.current = false
      if (pickedLabelRef.current != null) setText(pickedLabelRef.current)
      return
    }
    setText(next)
    invalidateSelection()
  }

  const handleClear = () => {
    ignoreChangeRef.current = false
    reqSeqRef.current += 1
    skipNextSearchRef.current = true
    selectedNorekRef.current = null
    pickedLabelRef.current = null
    setText('')
    setOptions([])
    setOpen(false)
    setSearching(false)
    onChange?.('')
    onCleared?.()
  }

  const handleSelect = (_key: string, option: OptionItem) => {
    if (option.disabled || !option.item) return
    const item = option.item
    const norek = item.nomorRekeningKredit?.trim() ?? ''
    const label = formatRekeningKreditRow(item)
    ignoreChangeRef.current = true
    skipNextSearchRef.current = true
    reqSeqRef.current += 1
    selectedNorekRef.current = norek
    pickedLabelRef.current = label
    setText(label)
    setOptions([])
    setOpen(false)
    setSearching(false)
    onChange?.(norek)
    void onPicked(item)
  }

  const busy = searching || loading

  return (
    <AutoComplete
      value={text}
      options={options}
      open={open && !disabled}
      onChange={handleTextChange}
      onSelect={(key, opt) => handleSelect(String(key), opt as OptionItem)}
      onClear={handleClear}
      onDropdownVisibleChange={(visible) => {
        if (!visible) {
          setOpen(false)
          return
        }
        if (options.length > 0 && text.trim().length >= MIN_QUERY_LEN) {
          setOpen(true)
        }
      }}
      allowClear
      disabled={disabled}
      filterOption={false}
      defaultActiveFirstOption={false}
      style={{ width: '100%' }}
      listHeight={256}
      placeholder={placeholder}
    >
      <Input
        disabled={disabled}
        placeholder={placeholder}
        suffix={busy ? <Spin size="small" /> : <span />}
        onPressEnter={(e) => e.preventDefault()}
      />
    </AutoComplete>
  )
}
