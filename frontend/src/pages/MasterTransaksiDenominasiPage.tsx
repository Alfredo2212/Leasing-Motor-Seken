import { useEffect, useMemo, useState } from 'react'
import { Alert, App, Button, InputNumber, Space, Table, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useSearchParams } from 'react-router-dom'
import {
  getMasterKasKasanahDenominasi,
  hapusMasterKasKasanahDenominasi,
  listMasterDenominasiCabang,
  setMasterKasKasanahDenominasi,
  tambahMasterKasKasanahDenominasi,
  type KasKasanahDenominasiQty,
  type MasterDenominasiCabangOption,
  type MasterKasKasanahDenominasiState,
} from '../api/masterTransaksiDenominasi'
import { useAuth } from '../auth/AuthContext'
import { CabangFilterSelect } from '../components/CabangFilterSelect'
import { formatRp } from '../utils/formatMoney'

const { Paragraph, Text } = Typography

export function MasterTransaksiDenominasiPage() {
  const { message, modal } = App.useApp()
  const { user } = useAuth()
  const [searchParams, setSearchParams] = useSearchParams()
  const urlCabang = searchParams.get('kodeCabang')

  const [cabangOptions, setCabangOptions] = useState<MasterDenominasiCabangOption[]>([])
  const [kodeCabang, setKodeCabang] = useState<string | null>(null)
  const [state, setState] = useState<MasterKasKasanahDenominasiState | null>(null)
  const [qtyById, setQtyById] = useState<Record<number, number>>({})
  const [nilaiBaru, setNilaiBaru] = useState<number | null>(null)
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [adding, setAdding] = useState(false)

  const pending = state?.pendingOtorKasKasanah === true
  const pecahan = state?.pecahan ?? []

  const totalLive = useMemo(() => {
    return pecahan.reduce((sum, row) => sum + row.nilai * (qtyById[row.denominasiId] ?? 0), 0)
  }, [pecahan, qtyById])

  const applyState = (next: MasterKasKasanahDenominasiState) => {
    setState(next)
    const nextQty: Record<number, number> = {}
    for (const row of next.pecahan) {
      nextQty[row.denominasiId] = row.qty
    }
    setQtyById(nextQty)
  }

  const setCabangAndUrl = (kode: string) => {
    setKodeCabang(kode)
    const next = new URLSearchParams(searchParams)
    next.set('kodeCabang', kode)
    setSearchParams(next, { replace: true })
  }

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const list = await listMasterDenominasiCabang()
        if (cancelled) return
        const filtered = list.filter((c) => c.kodeCabang !== '000')
        setCabangOptions(filtered)
        if (filtered.length === 0) {
          message.warning('Belum ada cabang aktif yang sudah ber-nama.')
          return
        }
        const preferred =
          (urlCabang && filtered.some((c) => c.kodeCabang === urlCabang) ? urlCabang : null) ??
          (user?.homeBranch && filtered.some((c) => c.kodeCabang === user.homeBranch)
            ? user.homeBranch
            : null) ??
          filtered[0].kodeCabang
        setCabangAndUrl(preferred)
      } catch (err) {
        if (!cancelled) {
          message.error(err instanceof Error ? err.message : 'Gagal memuat daftar cabang')
        }
      }
    })()
    return () => {
      cancelled = true
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps -- bootstrap once
  }, [])

  useEffect(() => {
    if (!kodeCabang) return
    let cancelled = false
    ;(async () => {
      setLoading(true)
      try {
        const data = await getMasterKasKasanahDenominasi(kodeCabang)
        if (cancelled) return
        applyState(data)
      } catch (err) {
        if (!cancelled) {
          setState(null)
          setQtyById({})
          message.error(err instanceof Error ? err.message : 'Gagal memuat denominasi')
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps -- reload when cabang changes
  }, [kodeCabang])

  const onTambah = async () => {
    if (nilaiBaru == null || !Number.isInteger(nilaiBaru) || nilaiBaru <= 0) {
      message.error('Nilai pecahan harus bilangan bulat lebih dari 0.')
      return
    }
    setAdding(true)
    try {
      const res = await tambahMasterKasKasanahDenominasi(nilaiBaru)
      message.success(res.message)
      setNilaiBaru(null)
      if (kodeCabang) {
        applyState(await getMasterKasKasanahDenominasi(kodeCabang))
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menambah pecahan')
    } finally {
      setAdding(false)
    }
  }

  const onHapus = (row: KasKasanahDenominasiQty) => {
    modal.confirm({
      title: 'Hapus pecahan?',
      content: `Pecahan ${formatRp(row.nilai)} akan dihapus jika semua cabang qty-nya 0.`,
      okText: 'Hapus',
      cancelText: 'Batal',
      okButtonProps: { danger: true },
      onOk: async () => {
        try {
          const res = await hapusMasterKasKasanahDenominasi(row.denominasiId)
          message.success(res.message)
          if (kodeCabang) {
            applyState(await getMasterKasKasanahDenominasi(kodeCabang))
          }
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal menghapus pecahan')
          throw err
        }
      },
    })
  }

  const onSet = async () => {
    if (!kodeCabang) return
    setSaving(true)
    try {
      const res = await setMasterKasKasanahDenominasi({
        kodeCabang,
        items: pecahan.map((row) => ({
          denominasiId: row.denominasiId,
          qty: qtyById[row.denominasiId] ?? 0,
        })),
      })
      applyState(res.state)
      message.success(res.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan denominasi')
    } finally {
      setSaving(false)
    }
  }

  const columns: ColumnsType<KasKasanahDenominasiQty> = [
    {
      title: 'Pecahan',
      dataIndex: 'nilai',
      width: 180,
      render: (nilai: number) => formatRp(nilai),
    },
    {
      title: 'Qty',
      dataIndex: 'qty',
      width: 160,
      render: (_, row) => (
        <InputNumber
          min={0}
          precision={0}
          disabled={pending || loading}
          value={qtyById[row.denominasiId] ?? 0}
          onChange={(v) =>
            setQtyById((prev) => ({
              ...prev,
              [row.denominasiId]: v == null ? 0 : Math.max(0, Math.trunc(Number(v))),
            }))
          }
        />
      ),
    },
    {
      title: 'Aksi',
      key: 'aksi',
      width: 120,
      render: (_, row) => (
        <Button danger size="small" onClick={() => onHapus(row)}>
          Hapus
        </Button>
      ),
    },
  ]

  return (
    <div>
      <Paragraph type="secondary">
        Daftar pecahan bersifat global. Qty disimpan per cabang Kas Kasanah. Set Denominasi hanya
        berhasil jika total pecahan sama dengan saldo Kas Kasanah cabang terpilih. Recount tidak
        mengubah jurnal.
      </Paragraph>

      <Space wrap style={{ marginBottom: 16 }}>
        <Text>Nilai pecahan baru</Text>
        <InputNumber
          min={1}
          precision={0}
          value={nilaiBaru ?? undefined}
          placeholder="Contoh 100000"
          onChange={(v) => setNilaiBaru(v == null ? null : Number(v))}
        />
        <Button type="primary" loading={adding} onClick={() => void onTambah()}>
          Tambah pecahan
        </Button>
      </Space>

      <div style={{ marginBottom: 16 }}>
        <CabangFilterSelect
          value={kodeCabang}
          options={cabangOptions.map((c) => ({
            value: c.kodeCabang,
            label: c.kodeCabang,
          }))}
          onChange={(kode) => setCabangAndUrl(kode)}
        />
      </div>

      {state && (
        <Alert
          type="info"
          showIcon
          style={{ marginBottom: 16 }}
          message={`Saldo Kas Kasanah cabang ${state.kodeCabang}: ${formatRp(state.saldoKasKasanah)}`}
        />
      )}

      {pending && (
        <Alert
          type="error"
          showIcon
          style={{ marginBottom: 16 }}
          message="Cabang ini memiliki otorisasi Kas Kasanah yang masih menunggu. Qty denominasi tidak dapat diubah."
        />
      )}

      <Table
        rowKey="denominasiId"
        loading={loading}
        pagination={false}
        size="small"
        columns={columns}
        dataSource={pecahan}
        locale={{ emptyText: 'Belum ada pecahan. Tambah nilai pecahan terlebih dahulu.' }}
      />

      <Space style={{ marginTop: 16 }} wrap>
        <Text>
          Total denominasi: <Text strong>{formatRp(totalLive)}</Text>
        </Text>
        {state && (
          <Text type={totalLive === Number(state.saldoKasKasanah) ? 'success' : 'warning'}>
            {totalLive === Number(state.saldoKasKasanah)
              ? 'Total sudah sama dengan saldo Kas Kasanah.'
              : 'Total denominasi harus sama dengan saldo Kas Kasanah.'}
          </Text>
        )}
      </Space>

      <div style={{ marginTop: 16 }}>
        <Button
          type="primary"
          loading={saving}
          disabled={!kodeCabang || pending || loading}
          onClick={() => void onSet()}
        >
          Set Denominasi
        </Button>
      </div>
    </div>
  )
}
