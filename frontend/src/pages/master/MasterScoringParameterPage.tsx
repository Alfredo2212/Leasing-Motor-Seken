import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import {
  Alert,
  App,
  Badge,
  Button,
  Form,
  Input,
  InputNumber,
  Select,
  Space,
  Spin,
  Table,
  Tabs,
  Tooltip,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import {
  ArrowDownOutlined,
  ArrowUpOutlined,
  DeleteOutlined,
  FundProjectionScreenOutlined,
  PlusOutlined,
} from '@ant-design/icons'
import dayjs from 'dayjs'
import { hasMenu } from '../../access/menuCatalog'
import { useAuth } from '../../auth/AuthContext'
import {
  ASPEK_5C,
  ASPEK_META,
  KATEGORI_KELAYAKAN,
  KATEGORI_KELAYAKAN_LABEL,
  KOLOM_BOBOT_LABEL,
  MAKS_INDIKATOR,
  MAKS_JENIS_AGUNAN,
  SKALA_LABEL,
  ScoringValidasiError,
  TIPE_INDIKATOR_LABEL,
  type Aspek5C,
  type KolomBobot,
  type ScoringPesan,
  type TipeIndikator,
} from '../../api/scoring'
import {
  getScoringParameter,
  updateScoringParameter,
  type AmbangCapacity,
  type BobotAspek,
  type BobotRekap,
  type ScoringParameterData,
  type ScoringParameterResponse,
} from '../../api/scoringParameter'
import { SettingPageLayout } from '../setting/SettingPageLayout'
import styles from '../setting/SettingPage.module.css'

const { Text, Title } = Typography

/** Angka boleh kosong selama diedit; Simpan dinonaktifkan sampai semua terisi valid. */
type Editable<T> = T extends number
  ? number | null
  : T extends (infer U)[]
    ? Editable<U>[]
    : T extends object
      ? { [K in keyof T]: Editable<T[K]> }
      : T

type Draft = Editable<ScoringParameterData>
type IndikatorDraft = Draft['character'][number]
type JenisAgunanDraft = Draft['jenisAgunan'][number]
type AspekField = keyof BobotAspek
type TabKey = Aspek5C | 'REKAP' | 'DEFAULT'
type Masalah = { tab: TabKey; pesan: string }

const ASPEK_FIELD: Record<Aspek5C, AspekField> = {
  CHARACTER: 'character',
  CAPACITY: 'capacity',
  CAPITAL: 'capital',
  CONDITION: 'condition',
  COLLATERAL: 'collateral',
}

const ASPEK_KETERANGAN: Record<Aspek5C, string> = {
  CHARACTER: 'Satu kolom bobot untuk semua pemohon.',
  CAPACITY:
    'Kolom bobot dipilih dari Jenis Pemohon (Perorangan / Badan Usaha). Indikator otomatis dihitung dari data keuangan pemohon.',
  CAPITAL: 'Kolom bobot dipilih dari Pekerjaan (Pengusaha / Non Pengusaha).',
  CONDITION: 'Kolom bobot dipilih dari Pekerjaan (Pengusaha / Non Pengusaha).',
  COLLATERAL:
    'Satu kolom bobot. Bila agunan milik pihak lain, skor Collateral dikurangi faktor pengurang (tab Rekap 5C).',
}

const AMBANG_CAPACITY: { key: keyof AmbangCapacity; label: string; satuan: string }[] = [
  { key: 'pertumbuhanAsetPersen', label: 'Pertumbuhan Aset', satuan: '%' },
  { key: 'npmPersen', label: 'Net Profit Margin', satuan: '%' },
  { key: 'iscr', label: 'ISCR', satuan: 'kali' },
  { key: 'dscr', label: 'DSCR', satuan: 'kali' },
]

const REKAP_KOLOM: { key: keyof BobotRekap; label: string }[] = [
  { key: 'ktaPengusaha', label: 'KTA – Pengusaha' },
  { key: 'ktaNonPengusaha', label: 'KTA – Non Pengusaha' },
  { key: 'nonKtaPengusaha', label: 'Non KTA – Pengusaha' },
  { key: 'nonKtaNonPengusaha', label: 'Non KTA – Non Pengusaha' },
]

const SKALA_OPTIONS = [1, 2, 3, 4, 5].map((v) => ({ value: v, label: String(v) }))

const TANPA_AGUNAN = 'Tanpa Agunan'

// ---------------------------------------------------------------- util

function fmt(v: number): string {
  return v.toLocaleString('id-ID', { maximumFractionDigits: 2 })
}

/** Jumlah dalam satuan seperseratus agar 33,33 + 33,33 + 33,34 tepat 100. */
function totalPersen(values: (number | null | undefined)[]): number {
  return values.reduce<number>((s, v) => s + Math.round((v ?? 0) * 100), 0) / 100
}

function totalBobotValid(total: number): boolean {
  return total === 0 || total === 100
}

function persenValid(v: number | null | undefined): boolean {
  return v != null && v >= 0 && v <= 100
}

/** Tepat `jumlah` angka, tidak ada yang kosong, berurutan naik tegas. */
function naik(list: (number | null)[], jumlah: number): boolean {
  if (list.length !== jumlah) return false
  for (let i = 0; i < jumlah; i++) {
    const v = list[i]
    if (v == null) return false
    const prev = list[i - 1]
    if (i > 0 && prev != null && v <= prev) return false
  }
  return true
}

function pindah<T>(list: T[], from: number, to: number) {
  if (to < 0 || to >= list.length) return
  const [item] = list.splice(from, 1)
  list.splice(to, 0, item)
}

// ---------------------------------------------------------------- validasi (cermin ScoringValidator.validasiParameter)

function periksa(d: Draft): Masalah[] {
  const out: Masalah[] = []

  for (const aspek of ASPEK_5C) {
    const meta = ASPEK_META[aspek]
    const rows = d[ASPEK_FIELD[aspek]]
    const tambah = (pesan: string) => out.push({ tab: aspek, pesan })
    if (rows.length > MAKS_INDIKATOR) {
      tambah(`Indikator maksimal ${MAKS_INDIKATOR}`)
    }
    const otomatis = new Set<TipeIndikator>()
    rows.forEach((r, i) => {
      const label = r.label.trim()
      const nama = label || `ke-${i + 1}`
      if (!label) {
        tambah(`Label indikator ke-${i + 1} wajib diisi`)
      }
      if (!meta.tipeDiizinkan.includes(r.tipe)) {
        tambah(`Tipe indikator "${nama}" tidak berlaku untuk aspek ini`)
      } else if (r.tipe !== 'MANUAL') {
        if (otomatis.has(r.tipe)) {
          tambah(`Tipe ${TIPE_INDIKATOR_LABEL[r.tipe]} hanya boleh dipakai satu kali`)
        }
        otomatis.add(r.tipe)
      }
      for (const k of meta.kolomBobot) {
        const kolom = meta.kolomBobot.length > 1 ? ` ${KOLOM_BOBOT_LABEL[k]}` : ''
        const v = r.bobot[k]
        if (v == null) {
          tambah(`Bobot${kolom} "${nama}" wajib diisi (isi 0 bila tidak dipakai)`)
        } else if (!persenValid(v)) {
          tambah(`Bobot${kolom} "${nama}" harus antara 0% dan 100%`)
        }
      }
    })
    for (const k of meta.kolomBobot) {
      const total = totalPersen(rows.map((r) => r.bobot[k]))
      if (!totalBobotValid(total)) {
        const konteks = meta.kolomBobot.length > 1 ? ` (${KOLOM_BOBOT_LABEL[k]})` : ''
        tambah(`Total bobot harus 100%${konteks}; saat ini ${fmt(total)}%`)
      }
    }
  }

  for (const a of AMBANG_CAPACITY) {
    if (!naik(d.ambangCapacity[a.key], 4)) {
      out.push({ tab: 'CAPACITY', pesan: `Ambang ${a.label} harus 4 angka berurutan naik` })
    }
  }
  if (!naik(d.ambangRasioAgunan, 4)) {
    out.push({ tab: 'COLLATERAL', pesan: 'Ambang rasio agunan harus 4 angka berurutan naik' })
  }

  const jenis = d.jenisAgunan
  if (jenis.length === 0) {
    out.push({ tab: 'COLLATERAL', pesan: 'Daftar jenis agunan wajib diisi' })
  }
  if (jenis.length > MAKS_JENIS_AGUNAN) {
    out.push({ tab: 'COLLATERAL', pesan: `Jenis agunan maksimal ${MAKS_JENIS_AGUNAN} baris` })
  }
  const namaTerpakai = new Set<string>()
  jenis.forEach((j, i) => {
    const nama = j.nama.trim()
    if (!nama) {
      out.push({ tab: 'COLLATERAL', pesan: `Nama jenis agunan ke-${i + 1} wajib diisi` })
      return
    }
    if (namaTerpakai.has(nama.toLowerCase())) {
      out.push({ tab: 'COLLATERAL', pesan: `Nama jenis agunan "${nama}" ganda` })
    }
    namaTerpakai.add(nama.toLowerCase())
    if (j.skala == null || j.skala < 1 || j.skala > 5) {
      out.push({ tab: 'COLLATERAL', pesan: `Skala jenis agunan "${nama}" harus 1 sampai 5` })
    }
  })

  for (const kol of REKAP_KOLOM) {
    const b = d.bobotRekap[kol.key]
    let lengkap = true
    for (const aspek of ASPEK_5C) {
      if (!persenValid(b[ASPEK_FIELD[aspek]])) {
        lengkap = false
        out.push({
          tab: 'REKAP',
          pesan: `Bobot Rekap ${ASPEK_META[aspek].label} (${kol.label}) harus antara 0% dan 100%`,
        })
      }
    }
    if (lengkap) {
      const total = totalPersen(ASPEK_5C.map((a) => b[ASPEK_FIELD[a]]))
      if (total !== 100) {
        out.push({
          tab: 'REKAP',
          pesan: `Total bobot Rekap harus 100% (${kol.label}); saat ini ${fmt(total)}%`,
        })
      }
    }
  }

  const batas = d.batasAtasKategori
  const pertama = batas[0]
  const terakhir = batas[4]
  if (!naik(batas, 5) || pertama == null || pertama <= 0 || terakhir == null || terakhir > 5) {
    out.push({
      tab: 'REKAP',
      pesan: 'Batas atas kategori harus 5 angka berurutan naik, lebih dari 0 dan paling besar 5',
    })
  }
  if (d.minimumCollateral == null || d.minimumCollateral < 0 || d.minimumCollateral > 5) {
    out.push({ tab: 'REKAP', pesan: 'Minimum Collateral harus antara 0 dan 5' })
  }
  if (!persenValid(d.faktorPengurangPihakLainPersen)) {
    out.push({
      tab: 'REKAP',
      pesan: 'Faktor pengurang agunan milik pihak lain harus antara 0% dan 100%',
    })
  }

  const di = d.defaultInput
  if (!persenValid(di.nilaiLikuidasiPersen)) {
    out.push({ tab: 'DEFAULT', pesan: 'Default nilai likuidasi harus antara 0% dan 100%' })
  }
  if (!persenValid(di.danaTersediaPersen)) {
    out.push({ tab: 'DEFAULT', pesan: 'Default dana tersedia harus antara 0% dan 100%' })
  }
  if (
    di.jangkaWaktuBulan == null ||
    !Number.isInteger(di.jangkaWaktuBulan) ||
    di.jangkaWaktuBulan < 1 ||
    di.jangkaWaktuBulan > 240
  ) {
    out.push({ tab: 'DEFAULT', pesan: 'Default jangka waktu harus antara 1 dan 240 bulan' })
  }
  if (!persenValid(di.sukuBungaFlatPerBulanPersen)) {
    out.push({ tab: 'DEFAULT', pesan: 'Default suku bunga harus antara 0% dan 100%' })
  }
  return out
}

// ---------------------------------------------------------------- komponen kecil

function DaftarMasalah({ items }: { items: Masalah[] }) {
  if (items.length === 0) return null
  return (
    <Alert
      type="error"
      showIcon
      message="Perbaiki isian berikut sebelum menyimpan"
      description={
        <ul style={{ margin: 0, paddingLeft: 18 }}>
          {items.map((m, i) => (
            <li key={`${i}-${m.pesan}`}>{m.pesan}</li>
          ))}
        </ul>
      }
    />
  )
}

function Petunjuk({ children }: { children: ReactNode }) {
  return <Text type="secondary">{children}</Text>
}

function AksiBaris({
  index,
  jumlah,
  onPindah,
  onHapus,
}: {
  index: number
  jumlah: number
  onPindah: (to: number) => void
  onHapus: () => void
}) {
  return (
    <Space size={0}>
      <Tooltip title="Naikkan">
        <Button
          type="text"
          size="small"
          icon={<ArrowUpOutlined />}
          disabled={index === 0}
          onClick={() => onPindah(index - 1)}
          aria-label="Naikkan"
        />
      </Tooltip>
      <Tooltip title="Turunkan">
        <Button
          type="text"
          size="small"
          icon={<ArrowDownOutlined />}
          disabled={index === jumlah - 1}
          onClick={() => onPindah(index + 1)}
          aria-label="Turunkan"
        />
      </Tooltip>
      <Tooltip title="Hapus">
        <Button
          type="text"
          size="small"
          danger
          icon={<DeleteOutlined />}
          onClick={onHapus}
          aria-label="Hapus"
        />
      </Tooltip>
    </Space>
  )
}

// ---------------------------------------------------------------- tabel indikator

type IndikatorRow = IndikatorDraft & { key: number; idx: number }

function IndikatorTable({
  aspek,
  rows,
  readOnly,
  onUbah,
}: {
  aspek: Aspek5C
  rows: IndikatorDraft[]
  readOnly: boolean
  onUbah: (fn: (rows: IndikatorDraft[]) => void) => void
}) {
  const meta = ASPEK_META[aspek]
  const pakaiTipe = meta.tipeDiizinkan.length > 1
  const data: IndikatorRow[] = rows.map((r, i) => ({ ...r, key: i, idx: i }))

  const columns: ColumnsType<IndikatorRow> = [
    { title: 'No', key: 'no', width: 56, render: (_, r) => r.idx + 1 },
    {
      title: 'Indikator',
      key: 'label',
      render: (_, r) => (
        <Input
          value={r.label}
          disabled={readOnly}
          placeholder="Nama indikator"
          status={r.label.trim() ? undefined : 'error'}
          onChange={(e) => {
            const v = e.target.value
            onUbah((list) => {
              list[r.idx].label = v
            })
          }}
        />
      ),
    },
  ]
  if (pakaiTipe) {
    columns.push({
      title: 'Tipe',
      key: 'tipe',
      width: 250,
      render: (_, r) => (
        <Select<TipeIndikator>
          style={{ width: '100%' }}
          value={r.tipe}
          disabled={readOnly}
          options={meta.tipeDiizinkan.map((t) => ({
            value: t,
            label: TIPE_INDIKATOR_LABEL[t],
            disabled: t !== 'MANUAL' && rows.some((o, j) => j !== r.idx && o.tipe === t),
          }))}
          onChange={(v) =>
            onUbah((list) => {
              list[r.idx].tipe = v
            })
          }
        />
      ),
    })
  }
  for (const k of meta.kolomBobot) {
    columns.push({
      title: k === 'TUNGGAL' ? 'Bobot' : `Bobot ${KOLOM_BOBOT_LABEL[k]}`,
      key: `bobot-${k}`,
      width: 170,
      render: (_, r) => (
        <InputNumber<number>
          style={{ width: 140 }}
          min={0}
          max={100}
          precision={2}
          addonAfter="%"
          value={r.bobot[k] ?? null}
          disabled={readOnly}
          status={r.bobot[k] == null ? 'error' : undefined}
          onChange={(v) =>
            onUbah((list) => {
              list[r.idx].bobot[k] = v
            })
          }
        />
      ),
    })
  }
  if (!readOnly) {
    columns.push({
      title: 'Aksi',
      key: 'aksi',
      width: 120,
      render: (_, r) => (
        <AksiBaris
          index={r.idx}
          jumlah={rows.length}
          onPindah={(to) => onUbah((list) => pindah(list, r.idx, to))}
          onHapus={() => onUbah((list) => void list.splice(r.idx, 1))}
        />
      ),
    })
  }

  const kolomLabel = pakaiTipe ? 3 : 2

  const tambah = () =>
    onUbah((list) => {
      const bobot: Partial<Record<KolomBobot, number | null>> = {}
      for (const k of meta.kolomBobot) bobot[k] = 0
      list.push({ label: '', tipe: 'MANUAL', bobot })
    })

  return (
    <Space direction="vertical" size="small" style={{ width: '100%' }}>
      <Table<IndikatorRow>
        size="small"
        pagination={false}
        columns={columns}
        dataSource={data}
        locale={{ emptyText: 'Belum ada indikator' }}
        summary={() => (
          <Table.Summary.Row>
            <Table.Summary.Cell index={0} colSpan={kolomLabel}>
              <Text strong>Total bobot</Text>
            </Table.Summary.Cell>
            {meta.kolomBobot.map((k, i) => {
              const total = totalPersen(rows.map((r) => r.bobot[k]))
              return (
                <Table.Summary.Cell key={k} index={kolomLabel + i}>
                  <Text strong type={totalBobotValid(total) ? undefined : 'danger'}>
                    {fmt(total)}%
                  </Text>
                </Table.Summary.Cell>
              )
            })}
            {!readOnly ? (
              <Table.Summary.Cell index={kolomLabel + meta.kolomBobot.length} />
            ) : null}
          </Table.Summary.Row>
        )}
      />
      <Space wrap>
        {!readOnly ? (
          <Button icon={<PlusOutlined />} disabled={rows.length >= MAKS_INDIKATOR} onClick={tambah}>
            Tambah indikator
          </Button>
        ) : null}
        <Text type="secondary">
          {rows.length}/{MAKS_INDIKATOR} indikator. Total bobot tiap kolom harus 0% (aspek tidak
          dipakai untuk kelompok itu) atau 100%.
        </Text>
      </Space>
    </Space>
  )
}

// ---------------------------------------------------------------- ambang

type AmbangCapacityRow = (typeof AMBANG_CAPACITY)[number] & { nilai: (number | null)[] }

function AmbangCapacityTable({
  ambang,
  readOnly,
  onUbah,
}: {
  ambang: Draft['ambangCapacity']
  readOnly: boolean
  onUbah: (fn: (a: Draft['ambangCapacity']) => void) => void
}) {
  const data: AmbangCapacityRow[] = AMBANG_CAPACITY.map((a) => ({ ...a, nilai: ambang[a.key] }))
  const columns: ColumnsType<AmbangCapacityRow> = [
    {
      title: 'Indikator otomatis',
      key: 'label',
      render: (_, r) => `${r.label} (${r.satuan})`,
    },
    ...[0, 1, 2, 3].map((i) => ({
      title: `Skala ${i + 2} bila >`,
      key: `t${i}`,
      width: 150,
      render: (_: unknown, r: AmbangCapacityRow) => (
        <InputNumber<number>
          style={{ width: 130 }}
          step={0.1}
          precision={2}
          addonAfter={r.satuan === '%' ? '%' : '×'}
          value={r.nilai[i] ?? null}
          disabled={readOnly}
          status={naik(r.nilai, 4) ? undefined : 'error'}
          onChange={(v) =>
            onUbah((a) => {
              a[r.key][i] = v
            })
          }
        />
      ),
    })),
  ]
  return (
    <Table<AmbangCapacityRow>
      size="small"
      pagination={false}
      rowKey="key"
      columns={columns}
      dataSource={data}
    />
  )
}

function AmbangRasioAgunanTable({
  ambang,
  readOnly,
  onUbah,
}: {
  ambang: (number | null)[]
  readOnly: boolean
  onUbah: (fn: (a: (number | null)[]) => void) => void
}) {
  const valid = naik(ambang, 4)
  const columns: ColumnsType<{ key: string }> = [
    ...[0, 1, 2, 3].map((i) => ({
      title: `Skala ${i + 1} bila rasio <`,
      key: `t${i}`,
      width: 160,
      render: () => (
        <InputNumber<number>
          style={{ width: 130 }}
          min={0}
          step={0.05}
          precision={2}
          addonAfter="×"
          value={ambang[i] ?? null}
          disabled={readOnly}
          status={valid ? undefined : 'error'}
          onChange={(v) =>
            onUbah((a) => {
              a[i] = v
            })
          }
        />
      ),
    })),
    {
      title: 'Skala 5',
      key: 'lainnya',
      render: () => (
        <Text type="secondary">
          rasio ≥ {ambang[3] != null ? fmt(ambang[3]) : '…'}
        </Text>
      ),
    },
  ]
  return (
    <Table<{ key: string }>
      size="small"
      pagination={false}
      columns={columns}
      dataSource={[{ key: 'rasio' }]}
    />
  )
}

// ---------------------------------------------------------------- jenis agunan

type JenisAgunanRow = JenisAgunanDraft & { key: number; idx: number }

function JenisAgunanTable({
  rows,
  readOnly,
  onUbah,
}: {
  rows: JenisAgunanDraft[]
  readOnly: boolean
  onUbah: (fn: (rows: JenisAgunanDraft[]) => void) => void
}) {
  const data: JenisAgunanRow[] = rows.map((r, i) => ({ ...r, key: i, idx: i }))
  const adaTanpaAgunan = rows.some(
    (r) => r.nama.trim().toLowerCase() === TANPA_AGUNAN.toLowerCase(),
  )
  const columns: ColumnsType<JenisAgunanRow> = [
    { title: 'No', key: 'no', width: 56, render: (_, r) => r.idx + 1 },
    {
      title: 'Nama jenis agunan',
      key: 'nama',
      render: (_, r) => (
        <Input
          value={r.nama}
          disabled={readOnly}
          placeholder="Nama jenis agunan"
          status={r.nama.trim() ? undefined : 'error'}
          onChange={(e) => {
            const v = e.target.value
            onUbah((list) => {
              list[r.idx].nama = v
            })
          }}
        />
      ),
    },
    {
      title: 'Skala',
      key: 'skala',
      width: 200,
      render: (_, r) => (
        <Select<number>
          style={{ width: '100%' }}
          value={r.skala ?? undefined}
          placeholder="Pilih skala"
          disabled={readOnly}
          status={r.skala == null ? 'error' : undefined}
          options={SKALA_OPTIONS}
          onChange={(v) =>
            onUbah((list) => {
              list[r.idx].skala = v
            })
          }
        />
      ),
    },
  ]
  if (!readOnly) {
    columns.push({
      title: 'Aksi',
      key: 'aksi',
      width: 120,
      render: (_, r) => (
        <AksiBaris
          index={r.idx}
          jumlah={rows.length}
          onPindah={(to) => onUbah((list) => pindah(list, r.idx, to))}
          onHapus={() => onUbah((list) => void list.splice(r.idx, 1))}
        />
      ),
    })
  }
  return (
    <Space direction="vertical" size="small" style={{ width: '100%' }}>
      <Table<JenisAgunanRow>
        size="small"
        pagination={false}
        columns={columns}
        dataSource={data}
        locale={{ emptyText: 'Belum ada jenis agunan' }}
      />
      <Space wrap>
        {!readOnly ? (
          <Button
            icon={<PlusOutlined />}
            disabled={rows.length >= MAKS_JENIS_AGUNAN}
            onClick={() => onUbah((list) => void list.push({ nama: '', skala: null }))}
          >
            Tambah jenis agunan
          </Button>
        ) : null}
        <Text type="secondary">
          {rows.length}/{MAKS_JENIS_AGUNAN} jenis agunan.
        </Text>
      </Space>
      <Petunjuk>
        Nama &quot;{TANPA_AGUNAN}&quot; diperlakukan khusus: hasil taksasi bernilai 0 dan sumber
        harga pasar tidak wajib.
        {adaTanpaAgunan ? null : ` Saat ini "${TANPA_AGUNAN}" tidak ada di daftar.`}
      </Petunjuk>
    </Space>
  )
}

// ---------------------------------------------------------------- rekap

type RekapRow = { key: Aspek5C; label: string }

function BobotRekapTable({
  bobot,
  readOnly,
  onUbah,
}: {
  bobot: Draft['bobotRekap']
  readOnly: boolean
  onUbah: (fn: (b: Draft['bobotRekap']) => void) => void
}) {
  const data: RekapRow[] = ASPEK_5C.map((a) => ({ key: a, label: ASPEK_META[a].label }))
  const columns: ColumnsType<RekapRow> = [
    { title: 'Aspek', key: 'aspek', dataIndex: 'label' },
    ...REKAP_KOLOM.map((kol) => ({
      title: kol.label,
      key: kol.key,
      width: 170,
      render: (_: unknown, r: RekapRow) => {
        const v = bobot[kol.key][ASPEK_FIELD[r.key]]
        return (
          <InputNumber<number>
            style={{ width: 140 }}
            min={0}
            max={100}
            precision={2}
            addonAfter="%"
            value={v ?? null}
            disabled={readOnly}
            status={v == null ? 'error' : undefined}
            onChange={(nv) =>
              onUbah((b) => {
                b[kol.key][ASPEK_FIELD[r.key]] = nv
              })
            }
          />
        )
      },
    })),
  ]
  return (
    <Table<RekapRow>
      size="small"
      pagination={false}
      columns={columns}
      dataSource={data}
      summary={() => (
        <Table.Summary.Row>
          <Table.Summary.Cell index={0}>
            <Text strong>Total bobot</Text>
          </Table.Summary.Cell>
          {REKAP_KOLOM.map((kol, i) => {
            const total = totalPersen(ASPEK_5C.map((a) => bobot[kol.key][ASPEK_FIELD[a]]))
            return (
              <Table.Summary.Cell key={kol.key} index={i + 1}>
                <Text strong type={total === 100 ? undefined : 'danger'}>
                  {fmt(total)}%
                </Text>
              </Table.Summary.Cell>
            )
          })}
        </Table.Summary.Row>
      )}
    />
  )
}

type KategoriRow = { key: number; label: string }

function KategoriTable({
  batas,
  readOnly,
  onUbah,
}: {
  batas: (number | null)[]
  readOnly: boolean
  onUbah: (fn: (b: (number | null)[]) => void) => void
}) {
  const valid = naik(batas, 5)
  const data: KategoriRow[] = KATEGORI_KELAYAKAN.map((k, i) => ({
    key: i,
    label: KATEGORI_KELAYAKAN_LABEL[k],
  }))
  const teks = (v: number | null | undefined) => (v != null ? fmt(v) : '…')
  const columns: ColumnsType<KategoriRow> = [
    { title: 'Kategori', key: 'kategori', dataIndex: 'label' },
    {
      title: 'Batas atas skor',
      key: 'batas',
      width: 170,
      render: (_, r) => (
        <InputNumber<number>
          style={{ width: 130 }}
          min={0}
          max={5}
          step={0.1}
          precision={2}
          value={batas[r.key] ?? null}
          disabled={readOnly}
          status={valid ? undefined : 'error'}
          onChange={(v) =>
            onUbah((b) => {
              b[r.key] = v
            })
          }
        />
      ),
    },
    {
      title: 'Rentang total skor',
      key: 'rentang',
      render: (_, r) =>
        r.key === 0
          ? `≤ ${teks(batas[0])}`
          : `> ${teks(batas[r.key - 1])} s.d. ≤ ${teks(batas[r.key])}`,
    },
  ]
  return (
    <Table<KategoriRow> size="small" pagination={false} columns={columns} dataSource={data} />
  )
}

// ---------------------------------------------------------------- halaman

/** Master → Parameter Scoring (parameter global; disalin ke setiap scoring baru). */
export function MasterScoringParameterPage() {
  const { message } = App.useApp()
  const { user } = useAuth()
  const bisaUbah = hasMenu(user?.menus, 'MASTER_SCORING', user?.sa)
  const readOnly = !bisaUbah

  const [tersimpan, setTersimpan] = useState<ScoringParameterResponse | null>(null)
  const [draft, setDraft] = useState<Draft | null>(null)
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)
  const [pesanServer, setPesanServer] = useState<ScoringPesan[]>([])
  const [tab, setTab] = useState<TabKey>('CHARACTER')

  const load = useCallback(async () => {
    setLoading(true)
    setLoadError(null)
    try {
      const res = await getScoringParameter()
      setTersimpan(res)
      setDraft(structuredClone(res.data))
      setPesanServer([])
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Gagal memuat Parameter Scoring'
      setLoadError(msg)
      message.error(msg)
    } finally {
      setLoading(false)
    }
  }, [message])

  useEffect(() => {
    void load()
  }, [load])

  const ubah = useCallback((fn: (d: Draft) => void) => {
    setDraft((prev) => {
      if (!prev) return prev
      const next = structuredClone(prev)
      fn(next)
      return next
    })
  }, [])

  const masalah = useMemo(() => (draft ? periksa(draft) : []), [draft])
  const berubah = useMemo(
    () =>
      draft != null &&
      tersimpan != null &&
      JSON.stringify(draft) !== JSON.stringify(tersimpan.data),
    [draft, tersimpan],
  )

  const simpan = async () => {
    if (!draft || masalah.length > 0) return
    setSaving(true)
    setPesanServer([])
    try {
      const res = await updateScoringParameter(draft as ScoringParameterData)
      setTersimpan(res)
      setDraft(structuredClone(res.data))
      message.success('Parameter Scoring disimpan. Berlaku untuk scoring yang dibuat setelah ini.')
    } catch (err) {
      if (err instanceof ScoringValidasiError) {
        setPesanServer(err.pesan)
      }
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan Parameter Scoring')
    } finally {
      setSaving(false)
    }
  }

  const batalkan = () => {
    if (!tersimpan) return
    setDraft(structuredClone(tersimpan.data))
    setPesanServer([])
  }

  const masalahTab = (key: TabKey) => masalah.filter((m) => m.tab === key)

  const labelTab = (key: TabKey, label: string) => (
    <Space size={6}>
      {label}
      {bisaUbah && masalahTab(key).length > 0 ? <Badge status="error" /> : null}
    </Space>
  )

  const tabAspek = (aspek: Aspek5C, ekstra?: ReactNode) => ({
    key: aspek,
    label: labelTab(aspek, ASPEK_META[aspek].label),
    children: draft ? (
      <Space direction="vertical" size="middle" style={{ width: '100%' }}>
        {bisaUbah ? <DaftarMasalah items={masalahTab(aspek)} /> : null}
        <Petunjuk>{ASPEK_KETERANGAN[aspek]}</Petunjuk>
        <IndikatorTable
          aspek={aspek}
          rows={draft[ASPEK_FIELD[aspek]]}
          readOnly={readOnly}
          onUbah={(fn) => ubah((d) => fn(d[ASPEK_FIELD[aspek]]))}
        />
        <Petunjuk>
          Skala indikator manual yang diisi analis:{' '}
          {[1, 2, 3, 4, 5].map((v) => `${v} ${SKALA_LABEL[v]}`).join(', ')}.
        </Petunjuk>
        {ekstra}
      </Space>
    ) : null,
  })

  const tabs = draft
    ? [
        tabAspek('CHARACTER'),
        tabAspek(
          'CAPACITY',
          <>
            <Title level={5} style={{ margin: 0 }}>
              Ambang skala indikator otomatis
            </Title>
            <AmbangCapacityTable
              ambang={draft.ambangCapacity}
              readOnly={readOnly}
              onUbah={(fn) => ubah((d) => fn(d.ambangCapacity))}
            />
            <Petunjuk>
              Nilai sama dengan atau di bawah ambang pertama mendapat skala 1. Pertumbuhan Aset dan
              Net Profit Margin dalam persen; ISCR dan DSCR dalam kali. Keempat ambang harus naik
              berurutan.
            </Petunjuk>
          </>,
        ),
        tabAspek('CAPITAL'),
        tabAspek('CONDITION'),
        tabAspek(
          'COLLATERAL',
          <>
            <Title level={5} style={{ margin: 0 }}>
              Ambang skala Nilai Agunan terhadap Plafon Kredit
            </Title>
            <AmbangRasioAgunanTable
              ambang={draft.ambangRasioAgunan}
              readOnly={readOnly}
              onUbah={(fn) => ubah((d) => fn(d.ambangRasioAgunan))}
            />
            <Petunjuk>Rasio = nilai likuidasi ÷ usulan plafon kredit (dalam kali).</Petunjuk>
            <Title level={5} style={{ margin: 0 }}>
              Jenis Agunan
            </Title>
            <JenisAgunanTable
              rows={draft.jenisAgunan}
              readOnly={readOnly}
              onUbah={(fn) => ubah((d) => fn(d.jenisAgunan))}
            />
          </>,
        ),
        {
          key: 'REKAP',
          label: labelTab('REKAP', 'Rekap 5C'),
          children: (
            <Space direction="vertical" size="middle" style={{ width: '100%' }}>
              {bisaUbah ? <DaftarMasalah items={masalahTab('REKAP')} /> : null}
              <Title level={5} style={{ margin: 0 }}>
                Bobot Rekap 5C per Skema Kredit dan Pekerjaan
              </Title>
              <BobotRekapTable
                bobot={draft.bobotRekap}
                readOnly={readOnly}
                onUbah={(fn) => ubah((d) => fn(d.bobotRekap))}
              />
              <Petunjuk>Total bobot tiap kolom harus 100%.</Petunjuk>
              <Title level={5} style={{ margin: 0 }}>
                Kategori kelayakan
              </Title>
              <KategoriTable
                batas={draft.batasAtasKategori}
                readOnly={readOnly}
                onUbah={(fn) => ubah((d) => fn(d.batasAtasKategori))}
              />
              <Petunjuk>
                Total skor (maksimal 5) masuk ke kategori pertama yang batas atasnya tidak
                terlampaui.
              </Petunjuk>
              <Form layout="vertical" style={{ maxWidth: 520 }}>
                <Form.Item
                  label="Minimum skor Collateral (Non KTA)"
                  extra="Untuk skema Non KTA, bila skor Collateral di bawah nilai ini, kesimpulan akhir menjadi Tidak layak."
                  validateStatus={
                    draft.minimumCollateral == null ? 'error' : undefined
                  }
                >
                  <InputNumber<number>
                    style={{ width: 160 }}
                    min={0}
                    max={5}
                    step={0.1}
                    precision={2}
                    value={draft.minimumCollateral}
                    disabled={readOnly}
                    onChange={(v) =>
                      ubah((d) => {
                        d.minimumCollateral = v
                      })
                    }
                  />
                </Form.Item>
                <Form.Item
                  label="Faktor pengurang agunan milik pihak lain"
                  extra="Skor Collateral dikurangi persentase ini bila agunan milik pihak lain."
                  validateStatus={
                    draft.faktorPengurangPihakLainPersen == null ? 'error' : undefined
                  }
                >
                  <InputNumber<number>
                    style={{ width: 160 }}
                    min={0}
                    max={100}
                    precision={2}
                    addonAfter="%"
                    value={draft.faktorPengurangPihakLainPersen}
                    disabled={readOnly}
                    onChange={(v) =>
                      ubah((d) => {
                        d.faktorPengurangPihakLainPersen = v
                      })
                    }
                  />
                </Form.Item>
              </Form>
            </Space>
          ),
        },
        {
          key: 'DEFAULT',
          label: labelTab('DEFAULT', 'Default Input'),
          children: (
            <Space direction="vertical" size="middle" style={{ width: '100%' }}>
              {bisaUbah ? <DaftarMasalah items={masalahTab('DEFAULT')} /> : null}
              <Petunjuk>
                Nilai awal saat analis membuat scoring baru. Analis tetap dapat mengubahnya per
                scoring.
              </Petunjuk>
              <Form layout="vertical" style={{ maxWidth: 520 }}>
                <Form.Item
                  label="Nilai likuidasi"
                  extra="Persentase dari hasil taksasi agunan."
                  validateStatus={
                    draft.defaultInput.nilaiLikuidasiPersen == null ? 'error' : undefined
                  }
                >
                  <InputNumber<number>
                    style={{ width: 160 }}
                    min={0}
                    max={100}
                    precision={2}
                    addonAfter="%"
                    value={draft.defaultInput.nilaiLikuidasiPersen}
                    disabled={readOnly}
                    onChange={(v) =>
                      ubah((d) => {
                        d.defaultInput.nilaiLikuidasiPersen = v
                      })
                    }
                  />
                </Form.Item>
                <Form.Item
                  label="Dana tersedia"
                  extra="Persentase dari saldo dana (penghasilan − pengeluaran)."
                  validateStatus={
                    draft.defaultInput.danaTersediaPersen == null ? 'error' : undefined
                  }
                >
                  <InputNumber<number>
                    style={{ width: 160 }}
                    min={0}
                    max={100}
                    precision={2}
                    addonAfter="%"
                    value={draft.defaultInput.danaTersediaPersen}
                    disabled={readOnly}
                    onChange={(v) =>
                      ubah((d) => {
                        d.defaultInput.danaTersediaPersen = v
                      })
                    }
                  />
                </Form.Item>
                <Form.Item
                  label="Jangka waktu"
                  extra="1 sampai 240 bulan."
                  validateStatus={
                    draft.defaultInput.jangkaWaktuBulan == null ? 'error' : undefined
                  }
                >
                  <InputNumber<number>
                    style={{ width: 160 }}
                    min={1}
                    max={240}
                    precision={0}
                    addonAfter="bulan"
                    value={draft.defaultInput.jangkaWaktuBulan}
                    disabled={readOnly}
                    onChange={(v) =>
                      ubah((d) => {
                        d.defaultInput.jangkaWaktuBulan = v
                      })
                    }
                  />
                </Form.Item>
                <Form.Item
                  label="Suku bunga flat per bulan"
                  validateStatus={
                    draft.defaultInput.sukuBungaFlatPerBulanPersen == null ? 'error' : undefined
                  }
                >
                  <InputNumber<number>
                    style={{ width: 160 }}
                    min={0}
                    max={100}
                    step={0.1}
                    precision={4}
                    addonAfter="%"
                    value={draft.defaultInput.sukuBungaFlatPerBulanPersen}
                    disabled={readOnly}
                    onChange={(v) =>
                      ubah((d) => {
                        d.defaultInput.sukuBungaFlatPerBulanPersen = v
                      })
                    }
                  />
                </Form.Item>
              </Form>
            </Space>
          ),
        },
      ]
    : []

  const tombolSimpan = (
    <Button
      type="primary"
      loading={saving}
      disabled={!berubah || masalah.length > 0}
      onClick={() => void simpan()}
    >
      Simpan
    </Button>
  )

  const actions = bisaUbah && draft ? (
    <Space>
      <Button disabled={!berubah || saving} onClick={batalkan}>
        Batalkan perubahan
      </Button>
      {masalah.length > 0 ? (
        <Tooltip title="Perbaiki isian yang ditandai merah sebelum menyimpan">
          <span>{tombolSimpan}</span>
        </Tooltip>
      ) : (
        tombolSimpan
      )}
    </Space>
  ) : null

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Master', to: '/master' },
        { label: 'Parameter Scoring' },
      ]}
      title="Parameter Scoring"
      description="Bobot indikator 5C, ambang skala, jenis agunan, bobot Rekap 5C, dan nilai default Scoring Kredit"
      icon={<FundProjectionScreenOutlined />}
      actions={actions}
    >
      <div className={styles.panel}>
        {loading ? (
          <div style={{ padding: 48, textAlign: 'center' }}>
            <Spin />
          </div>
        ) : loadError || !draft ? (
          <Alert
            type="error"
            showIcon
            message={loadError ?? 'Gagal memuat Parameter Scoring'}
            action={
              <Button size="small" onClick={() => void load()}>
                Muat ulang
              </Button>
            }
          />
        ) : (
          <Space direction="vertical" size="middle" style={{ width: '100%' }}>
            {readOnly ? (
              <Alert
                type="info"
                showIcon
                message="Mode baca saja. Anda tidak memiliki akses menu Master / Parameter Scoring untuk mengubah parameter."
              />
            ) : null}
            <Petunjuk>
              {tersimpan?.updatedAt
                ? `Terakhir diubah oleh ${tersimpan.updatedByName ?? '-'} pada ${dayjs(
                    tersimpan.updatedAt,
                  ).format('D MMMM YYYY HH:mm')}. `
                : 'Belum pernah diubah; memakai nilai bawaan. '}
              Perubahan hanya berlaku untuk scoring yang dibuat setelah disimpan. Scoring yang sudah
              ada tetap memakai salinan parameter saat dibuat.
            </Petunjuk>
            {pesanServer.length > 0 ? (
              <Alert
                type="error"
                showIcon
                closable
                onClose={() => setPesanServer([])}
                message="Parameter Scoring ditolak server"
                description={
                  <ul style={{ margin: 0, paddingLeft: 18 }}>
                    {pesanServer.map((p, i) => (
                      <li key={`${i}-${p.pesan}`}>{p.pesan}</li>
                    ))}
                  </ul>
                }
              />
            ) : null}
            {bisaUbah && masalah.length > 0 ? (
              <Alert
                type="warning"
                showIcon
                message={`Ada ${masalah.length} isian yang perlu diperbaiki sebelum menyimpan. Periksa tab bertanda merah.`}
              />
            ) : null}
            <Tabs activeKey={tab} onChange={(k) => setTab(k as TabKey)} items={tabs} />
          </Space>
        )}
      </div>
    </SettingPageLayout>
  )
}
