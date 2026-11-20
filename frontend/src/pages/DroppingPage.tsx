import { useCallback, useEffect, useRef, useState } from 'react'
import { Alert, App, Button, Drawer, Form, Input, Select, Space, Table, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { listKredit, type KreditListItem } from '../api/kredit'
import {
  cabutDropping,
  droppingPreflight,
  listKandidatDropping,
  mintaOtorisasi,
  setujuLangsung,
  type OtorisasiKandidat,
} from '../api/otorisasi'
import { JadwalNotebookPreview } from '../components/JadwalNotebookPreview'
import { usePeringatanKolGrup } from '../components/peringatan/usePeringatanKolGrup'
import { CabangFilterSelect } from '../components/CabangFilterSelect'
import { useCabangFilter } from '../hooks/useCabangFilter'

const { Title, Text } = Typography

type OtorForm = {
  assigneeUserId?: number
  password?: string
}

function isFormValidateError(err: unknown): boolean {
  return (
    typeof err === 'object' &&
    err != null &&
    'errorFields' in err &&
    Array.isArray((err as { errorFields?: unknown }).errorFields)
  )
}

/** Dropping — list draft + panel otor kompak (non-blocking) + preview jadwal. */
export function DroppingPage() {
  const { message, modal } = App.useApp()
  const cabangFilter = useCabangFilter()
  const userHome = cabangFilter.scope?.homeBranch ?? null
  const canMutateRow = useCallback(
    (row: KreditListItem) =>
      userHome != null && (row.listCabang ?? '').trim() === userHome,
    [userHome],
  )
  const [rows, setRows] = useState<KreditListItem[]>([])
  const [loading, setLoading] = useState(false)
  const [otorOpen, setOtorOpen] = useState(false)
  const [loanId, setLoanId] = useState<number | null>(null)
  const [loanRef, setLoanRef] = useState<string>('')
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])
  const [busy, setBusy] = useState(false)
  const [openingOtorId, setOpeningOtorId] = useState<number | null>(null)
  const [form] = Form.useForm<OtorForm>()
  const [previewLoanId, setPreviewLoanId] = useState<number | null>(null)
  const [previewOpen, setPreviewOpen] = useState(false)
  const { denganPeringatan, modal: peringatanKolModal, terbuka: peringatanKolTerbuka } =
    usePeringatanKolGrup()
  const setujuLock = useRef(false)

  const load = async () => {
    if (cabangFilter.empty || cabangFilter.cabang == null) {
      setRows([])
      return
    }
    setLoading(true)
    try {
      const all = await listKredit(cabangFilter.cabang)
      setRows(all.filter((r) => r.status === 'DRAFT_INPUT' || r.status === 'MENUNGGU_OTORISASI_DROPPING'))
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat kredit')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    if (cabangFilter.loading) return
    void load()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [cabangFilter.loading, cabangFilter.cabang, cabangFilter.empty])

  const openPreview = (row: KreditListItem) => {
    setPreviewLoanId(row.id)
    setPreviewOpen(true)
  }

  const bukaPanelOtor = async (row: KreditListItem) => {
    setOpeningOtorId(row.id)
    try {
      if (row.status === 'DRAFT_INPUT') {
        const pre = await droppingPreflight(row.id)
        setKandidat(pre.kandidat)
        if (!pre.kandidat.length) {
          modal.warning({
            title: 'Belum ada tukang otor',
            content:
              'Tidak ada user ber-HAK DROPPING_KREDIT. Atur di Setting → Hak Otorisasi, lalu coba lagi.',
            okText: 'Mengerti',
          })
          return
        }
      } else {
        setKandidat(await listKandidatDropping())
      }
      setLoanId(row.id)
      setLoanRef(row.noReferensiInternal)
      form.resetFields()
      setOtorOpen(true)
    } catch (err) {
      const text = err instanceof Error ? err.message : 'Tidak bisa buka panel otor'
      const isPpka =
        text.toLowerCase().includes('coa belum diatur') ||
        text.toLowerCase().includes('ppka')
      modal.error({
        title: 'Tidak bisa ajukan dropping',
        content: isPpka
          ? `${text} Lengkapi mapping di Master → Master Kredit → Kolektabilitas, lalu coba lagi.`
          : text,
        okText: 'Mengerti',
      })
      message.error(text)
    } finally {
      setOpeningOtorId(null)
    }
  }

  const openOtor = async (row: KreditListItem) => {
    if (peringatanKolTerbuka || openingOtorId != null) return
    if (row.status !== 'DRAFT_INPUT') {
      await bukaPanelOtor(row)
      return
    }
    setOpeningOtorId(row.id)
    try {
      await denganPeringatan(row.id, () => bukaPanelOtor(row))
    } finally {
      setOpeningOtorId(null)
    }
  }

  const onMinta = async () => {
    if (loanId == null) return
    try {
      const v = await form.validateFields(['assigneeUserId'])
      setBusy(true)
      const res = await mintaOtorisasi(loanId, v.assigneeUserId!)
      message.success(
        `${res.message} Buka menu Otorisasi → Otorisasi Pending untuk memeriksa atau memutus.`,
      )
      setOtorOpen(false)
      await load()
    } catch (err) {
      if (isFormValidateError(err)) {
        message.warning('Pilih tukang otor terlebih dahulu.')
        return
      }
      message.error(err instanceof Error ? err.message : 'Gagal minta otorisasi')
    } finally {
      setBusy(false)
    }
  }

  const jalankanSetuju = async () => {
    if (loanId == null || setujuLock.current) return
    setujuLock.current = true
    try {
      const v = await form.validateFields(['assigneeUserId', 'password'])
      setBusy(true)
      const res = await setujuLangsung(loanId, v.assigneeUserId!, v.password!)
      setOtorOpen(false)
      modal.success({
        title: 'Dropping disetujui — kredit aktif',
        content: res.message,
        okText: 'Mengerti',
      })
      message.success(res.message)
      await load()
    } catch (err) {
      if (isFormValidateError(err)) {
        message.warning('Lengkapi tukang otor dan password login assignee.')
        return
      }
      message.error(err instanceof Error ? err.message : 'Gagal otorisasi langsung')
    } finally {
      setujuLock.current = false
      setBusy(false)
    }
  }

  const onSetujuLangsung = async () => {
    if (loanId == null || busy || peringatanKolTerbuka || setujuLock.current) return
    try {
      await form.validateFields(['assigneeUserId', 'password'])
    } catch (err) {
      if (isFormValidateError(err)) {
        message.warning('Lengkapi tukang otor dan password login assignee.')
        return
      }
      message.error(err instanceof Error ? err.message : 'Gagal otorisasi langsung')
      return
    }
    await denganPeringatan(loanId, jalankanSetuju)
  }

  const onCabut = async (row: KreditListItem) => {
    try {
      const res = await cabutDropping(row.id)
      message.success(res.message)
      await load()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal cabut')
    }
  }

  const columns: ColumnsType<KreditListItem> = [
    ...(cabangFilter.showKolomCabang
      ? [
          {
            title: 'Cabang',
            dataIndex: 'listCabang',
            key: 'cabang',
            width: 72,
            render: (v: string | null) => v ?? '—',
          } as const,
        ]
      : []),
    { title: 'No. Ref', dataIndex: 'noReferensiInternal' },
    {
      title: 'Nasabah',
      render: (_, r) => `${r.debtorCif ?? '-'} — ${r.debtorNama ?? '-'}`,
    },
    { title: 'Status', dataIndex: 'status' },
    {
      title: 'Plafon',
      dataIndex: 'plafon',
      render: (v: number | null) => (v == null ? '-' : v.toLocaleString('id-ID')),
    },
    {
      title: 'Aksi',
      render: (_, row) => (
        <Space wrap>
          <Button size="small" onClick={() => openPreview(row)}>
            Detail / Preview
          </Button>
          {row.status === 'DRAFT_INPUT' && canMutateRow(row) && (
            <Button
              size="small"
              type="primary"
              loading={openingOtorId === row.id}
              disabled={peringatanKolTerbuka}
              onClick={() => void openOtor(row)}
            >
              Ajukan Dropping
            </Button>
          )}
          {row.status === 'MENUNGGU_OTORISASI_DROPPING' && canMutateRow(row) && (
            <>
              <Button size="small" onClick={() => void openOtor(row)}>
                Panel Otor
              </Button>
              <Button size="small" danger onClick={() => void onCabut(row)}>
                Cabut
              </Button>
            </>
          )}
        </Space>
      ),
    },
  ]

  return (
    <div style={{ padding: 24 }}>
      <Title level={3} style={{ marginTop: 0 }}>
        Dropping
      </Title>
      <Text type="secondary">
        Draft / menunggu otor. Detail/Preview menampilkan estimasi jadwal. Panel otor tidak
        mengunci halaman — bisa disampingkan sambil cek list atau preview. Setelah Setuju → ACTIVE
        (hilang dari list ini).
      </Text>
      {cabangFilter.empty ? (
        <Alert type="warning" showIcon style={{ marginTop: 12 }} message={cabangFilter.emptyMessage} />
      ) : null}
      <Space wrap style={{ marginTop: 16 }}>
        <CabangFilterSelect
          value={cabangFilter.cabang}
          options={cabangFilter.options}
          loading={cabangFilter.loading}
          disabled={cabangFilter.empty}
          onChange={cabangFilter.setCabang}
        />
        <Button onClick={cabangFilter.resetCabang} disabled={cabangFilter.empty}>
          Reset
        </Button>
      </Space>
      <Table
        style={{ marginTop: 16 }}
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={rows}
        pagination={{ pageSize: 20 }}
      />

      <Drawer
        title={`Panel otor — ${loanRef}`}
        open={otorOpen}
        onClose={() => setOtorOpen(false)}
        width={360}
        mask={false}
        destroyOnClose
        styles={{
          body: { paddingTop: 12 },
        }}
        extra={
          loanId != null ? (
            <Button
              type="link"
              size="small"
              onClick={() => {
                setPreviewLoanId(loanId)
                setPreviewOpen(true)
              }}
            >
              Preview
            </Button>
          ) : null
        }
      >
        <Text type="secondary" style={{ display: 'block', marginBottom: 12, fontSize: 12 }}>
          Tutup panel tanpa otor langsung: permintaan masuk Otorisasi Pending (pengaju & tukang
          otor melihat layar yang sama).
        </Text>
        <Form form={form} layout="vertical" size="small">
          <Form.Item
            name="assigneeUserId"
            label="Tukang otor"
            rules={[{ required: true, message: 'Pilih assignee' }]}
          >
            <Select
              options={kandidat.map((k) => ({
                value: k.userId,
                label: `${k.fullName} (${k.username})`,
              }))}
              placeholder="User ber-HAK DROPPING_KREDIT"
            />
          </Form.Item>
          <Button htmlType="button" type="default" loading={busy} onClick={() => void onMinta()} block>
            Minta Otorisasi
          </Button>
          <Title level={5} style={{ marginTop: 16, marginBottom: 8 }}>
            Otorisasi langsung
          </Title>
          <Form.Item name="password" label="Password login assignee">
            <Input.Password />
          </Form.Item>
          <Button
            htmlType="button"
            type="primary"
            loading={busy}
            disabled={peringatanKolTerbuka}
            onClick={() => void onSetujuLangsung()}
            block
          >
            Setuju
          </Button>
        </Form>
      </Drawer>

      <JadwalNotebookPreview
        open={previewOpen}
        loanId={previewLoanId}
        onClose={() => setPreviewOpen(false)}
      />
      {peringatanKolModal}
    </div>
  )
}
