import { useEffect, useState } from 'react'
import { Alert, Button, Space, Typography, message } from 'antd'
import { getEodStatus, runEod, type EodStatus, type NeracaCheck } from '../api/eod'

const { Title, Paragraph, Text } = Typography

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '-'
  const [y, m, d] = iso.split('-')
  if (!y || !m || !d) return iso
  return `${d}/${m}/${y}`
}

function formatRp(n: number | null | undefined) {
  if (n == null) return '—'
  return new Intl.NumberFormat('id-ID').format(n)
}

function NeracaBlock({ neraca }: { neraca: NeracaCheck | null | undefined }) {
  if (!neraca) return null
  return (
    <Alert
      type={neraca.balanced ? 'success' : 'warning'}
      showIcon
      style={{ marginBottom: 16, maxWidth: 640 }}
      message={neraca.balanced ? 'Neraca klop (A = K + M efektif)' : 'Neraca belum seimbang'}
      description={
        <span>
          Aset {formatRp(neraca.totalAset)} · Kewajiban {formatRp(neraca.kewajiban)} · Modal
          efektif {formatRp(neraca.modalEfektif)} (M {formatRp(neraca.modal)} + P{' '}
          {formatRp(neraca.pendapatan)} − B {formatRp(neraca.beban)}) · Selisih{' '}
          {formatRp(neraca.selisih)}
        </span>
      }
    />
  )
}

export function EodPage() {
  const [status, setStatus] = useState<EodStatus | null>(null)
  const [loading, setLoading] = useState(false)
  const [running, setRunning] = useState(false)

  const load = async () => {
    setLoading(true)
    try {
      setStatus(await getEodStatus())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat status EOD')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const handleRun = async (simulateFailure: boolean) => {
    setRunning(true)
    try {
      const result = await runEod(simulateFailure)
      if (result.status === 'SUCCESS') {
        message.success(result.message)
      } else {
        message.warning(result.message)
      }
      await load()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'EOD gagal')
      await load()
    } finally {
      setRunning(false)
    }
  }

  const last = status?.lastRun

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        EOD — Tutup Tanggal Sistem
      </Title>
      <Paragraph type="secondary">
        Section 4B.5 + 6.3.1: satu klik menutup <Text strong>satu</Text> tanggal sistem. Sukses →
        D+1. Gagal (COA PPKA / taksasi / neraca) → tanggal tetap. Langkah:{' '}
        <Text strong>auto debet</Text> → <Text strong>amortisasi</Text> (jurnal Pair 2) →{' '}
        <Text strong>tunggak / denda / KOL</Text> → <Text strong>PPKA</Text> (jurnal delta) →{' '}
        <Text strong>snapshot</Text> → <Text strong>cek neraca A=K+M</Text>.
      </Paragraph>

      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 16, maxWidth: 640 }}
        message={
          loading && !status
            ? 'Memuat tanggal sistem…'
            : `Tanggal sistem saat ini: ${formatDateId(status?.tanggalSistem)}`
        }
        description={
          last
            ? `EOD terakhir: ${formatDateId(last.businessDate)} — ${last.status}${
                last.errorMessage ? ` (${last.errorMessage})` : ''
              }`
            : 'Belum ada riwayat EOD.'
        }
      />

      <NeracaBlock neraca={status?.neraca} />

      <Space wrap>
        <Button type="primary" loading={running} onClick={() => void handleRun(false)}>
          Jalankan EOD (1 hari)
        </Button>
        <Button loading={running} onClick={() => void handleRun(true)}>
          Simulasi gagal (uji)
        </Button>
        <Button onClick={() => void load()} disabled={loading || running}>
          Muat ulang
        </Button>
      </Space>
    </div>
  )
}
