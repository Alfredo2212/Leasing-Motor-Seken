import { useEffect, useMemo, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import {
  Alert,
  App,
  Button,
  DatePicker,
  Dropdown,
  Form,
  Input,
  Select,
  Space,
  Table,
  Tabs,
  Tag,
  Typography,
} from 'antd'
import type { MenuProps } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import dayjs, { type Dayjs } from 'dayjs'
import { getTanggalSistem } from '../../api/pembukuan'
import { listUsers } from '../../api/users'
import {
  getLaporanInventarisJadwal,
  listLaporanInventaris,
  type LaporanInventarisJadwalResponse,
  type LaporanInventarisListItem,
} from '../../api/laporanInventaris'
import type { InventarisJenis } from '../../api/pembukuanAmor'
import {
  AmorFlatPreviewModal,
  type AmorScheduleData,
} from '../../components/pembukuan/AmorFlatPreviewModal'
import { CabangFilterSelect } from '../../components/CabangFilterSelect'
import { useCabangFilter } from '../../hooks/useCabangFilter'
import { useLaporanColumnPrefs } from '../../hooks/useLaporanColumnPrefs'
import type { ResolvedReportColumn } from '../../reportColumns'
import {
  exportLaporanInventarisExcel,
  exportLaporanInventarisPdf,
} from '../../utils/laporanInventarisExport'
import journalDenseStyles from '../../components/table/journalDenseTable.module.css'
import { formatRp } from '../../utils/formatMoney'
import styles from './NominatifKredit.module.css'

const COLUMN_WIDTHS: Record<string, number> = {
  cabang: 72,
  no: 48,
  nomorInventaris: 120,
  tanggalSet: 110,
  keterangan: 200,
  nilaiPengadaan: 150,
  susut: 150,
  susutAkhir: 150,
  tenor: 72,
  modeAmor: 88,
  amorMulai: 140,
  jtoAwal: 110,
  jtoAkhir: 110,
  pair1Debet: 160,
  pair1Kredit: 160,
  pair2Debet: 160,
  pair2Kredit: 160,
  status: 90,
  progress: 150,
  akumulasi: 150,
  sisaNilai: 150,
  user: 160,
  otor: 110,
  aksi: 140,
}

const { Title } = Typography

const TAB_TO_URL: Record<InventarisJenis, string> = {
  BERWUJUD: 'berwujud',
  TIDAK_BERWUJUD: 'tidak-berwujud',
}

function jenisFromUrl(tab: string | null): InventarisJenis {
  if (tab === 'tidak-berwujud') return 'TIDAK_BERWUJUD'
  return 'BERWUJUD'
}

/** Default filter status UI. SEMUA = omit param API. */
const STATUS_DEFAULT = 'AKTIF'
const STATUS_SEMUA = 'SEMUA'

const STATUS_OPTIONS = [
  { value: 'AKTIF', label: 'Aktif' },
  { value: 'SELESAI', label: 'Selesai' },
  { value: STATUS_SEMUA, label: 'Semua' },
]

type FilterValues = {
  posisi?: Dayjs | null
  status?: string
  userId?: number | null
  q?: string
}

type UserOption = { value: number; label: string }

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '—'
  const [y, m, d] = iso.split('-')
  if (!y || !m || !d) return iso
  return `${d}/${m}/${y}`
}

function coaDisplay(
  kode: string | null | undefined,
  nama: string | null | undefined,
  id?: number | null,
) {
  const k = kode?.trim()
  const n = nama?.trim()
  if (k && n) return `${k}—${n}`
  if (k) return k
  if (n) return n
  if (id != null) return `COA #${id}`
  return '—'
}

function userDisplay(row: {
  userNama?: string | null
  userUsername?: string | null
  userId?: number | null
}) {
  const nama = row.userNama?.trim()
  const username = row.userUsername?.trim()
  if (nama && username) return `${nama} (${username})`
  return nama || username || (row.userId != null ? `#${row.userId}` : '—')
}

function statusDokumenTag(status: string) {
  if (status === 'AKTIF') return <Tag color="success">AKTIF</Tag>
  if (status === 'SELESAI') return <Tag color="default">SELESAI</Tag>
  return <Tag>{status}</Tag>
}

function statusFilterLabel(status: string | undefined) {
  if (status === 'AKTIF') return 'Aktif'
  if (status === 'SELESAI') return 'Selesai'
  return 'Semua'
}

/** Map UI status → API param (SEMUA / blank → omit). */
function statusToApiParam(status: string | undefined): string | undefined {
  const v = (status ?? STATUS_DEFAULT).trim()
  if (!v || v === STATUS_SEMUA) return undefined
  return v
}

function mergeUserOptions(
  prev: UserOption[],
  items: LaporanInventarisListItem[],
): UserOption[] {
  const map = new Map(prev.map((o) => [o.value, o]))
  for (const row of items) {
    if (row.userId == null) continue
    if (map.has(row.userId)) continue
    map.set(row.userId, { value: row.userId, label: userDisplay(row) })
  }
  return [...map.values()].sort((a, b) => a.label.localeCompare(b.label, 'id'))
}

function jenisLabel(jenis: InventarisJenis) {
  return jenis === 'BERWUJUD' ? 'Berwujud' : 'Tidak Berwujud'
}

function buildInventarisColumnMap(
  onOpenJadwal: (row: LaporanInventarisListItem) => void,
): Record<string, ColumnsType<LaporanInventarisListItem>[number]> {
  return {
    cabang: {
      title: 'Cabang',
      key: 'cabang',
      dataIndex: 'kodeCabang',
      width: 72,
      fixed: 'left',
      render: (v: string | null | undefined) => v?.trim() || '—',
    },
    no: {
      title: 'No',
      key: 'no',
      width: 48,
      align: 'center',
      fixed: 'left',
      render: (_v, _r, index) => index + 1,
    },
    nomorInventaris: {
      title: 'No Inventaris',
      key: 'nomorInventaris',
      dataIndex: 'nomorInventaris',
      width: 120,
      fixed: 'left',
      render: (v: string | null) => v?.trim() || '—',
    },
    tanggalSet: {
      title: 'Tanggal Set',
      key: 'tanggalSet',
      dataIndex: 'tanggalSet',
      width: 110,
      render: (v: string) => formatDateId(v),
    },
    keterangan: {
      title: 'Keterangan',
      key: 'keterangan',
      dataIndex: 'keterangan',
      width: 200,
      ellipsis: true,
      render: (v: string | null) => v?.trim() || '—',
    },
    nilaiPengadaan: {
      title: 'Nilai Pengadaan',
      key: 'nilaiPengadaan',
      dataIndex: 'nominal',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    susut: {
      title: 'Susut',
      key: 'susut',
      dataIndex: 'susut',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number | null) => formatRp(v),
    },
    susutAkhir: {
      title: 'Susut Akhir',
      key: 'susutAkhir',
      dataIndex: 'susutAkhir',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number | null) => formatRp(v),
    },
    tenor: {
      title: 'Tenor',
      key: 'tenor',
      dataIndex: 'jangkaWaktuBulan',
      width: 72,
      align: 'center',
      render: (v: number) => `${v} bln`,
    },
    modeAmor: {
      title: 'Mode Amor',
      key: 'modeAmor',
      width: 88,
      align: 'center',
      render: () => <Tag color="blue">Flat</Tag>,
    },
    amorMulai: {
      title: 'Amor Mulai',
      key: 'amorMulai',
      dataIndex: 'amorMulaiLabel',
      width: 140,
      ellipsis: true,
      render: (v: string, row) => v?.trim() || row.amorMulai || '—',
    },
    jtoAwal: {
      title: 'JTO Awal',
      key: 'jtoAwal',
      dataIndex: 'jtoAwal',
      width: 110,
      render: (v: string | null) => formatDateId(v),
    },
    jtoAkhir: {
      title: 'JTO Akhir',
      key: 'jtoAkhir',
      dataIndex: 'jtoAkhir',
      width: 110,
      render: (v: string | null) => formatDateId(v),
    },
    pair1Debet: {
      title: 'Pair 1 Debet',
      key: 'pair1Debet',
      width: 160,
      ellipsis: true,
      render: (_, row) =>
        coaDisplay(row.coaPair1DebetKode, row.coaPair1DebetNama, row.coaPair1DebetId),
    },
    pair1Kredit: {
      title: 'Pair 1 Kredit',
      key: 'pair1Kredit',
      width: 160,
      ellipsis: true,
      render: (_, row) =>
        coaDisplay(row.coaPair1KreditKode, row.coaPair1KreditNama, row.coaPair1KreditId),
    },
    pair2Debet: {
      title: 'Pair 2 Debet',
      key: 'pair2Debet',
      width: 160,
      ellipsis: true,
      render: (_, row) =>
        coaDisplay(row.coaPair2DebetKode, row.coaPair2DebetNama, row.coaPair2DebetId),
    },
    pair2Kredit: {
      title: 'Pair 2 Kredit',
      key: 'pair2Kredit',
      width: 160,
      ellipsis: true,
      render: (_, row) =>
        coaDisplay(row.coaPair2KreditKode, row.coaPair2KreditNama, row.coaPair2KreditId),
    },
    status: {
      title: 'Status',
      key: 'status',
      dataIndex: 'status',
      width: 90,
      align: 'center',
      render: (v: string) => statusDokumenTag(v),
    },
    progress: {
      title: 'Progress',
      key: 'progress',
      width: 150,
      align: 'center',
      render: (_, row) => `bulan ke-${row.bulanKe} / ${row.jangkaWaktuBulan}`,
    },
    akumulasi: {
      title: 'Akumulasi',
      key: 'akumulasi',
      dataIndex: 'sudahDiamor',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    sisaNilai: {
      title: 'Sisa Nilai',
      key: 'sisaNilai',
      dataIndex: 'sisa',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    user: {
      title: 'User',
      key: 'user',
      width: 160,
      ellipsis: true,
      render: (_, row) => userDisplay(row),
    },
    otor: {
      title: 'Otor',
      key: 'otor',
      width: 110,
      ellipsis: true,
      render: (_, row) => row.otorUsername?.trim() || '-',
    },
    aksi: {
      title: 'Aksi',
      key: 'aksi',
      fixed: 'right',
      width: 140,
      render: (_, row) => (
        <Button
          type="link"
          size="small"
          className={styles.detailLink}
          onClick={(e) => {
            e.stopPropagation()
            void onOpenJadwal(row)
          }}
        >
          Jadwal
        </Button>
      ),
    },
  }
}

function columnsFromPrefs(
  defs: ResolvedReportColumn[],
  onOpenJadwal: (row: LaporanInventarisListItem) => void,
  showKolomCabang: boolean,
): ColumnsType<LaporanInventarisListItem> {
  const map = buildInventarisColumnMap(onOpenJadwal)
  const fromPrefs = defs
    .map((d) => {
      const col = map[d.key]
      if (!col) return null
      return { ...col, title: d.label }
    })
    .filter(Boolean) as ColumnsType<LaporanInventarisListItem>
  if (showKolomCabang && map.cabang) {
    return [map.cabang, ...fromPrefs]
  }
  return fromPrefs
}

function buildCoaLabels(j: LaporanInventarisJadwalResponse): Map<number, string> {
  const map = new Map<number, string>()
  const add = (
    id: number | null | undefined,
    kode: string | null | undefined,
    nama: string | null | undefined,
  ) => {
    if (id == null) return
    map.set(id, coaDisplay(kode, nama, id))
  }
  add(j.coaPair1DebetId, j.coaPair1DebetKode, j.coaPair1DebetNama)
  add(j.coaPair1KreditId, j.coaPair1KreditKode, j.coaPair1KreditNama)
  add(j.coaPair2DebetId, j.coaPair2DebetKode, j.coaPair2DebetNama)
  add(j.coaPair2KreditId, j.coaPair2KreditKode, j.coaPair2KreditNama)
  return map
}

function toScheduleData(j: LaporanInventarisJadwalResponse): AmorScheduleData {
  const nominal = Number(j.nominal)
  const totalJadwal = j.jadwal.reduce((acc, row) => acc + Number(row.nominal ?? 0), 0)
  // Inventaris flat: Σ jadwal = nominal − Rp1 (penyisihan aset aktif); sama seperti dry-run preview.
  const penyisihanAsetAktif = 1
  return {
    tanggalSet: j.tanggalSet,
    amorMulai: j.amorMulai,
    modeAmor: j.modeAmor || 'FLAT',
    nominal,
    jangkaWaktuBulan: j.jangkaWaktuBulan,
    totalJadwal,
    penyisihanAsetAktif,
    seimbang: totalJadwal === nominal - penyisihanAsetAktif,
    coaPair1DebetId: j.coaPair1DebetId ?? 0,
    coaPair1KreditId: j.coaPair1KreditId ?? 0,
    coaPair2DebetId: j.coaPair2DebetId ?? 0,
    coaPair2KreditId: j.coaPair2KreditId ?? 0,
    bulanKe: j.bulanKe,
    sudahDiamor: Number(j.sudahDiamor),
    sisa: Number(j.sisa),
    jadwal: j.jadwal.map((row) => ({
      noBulan: row.noBulan,
      tglJatuhTempo: row.tglJatuhTempo,
      nominal: Number(row.nominal),
      status: row.status,
      postedAt: row.postedAt,
      journalEntryId: row.journalEntryId,
    })),
  }
}

/**
 * Laporan Inventaris — 1 baris = 1 dokumen (tab Berwujud / Tidak Berwujud), as-of posisi tanggal.
 */
export function LaporanInventarisPage() {
  const { message } = App.useApp()
  const [searchParams, setSearchParams] = useSearchParams()
  const cabangFilter = useCabangFilter()
  const {
    tableColumns: prefCols,
    reload: reloadPrefs,
    resolveExport,
  } = useLaporanColumnPrefs('INVENTARIS')
  const [form] = Form.useForm<FilterValues>()
  const initialTab = jenisFromUrl(searchParams.get('tab'))
  const [jenis, setJenis] = useState<InventarisJenis>(initialTab)
  const initialLoadDone = useRef(false)
  const [rows, setRows] = useState<LaporanInventarisListItem[]>([])
  const [tanggalSistem, setTanggalSistem] = useState<string | null>(null)
  const [posisiAktif, setPosisiAktif] = useState<string | null>(null)
  const [userOptions, setUserOptions] = useState<UserOption[]>([])
  const [loading, setLoading] = useState(false)
  const [bootstrapping, setBootstrapping] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null)

  const [jadwalOpen, setJadwalOpen] = useState(false)
  const [jadwalLoading, setJadwalLoading] = useState(false)
  const [jadwalData, setJadwalData] = useState<AmorScheduleData | null>(null)
  const [jadwalError, setJadwalError] = useState<string | null>(null)
  const [jadwalCoaLabels, setJadwalCoaLabels] = useState<Map<number, string> | undefined>()
  const [jadwalKeterangan, setJadwalKeterangan] = useState<string | null>(null)
  const [jadwalTitle, setJadwalTitle] = useState('Jadwal Amortisasi Inventaris')

  const statusFilter = Form.useWatch('status', form) ?? STATUS_DEFAULT

  const syncTabUrl = (nextJenis: InventarisJenis) => {
    const tab = TAB_TO_URL[nextJenis]
    setSearchParams(
      (prev) => {
        const p = new URLSearchParams(prev)
        p.set('tab', tab)
        return p
      },
      { replace: true },
    )
  }

  const load = async (
    values?: FilterValues,
    nextJenis?: InventarisJenis,
    cabang?: string | null,
  ) => {
    if (cabangFilter.empty) {
      setRows([])
      return
    }
    const activeCabang = cabang ?? cabangFilter.cabang
    if (!activeCabang) return
    setLoading(true)
    setLoadError(null)
    const activeJenis = nextJenis ?? jenis
    try {
      const v = values ?? form.getFieldsValue()
      let posisi = v.posisi
      let tglSistem = tanggalSistem

      if (!posisi) {
        const st = await getTanggalSistem()
        tglSistem = st.tanggalSistem
        posisi = dayjs(st.tanggalSistem)
        form.setFieldsValue({ posisi, status: v.status ?? STATUS_DEFAULT })
        setTanggalSistem(st.tanggalSistem)
      }

      const data = await listLaporanInventaris({
        posisi: posisi.format('YYYY-MM-DD'),
        jenis: activeJenis,
        cabang: activeCabang,
        status: statusToApiParam(v.status),
        userId: v.userId ?? undefined,
        q: v.q,
      })
      setTanggalSistem(data.tanggalSistem || tglSistem)
      setPosisiAktif(data.posisi || posisi.format('YYYY-MM-DD'))
      setRows(data.items)
      setUserOptions((prev) => mergeUserOptions(prev, data.items))
    } catch (err) {
      const msg =
        err instanceof Error ? err.message : 'Gagal memuat laporan inventaris'
      setLoadError(msg)
      setRows([])
      message.error(msg)
    } finally {
      setLoading(false)
    }
  }

  const resetFilters = async () => {
    cabangFilter.resetCabang()
    let tgl = tanggalSistem
    try {
      if (!tgl) {
        const st = await getTanggalSistem()
        tgl = st.tanggalSistem
        setTanggalSistem(tgl)
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat tanggal sistem')
      return
    }
    const next: FilterValues = {
      posisi: dayjs(tgl),
      status: STATUS_DEFAULT,
      userId: null,
      q: undefined,
    }
    form.setFieldsValue(next)
    const cab =
      cabangFilter.scope?.defaultCabang &&
      cabangFilter.options.some((o) => o.value === cabangFilter.scope?.defaultCabang)
        ? cabangFilter.scope.defaultCabang
        : cabangFilter.cabang
    void load(next, undefined, cab)
  }

  const openJadwal = async (row: LaporanInventarisListItem) => {
    setJadwalOpen(true)
    setJadwalLoading(true)
    setJadwalData(null)
    setJadwalError(null)
    setJadwalCoaLabels(undefined)
    setJadwalKeterangan(row.keterangan)
    const no = row.nomorInventaris?.trim() || '—'
    const rowJenis =
      row.jenis === 'TIDAK_BERWUJUD' ? 'TIDAK_BERWUJUD' : ('BERWUJUD' as InventarisJenis)
    setJadwalTitle(`Jadwal Amortisasi — ${no} (${jenisLabel(rowJenis)})`)
    try {
      const res = await getLaporanInventarisJadwal(row.id)
      setJadwalData(toScheduleData(res))
      setJadwalCoaLabels(buildCoaLabels(res))
      setJadwalKeterangan(res.keterangan ?? row.keterangan)
    } catch (err) {
      const msg =
        err instanceof Error ? err.message : 'Gagal memuat jadwal amortisasi'
      setJadwalError(msg)
      message.error(msg)
      // Biarkan modal terbuka agar Alert error terlihat (bukan flash close).
    } finally {
      setJadwalLoading(false)
    }
  }

  useEffect(() => {
    if (cabangFilter.loading) return
    void (async () => {
      setBootstrapping(true)
      try {
        const st = await getTanggalSistem()
        setTanggalSistem(st.tanggalSistem)
        form.setFieldsValue({
          posisi: dayjs(st.tanggalSistem),
          status: STATUS_DEFAULT,
        })
      } catch (err) {
        message.error(err instanceof Error ? err.message : 'Gagal memuat tanggal sistem')
      }

      try {
        const users = await listUsers({ status: 'ALL' })
        setUserOptions(
          users
            .map((u) => ({
              value: u.id,
              label: u.fullName?.trim()
                ? `${u.fullName} (${u.username})`
                : u.username,
            }))
            .sort((a, b) => a.label.localeCompare(b.label, 'id')),
        )
      } catch {
        /* fallback: distinct user dari hasil list */
      }

      syncTabUrl(initialTab)
      if (!cabangFilter.empty && cabangFilter.cabang) {
        await load(undefined, initialTab, cabangFilter.cabang)
      }
      initialLoadDone.current = true
      setBootstrapping(false)
    })()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [cabangFilter.loading])

  useEffect(() => {
    if (!initialLoadDone.current || cabangFilter.loading) return
    if (cabangFilter.empty) {
      setRows([])
      return
    }
    if (cabangFilter.cabang) {
      void load(undefined, undefined, cabangFilter.cabang)
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [cabangFilter.cabang, cabangFilter.empty, cabangFilter.loading])

  const buildExportMeta = () => {
    const v = form.getFieldsValue()
    const posisiIso =
      v.posisi?.format('YYYY-MM-DD') ?? posisiAktif ?? tanggalSistem ?? ''
    const userOpt = userOptions.find((o) => o.value === v.userId)
    return {
      tanggalSistem: tanggalSistem ?? '',
      posisi: posisiIso,
      jenis,
      cabang: cabangFilter.cabang ?? '001',
      statusLabel: statusFilterLabel(v.status),
      userLabel: userOpt?.label ?? null,
      q: v.q ?? null,
    }
  }

  const exportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      onClick: async () => {
        if (!rows.length) {
          message.warning('Tidak ada data untuk diekspor')
          return
        }
        try {
          const latest = await reloadPrefs()
          await exportLaporanInventarisExcel(
            rows,
            buildExportMeta(),
            resolveExport(latest),
          )
          message.success('Excel laporan inventaris berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export Excel')
        }
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      onClick: async () => {
        if (!rows.length) {
          message.warning('Tidak ada data untuk diekspor')
          return
        }
        try {
          const latest = await reloadPrefs()
          await exportLaporanInventarisPdf(
            rows,
            buildExportMeta(),
            resolveExport(latest),
          )
          message.success('PDF laporan inventaris berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export PDF')
        }
      },
    },
  ]

  const columns: ColumnsType<LaporanInventarisListItem> = useMemo(
    () => columnsFromPrefs(prefCols, openJadwal, cabangFilter.showKolomCabang),
    [prefCols, cabangFilter.showKolomCabang],
  )

  const scrollX = useMemo(
    () =>
      Math.max(
        800,
        prefCols.reduce((sum, c) => sum + (COLUMN_WIDTHS[c.key] ?? 140), 0) +
          (cabangFilter.showKolomCabang ? COLUMN_WIDTHS.cabang : 0),
      ),
    [prefCols, cabangFilter.showKolomCabang],
  )

  const busy = loading || bootstrapping || cabangFilter.loading

  return (
    <div className={styles.page}>
      <div className={styles.header}>
        <div>
          <Title level={3} className={styles.title}>
            Laporan Inventaris
          </Title>
          <p className={styles.subtitle}>
            Satu baris = satu dokumen inventaris pada posisi tanggal. Menampilkan inventaris
            dengan tanggal set ≤ posisi; akumulasi, sisa nilai, dan progress dihitung as-of
            posisi tersebut. Klik Jadwal untuk melihat jadwal amortisasi tersimpan.
          </p>
        </div>
        <Dropdown menu={{ items: exportMenu }} placement="bottomRight">
          <Button type="primary" disabled={cabangFilter.empty}>
            Export
          </Button>
        </Dropdown>
      </div>

      {cabangFilter.empty ? (
        <Alert
          type="warning"
          showIcon
          className={styles.errorAlert}
          message={cabangFilter.emptyMessage}
        />
      ) : null}

      <Tabs
        activeKey={jenis}
        onChange={(key) => {
          const next = key as InventarisJenis
          setJenis(next)
          syncTabUrl(next)
          void load(undefined, next, cabangFilter.cabang)
        }}
        items={[
          { key: 'BERWUJUD', label: 'Berwujud' },
          { key: 'TIDAK_BERWUJUD', label: 'Tidak Berwujud' },
        ]}
        style={{ marginBottom: 8 }}
      />

      <Alert
        type="info"
        showIcon
        className={styles.posisiAlert}
        message={
          tanggalSistem
            ? `Tanggal sistem: ${formatDateId(tanggalSistem)} · Tab: ${jenisLabel(jenis)}${
                posisiAktif ? ` · Posisi: ${formatDateId(posisiAktif)}` : ''
              }`
            : busy
              ? 'Memuat tanggal sistem…'
              : 'Tanggal sistem belum tersedia'
        }
        description={`${rows.length} dokumen (${statusFilterLabel(statusFilter)}) sesuai filter posisi tanggal — bukan hanya yang dibuat di tanggal tersebut.`}
      />

      {loadError ? (
        <Alert
          type="error"
          showIcon
          className={styles.errorAlert}
          message="Gagal memuat data"
          description={loadError}
          action={
            <Button size="small" onClick={() => void load()}>
              Coba lagi
            </Button>
          }
        />
      ) : null}

      {!cabangFilter.empty ? (
      <div className={styles.filterCard}>
        <Form form={form} layout="vertical" onFinish={(v) => void load(v)}>
          <div className={styles.filterGrid}>
            <Form.Item label="Cabang" className={styles.filterItem}>
              <CabangFilterSelect
                value={cabangFilter.cabang}
                options={cabangFilter.options}
                loading={cabangFilter.loading}
                onChange={(kode) => cabangFilter.setCabang(kode)}
              />
            </Form.Item>
            <Form.Item
              name="posisi"
              label="Posisi Tanggal"
              className={styles.filterItem}
              rules={[{ required: true, message: 'Posisi tanggal wajib diisi' }]}
            >
              <DatePicker format="DD/MM/YYYY" style={{ width: '100%' }} allowClear={false} />
            </Form.Item>
            <Form.Item
              name="status"
              label="Status"
              className={styles.filterItem}
              initialValue={STATUS_DEFAULT}
            >
              <Select options={STATUS_OPTIONS} />
            </Form.Item>
            <Form.Item name="userId" label="User" className={styles.filterItem}>
              <Select
                allowClear
                showSearch
                optionFilterProp="label"
                placeholder="Semua user"
                options={userOptions}
              />
            </Form.Item>
            <Form.Item name="q" label="Cari" className={styles.filterItemWide}>
              <Input
                allowClear
                placeholder="No. inventaris / keterangan"
                onPressEnter={() => form.submit()}
              />
            </Form.Item>
            <Form.Item label=" " className={styles.filterActions}>
              <Space>
                <Button type="primary" htmlType="submit" loading={busy}>
                  Cari
                </Button>
                <Button onClick={() => void resetFilters()}>Reset</Button>
              </Space>
            </Form.Item>
          </div>
        </Form>
      </div>
      ) : null}

      <div className={styles.tableCard}>
        <Table
          rowKey="id"
          loading={busy}
          columns={columns}
          dataSource={rows}
          scroll={{ x: scrollX }}
          size="middle"
          locale={{
            emptyText: loadError
              ? 'Data tidak dapat ditampilkan'
              : 'Tidak ada dokumen inventaris sesuai filter',
          }}
          pagination={{
            showSizeChanger: true,
            showTotal: (total, range) => `${range[0]}–${range[1]} dari ${total} data`,
            defaultPageSize: 20,
            pageSizeOptions: ['10', '20', '50', '100'],
          }}
        />
      </div>

      <AmorFlatPreviewModal
        open={jadwalOpen}
        title={jadwalTitle}
        loading={jadwalLoading}
        data={jadwalData}
        error={jadwalError}
        coaLabels={jadwalCoaLabels}
        keterangan={jadwalKeterangan}
        mode="live"
        onClose={() => {
          setJadwalOpen(false)
          setJadwalData(null)
          setJadwalError(null)
        }}
      />
    </div>
  )
}
