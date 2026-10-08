import { useEffect, useState } from 'react'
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
  Tag,
  Typography,
} from 'antd'
import type { MenuProps } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import dayjs, { type Dayjs } from 'dayjs'
import { getTanggalSistem } from '../../api/pembukuan'
import { listUsers } from '../../api/users'
import {
  getLaporanBddJadwal,
  listLaporanBdd,
  type LaporanBddJadwalResponse,
  type LaporanBddListItem,
} from '../../api/laporanBdd'
import {
  AmorFlatPreviewModal,
  type AmorScheduleData,
} from '../../components/pembukuan/AmorFlatPreviewModal'
import {
  exportLaporanBddExcel,
  exportLaporanBddPdf,
} from '../../utils/laporanBddExport'
import styles from './NominatifKredit.module.css'

const { Title } = Typography
const { RangePicker } = DatePicker

/** Laporan hanya menampilkan dokumen AKTIF (parity Inventaris). */
const STATUS_LAPORAN = 'AKTIF'

type FilterValues = {
  tanggalRange?: [Dayjs, Dayjs] | null
  userId?: number | null
  q?: string
}

type UserOption = { value: number; label: string }

function formatRp(n: number | null | undefined) {
  if (n == null || Number.isNaN(n)) return '—'
  return `Rp ${Number(n).toLocaleString('id-ID')}`
}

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
  if (status === 'MENUNGGU_OTOR') return <Tag color="processing">MENUNGGU_OTOR</Tag>
  if (status === 'DITOLAK') return <Tag color="error">DITOLAK</Tag>
  return <Tag>{status}</Tag>
}

function mergeUserOptions(
  prev: UserOption[],
  items: LaporanBddListItem[],
): UserOption[] {
  const map = new Map(prev.map((o) => [o.value, o]))
  for (const row of items) {
    if (row.userId == null) continue
    if (map.has(row.userId)) continue
    map.set(row.userId, { value: row.userId, label: userDisplay(row) })
  }
  return [...map.values()].sort((a, b) => a.label.localeCompare(b.label, 'id'))
}

function buildCoaLabels(j: LaporanBddJadwalResponse): Map<number, string> {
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

function toScheduleData(j: LaporanBddJadwalResponse): AmorScheduleData {
  const nominal = Number(j.nominal)
  const totalJadwal = j.jadwal.reduce((acc, row) => acc + Number(row.nominal ?? 0), 0)
  // BDD: tidak ada residual Rp1 (penyisihan = 0); Σ jadwal harus = nominal.
  const penyisihanAsetAktif = 0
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
 * Laporan BDD — 1 baris = 1 dokumen (tanpa No Inventaris / id internal / tab jenis).
 */
export function LaporanBddPage() {
  const { message } = App.useApp()
  const [form] = Form.useForm<FilterValues>()
  const [rows, setRows] = useState<LaporanBddListItem[]>([])
  const [tanggalSistem, setTanggalSistem] = useState<string | null>(null)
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
  const [jadwalMode, setJadwalMode] = useState<'preview' | 'live'>('live')

  const load = async (values?: FilterValues) => {
    setLoading(true)
    setLoadError(null)
    try {
      const v = values ?? form.getFieldsValue()
      let range = v.tanggalRange
      let tglSistem = tanggalSistem

      if (!range?.[0] || !range?.[1]) {
        const st = await getTanggalSistem()
        tglSistem = st.tanggalSistem
        const d = dayjs(st.tanggalSistem)
        range = [d, d]
        form.setFieldsValue({ tanggalRange: range })
        setTanggalSistem(st.tanggalSistem)
      }

      const data = await listLaporanBdd({
        from: range[0].format('YYYY-MM-DD'),
        to: range[1].format('YYYY-MM-DD'),
        status: STATUS_LAPORAN,
        userId: v.userId ?? undefined,
        q: v.q,
      })
      setTanggalSistem(data.tanggalSistem || tglSistem)
      setRows(data.items)
      setUserOptions((prev) => mergeUserOptions(prev, data.items))
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Gagal memuat laporan BDD'
      setLoadError(msg)
      setRows([])
      message.error(msg)
    } finally {
      setLoading(false)
    }
  }

  const resetFilters = async () => {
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
    const d = dayjs(tgl)
    const next: FilterValues = {
      tanggalRange: [d, d],
      userId: null,
      q: undefined,
    }
    form.setFieldsValue(next)
    void load(next)
  }

  const openJadwal = async (row: LaporanBddListItem) => {
    setJadwalOpen(true)
    setJadwalLoading(true)
    setJadwalData(null)
    setJadwalError(null)
    setJadwalCoaLabels(undefined)
    setJadwalKeterangan(row.keterangan)
    setJadwalMode(row.status === 'MENUNGGU_OTOR' ? 'preview' : 'live')
    try {
      const res = await getLaporanBddJadwal(row.id)
      setJadwalData(toScheduleData(res))
      setJadwalCoaLabels(buildCoaLabels(res))
      setJadwalKeterangan(res.keterangan ?? row.keterangan)
      setJadwalMode(res.status === 'MENUNGGU_OTOR' ? 'preview' : 'live')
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
    void (async () => {
      setBootstrapping(true)
      try {
        const st = await getTanggalSistem()
        const d = dayjs(st.tanggalSistem)
        setTanggalSistem(st.tanggalSistem)
        form.setFieldsValue({ tanggalRange: [d, d] })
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

      await load()
      setBootstrapping(false)
    })()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const buildExportMeta = () => {
    const v = form.getFieldsValue()
    const range = v.tanggalRange
    const from = range?.[0]?.format('YYYY-MM-DD') ?? tanggalSistem ?? ''
    const to = range?.[1]?.format('YYYY-MM-DD') ?? tanggalSistem ?? ''
    const userOpt = userOptions.find((o) => o.value === v.userId)
    return {
      tanggalSistem: tanggalSistem ?? '',
      from,
      to,
      statusLabel: STATUS_LAPORAN,
      userLabel: userOpt?.label ?? null,
      q: v.q ?? null,
    }
  }

  const exportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      onClick: () => {
        if (!rows.length) {
          message.warning('Tidak ada data untuk diekspor')
          return
        }
        try {
          exportLaporanBddExcel(rows, buildExportMeta())
          message.success('Excel laporan BDD berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export Excel')
        }
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      onClick: () => {
        if (!rows.length) {
          message.warning('Tidak ada data untuk diekspor')
          return
        }
        try {
          exportLaporanBddPdf(rows, buildExportMeta())
          message.success('PDF laporan BDD berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export PDF')
        }
      },
    },
  ]

  const columns: ColumnsType<LaporanBddListItem> = [
    {
      title: 'No',
      width: 48,
      align: 'center',
      fixed: 'left',
      render: (_v, _r, index) => index + 1,
    },
    {
      title: 'Tanggal Set',
      dataIndex: 'tanggalSet',
      width: 110,
      fixed: 'left',
      render: (v: string) => formatDateId(v),
    },
    {
      title: 'Keterangan',
      dataIndex: 'keterangan',
      width: 220,
      ellipsis: true,
      render: (v: string | null) => v?.trim() || '—',
    },
    {
      title: 'Nominal',
      dataIndex: 'nominal',
      width: 130,
      align: 'right',
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Tenor',
      dataIndex: 'jangkaWaktuBulan',
      width: 72,
      align: 'center',
      render: (v: number) => `${v} bln`,
    },
    {
      title: 'Mode Amor',
      width: 88,
      align: 'center',
      render: () => <Tag color="blue">Flat</Tag>,
    },
    {
      title: 'Amor Mulai',
      dataIndex: 'amorMulaiLabel',
      width: 140,
      ellipsis: true,
      render: (v: string, row) => v?.trim() || row.amorMulai || '—',
    },
    {
      title: 'JTO Awal',
      dataIndex: 'jtoAwal',
      width: 110,
      render: (v: string | null) => formatDateId(v),
    },
    {
      title: 'JTO Akhir',
      dataIndex: 'jtoAkhir',
      width: 110,
      render: (v: string | null) => formatDateId(v),
    },
    {
      title: 'Pair 1 Debet',
      width: 160,
      ellipsis: true,
      render: (_, row) =>
        coaDisplay(row.coaPair1DebetKode, row.coaPair1DebetNama, row.coaPair1DebetId),
    },
    {
      title: 'Pair 1 Kredit',
      width: 160,
      ellipsis: true,
      render: (_, row) =>
        coaDisplay(row.coaPair1KreditKode, row.coaPair1KreditNama, row.coaPair1KreditId),
    },
    {
      title: 'Pair 2 Debet',
      width: 160,
      ellipsis: true,
      render: (_, row) =>
        coaDisplay(row.coaPair2DebetKode, row.coaPair2DebetNama, row.coaPair2DebetId),
    },
    {
      title: 'Pair 2 Kredit',
      width: 160,
      ellipsis: true,
      render: (_, row) =>
        coaDisplay(row.coaPair2KreditKode, row.coaPair2KreditNama, row.coaPair2KreditId),
    },
    {
      title: 'Status',
      dataIndex: 'status',
      width: 110,
      align: 'center',
      render: (v: string) => statusDokumenTag(v),
    },
    {
      title: 'Progress',
      width: 150,
      align: 'center',
      render: (_, row) => `bulan ke-${row.bulanKe} / ${row.jangkaWaktuBulan}`,
    },
    {
      title: 'Sudah Diamor',
      dataIndex: 'sudahDiamor',
      width: 130,
      align: 'right',
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Sisa',
      dataIndex: 'sisa',
      width: 130,
      align: 'right',
      render: (v: number) => formatRp(v),
    },
    {
      title: 'User',
      width: 160,
      ellipsis: true,
      render: (_, row) => userDisplay(row),
    },
    {
      title: 'Aksi',
      fixed: 'right',
      width: 140,
      render: (_, row) => (
        <Button
          type="link"
          size="small"
          className={styles.detailLink}
          onClick={(e) => {
            e.stopPropagation()
            void openJadwal(row)
          }}
        >
          Jadwal
        </Button>
      ),
    },
  ]

  const busy = loading || bootstrapping

  return (
    <div className={styles.page}>
      <div className={styles.header}>
        <div>
          <Title level={3} className={styles.title}>
            Laporan BDD
          </Title>
          <p className={styles.subtitle}>
            Satu baris = satu dokumen Biaya Dibayar Di Muka berstatus AKTIF. Filter tanggal set
            (default hari sistem). Identitas dokumen: keterangan + user + tanggal set. Klik
            Jadwal untuk melihat jadwal amortisasi tersimpan.
          </p>
        </div>
        <Dropdown menu={{ items: exportMenu }} placement="bottomRight">
          <Button type="primary">Export</Button>
        </Dropdown>
      </div>

      <Alert
        type="info"
        showIcon
        className={styles.posisiAlert}
        message={
          tanggalSistem
            ? `Tanggal sistem: ${formatDateId(tanggalSistem)}`
            : busy
              ? 'Memuat tanggal sistem…'
              : 'Tanggal sistem belum tersedia'
        }
        description={`${rows.length} dokumen AKTIF sesuai filter.`}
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

      <div className={styles.filterCard}>
        <Form form={form} layout="vertical" onFinish={(v) => void load(v)}>
          <div className={styles.filterGrid}>
            <Form.Item
              name="tanggalRange"
              label="Tanggal Set"
              className={styles.filterItemWide}
              rules={[{ required: true, message: 'Rentang tanggal wajib diisi' }]}
            >
              <RangePicker format="DD/MM/YYYY" style={{ width: '100%' }} allowClear={false} />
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
                placeholder="Keterangan"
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

      <div className={styles.tableCard}>
        <Table
          rowKey="id"
          loading={busy}
          columns={columns}
          dataSource={rows}
          scroll={{ x: 2500 }}
          size="middle"
          locale={{
            emptyText: loadError
              ? 'Data tidak dapat ditampilkan'
              : 'Tidak ada dokumen BDD sesuai filter',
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
        title="Jadwal Amortisasi BDD"
        loading={jadwalLoading}
        data={jadwalData}
        error={jadwalError}
        coaLabels={jadwalCoaLabels}
        keterangan={jadwalKeterangan}
        mode={jadwalMode}
        onClose={() => {
          setJadwalOpen(false)
          setJadwalData(null)
          setJadwalError(null)
        }}
      />
    </div>
  )
}
