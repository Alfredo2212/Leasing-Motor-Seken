import { useEffect, useState } from 'react'
import { Alert, Button, Collapse, Table } from 'antd'
import { getRiwayatSuratPk, type SuratPkRiwayat } from '../../../api/suratPk'
import { fmtWaktu } from './suratPkUi'

/** Riwayat unduhan terakhir. `revisi` dinaikkan setiap kali ada unduhan baru. */
export function SuratPkRiwayatUnduhan({ kreditId, revisi }: { kreditId: number; revisi: number }) {
  const [data, setData] = useState<SuratPkRiwayat[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [ulang, setUlang] = useState(0)

  useEffect(() => {
    let batal = false
    setError(null)
    getRiwayatSuratPk(kreditId)
      .then((r) => {
        if (!batal) setData(r)
      })
      .catch((err) => {
        if (!batal) setError(err instanceof Error ? err.message : 'Gagal memuat riwayat unduhan')
      })
    return () => {
      batal = true
    }
  }, [kreditId, revisi, ulang])

  const terakhir = data?.[0]
  const ringkas = error
    ? ''
    : !data
      ? ''
      : terakhir
        ? ` — terakhir oleh ${terakhir.diunduhOleh ?? '—'} pada ${fmtWaktu(terakhir.diunduhPada)}`
        : ' — belum pernah diunduh'

  return (
    <Collapse
      style={{ background: '#fff' }}
      items={[
        {
          key: 'riwayat',
          label: `Riwayat unduhan${ringkas}`,
          children: error ? (
            <Alert
              type="error"
              showIcon
              message={error}
              action={
                <Button size="small" onClick={() => setUlang((n) => n + 1)}>
                  Coba lagi
                </Button>
              }
            />
          ) : (
            <>
              <Table
                size="small"
                pagination={false}
                loading={!data}
                dataSource={(data ?? []).map((r, i) => ({ ...r, key: i }))}
                locale={{ emptyText: 'Surat PK ini belum pernah diunduh.' }}
                columns={[
                  { title: 'Diunduh oleh', dataIndex: 'diunduhOleh', render: (v: string | null) => v ?? '—' },
                  { title: 'Waktu', dataIndex: 'diunduhPada', render: (v: string) => fmtWaktu(v) },
                ]}
              />
              {data && data.length >= 20 ? (
                <div style={{ marginTop: 8, fontSize: 12, color: '#6b7280' }}>
                  Menampilkan 20 unduhan terakhir.
                </div>
              ) : null}
            </>
          ),
        },
      ]}
    />
  )
}
