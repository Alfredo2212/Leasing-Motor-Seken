import { Button, DatePicker, Form, Input, Select, Space } from 'antd'
import dayjs, { type Dayjs } from 'dayjs'
import { useEffect, useRef } from 'react'
import type { OtorisasiListQuery } from '../../api/otorisasi'
import { useBusinessDay } from '../../businessDay/BusinessDayContext'
import { jenisOtorisasiLabel } from './otorisasiUi'
import styles from './OtorisasiListFilterBar.module.css'

const { RangePicker } = DatePicker

const JENIS_OPTIONS = [
  'DROPPING_KREDIT',
  'OTOR_TRANSAKSI',
  'OTOR_REVERSAL',
  'OTOR_PELUNASAN_DIPERCEPAT',
  'PENGKINIAN_DATA',
  'OTOR_PERSEDIAAN',
].map((v) => ({ value: v, label: jenisOtorisasiLabel(v) }))

const JALUR_OPTIONS = [
  { value: 'REMOTE', label: 'Remote' },
  { value: 'MEJA', label: 'Meja' },
]

const STATUS_OPTIONS = [
  { value: 'DISETUJUI', label: 'Disetujui' },
  { value: 'DITOLAK', label: 'Ditolak' },
  { value: 'REVISI', label: 'Revisi' },
  { value: 'DIBATALKAN', label: 'Dibatalkan' },
]

export type OtorisasiFilterMode = 'pending' | 'inbox' | 'outbox'

type FormValues = {
  range: [Dayjs, Dayjs]
  status?: string[]
  jenis?: string
  jalur?: string
  q?: string
}

/** Hari kalender server (Asia/Jakarta) dari jam server yang sudah di-sync. */
export function serverTodayDayjs(clockOffsetMs: number): Dayjs {
  const serverMs = Date.now() + clockOffsetMs
  const ymd = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Jakarta',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).format(new Date(serverMs))
  return dayjs(ymd)
}

export function toOtorisasiListQuery(values: FormValues): OtorisasiListQuery {
  const [from, to] = values.range
  return {
    dateFrom: from.format('YYYY-MM-DD'),
    dateTo: to.format('YYYY-MM-DD'),
    status: values.status?.length ? values.status : undefined,
    jenis: values.jenis || undefined,
    jalur: values.jalur || undefined,
    q: values.q?.trim() || undefined,
  }
}

type Props = {
  mode: OtorisasiFilterMode
  loading?: boolean
  onApply: (query: OtorisasiListQuery) => void
}

export function OtorisasiListFilterBar({ mode, loading, onApply }: Props) {
  const { clockOffsetMs, loading: dayLoading } = useBusinessDay()
  const [form] = Form.useForm<FormValues>()
  const appliedDefault = useRef(false)
  const onApplyRef = useRef(onApply)
  onApplyRef.current = onApply

  const today = () => serverTodayDayjs(clockOffsetMs)

  useEffect(() => {
    if (dayLoading || appliedDefault.current) return
    appliedDefault.current = true
    const t = serverTodayDayjs(clockOffsetMs)
    form.setFieldsValue({
      range: [t, t],
      status: undefined,
      jenis: undefined,
      jalur: undefined,
      q: undefined,
    })
    onApplyRef.current(toOtorisasiListQuery({ range: [t, t] }))
  }, [dayLoading, clockOffsetMs, form])

  const resetToday = () => {
    const t = today()
    form.setFieldsValue({
      range: [t, t],
      status: undefined,
      jenis: undefined,
      jalur: undefined,
      q: undefined,
    })
    onApply(toOtorisasiListQuery({ range: [t, t] }))
  }

  const submit = () => {
    const values = form.getFieldsValue(true)
    if (!values.range?.[0] || !values.range?.[1]) {
      const t = today()
      values.range = [t, t]
      form.setFieldsValue({ range: [t, t] })
    }
    onApply(toOtorisasiListQuery(values as FormValues))
  }

  const dateLabel = mode === 'pending' ? 'Tanggal diajukan' : 'Tanggal diputus'

  return (
    <Form
      form={form}
      layout="vertical"
      className={styles.bar}
      onFinish={submit}
      initialValues={{ range: [today(), today()] }}
    >
      <div className={styles.grid}>
        <Form.Item
          name="range"
          label={dateLabel}
          className={styles.itemWide}
          rules={[{ required: true, message: 'Rentang tanggal wajib diisi' }]}
        >
          <RangePicker format="DD/MM/YYYY" style={{ width: '100%' }} allowClear={false} />
        </Form.Item>

        {mode !== 'pending' ? (
          <Form.Item name="status" label="Status" className={styles.item}>
            <Select
              mode="multiple"
              allowClear
              placeholder="Semua status"
              options={STATUS_OPTIONS}
              maxTagCount="responsive"
            />
          </Form.Item>
        ) : null}

        <Form.Item name="jenis" label="Jenis" className={styles.item}>
          <Select allowClear placeholder="Semua jenis" options={JENIS_OPTIONS} />
        </Form.Item>

        <Form.Item name="jalur" label="Jalur" className={styles.item}>
          <Select allowClear placeholder="Semua jalur" options={JALUR_OPTIONS} />
        </Form.Item>

        <Form.Item name="q" label="Cari" className={styles.itemWide}>
          <Input
            allowClear
            placeholder="No. ref, nama, ID, keterangan…"
            onPressEnter={() => void submit()}
          />
        </Form.Item>

        <Form.Item label=" " className={styles.actions}>
          <Space wrap>
            <Button type="primary" htmlType="submit" loading={loading}>
              Terapkan
            </Button>
            <Button onClick={resetToday} disabled={loading}>
              Hari ini
            </Button>
          </Space>
        </Form.Item>
      </div>
    </Form>
  )
}
