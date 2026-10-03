import { useEffect, useState } from 'react'
import { Alert, App, Button, DatePicker, Space, Table, Typography } from 'antd'
import dayjs, { type Dayjs } from 'dayjs'
import { getTanggalSistem, listJurnal, type JournalEntry } from '../api/pembukuan'
import { renderClampedText } from '../components/table/ClampedText'
import journalDenseStyles from '../components/table/journalDenseTable.module.css'

const { Title, Paragraph, Text } = Typography

function formatRp(n: number | null | undefined) {
  if (n == null) return '—'
  return new Intl.NumberFormat('id-ID').format(n)
}

export function JurnalPage() {
  const { message } = App.useApp()
  const [rows, setRows] = useState<JournalEntry[]>([])
  const [loading, setLoading] = useState(false)
  const [tanggal, setTanggal] = useState<Dayjs | null>(null)

  const load = async (d: Dayjs | null) => {
    setLoading(true)
    try {
      let from = d
      if (!from) {
        const st = await getTanggalSistem()
        from = dayjs(st.tanggalSistem)
        setTanggal(from)
      }
      const iso = from.format('YYYY-MM-DD')
      setRows(await listJurnal(iso, iso))
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat jurnal')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load(null)
  }, [])

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Laporan Jurnal
      </Title>
      <Paragraph type="secondary">
        Daftar jurnal <Text strong>AUTO</Text> (tidak ada input manual). Filter default = tanggal
        sistem.
      </Paragraph>

      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 16, maxWidth: 720 }}
        message="Jurnal dibuat otomatis dari mapping Master Transaksi / Master Kredit + nominal transaksi."
      />

      <Space wrap style={{ marginBottom: 16 }}>
        <DatePicker
          value={tanggal}
          onChange={(v) => setTanggal(v)}
          format="DD/MM/YYYY"
          allowClear={false}
        />
        <Button type="primary" loading={loading} onClick={() => void load(tanggal)}>
          Muat
        </Button>
      </Space>

      <div className={journalDenseStyles.clampCells}>
        <Table
          rowKey="id"
          loading={loading}
          dataSource={rows}
          size="small"
          pagination={{ pageSize: 20 }}
          expandable={{
            expandedRowRender: (r) => (
              <div className={journalDenseStyles.root}>
                <Table
                  rowKey={(ln) => `${r.id}-${ln.lineNo}`}
                  size="small"
                  pagination={false}
                  dataSource={r.lines}
                  columns={[
                    { title: '#', dataIndex: 'lineNo', width: 48 },
                    {
                      title: 'Sisi',
                      dataIndex: 'side',
                      width: 64,
                      render: (s: string) => (s === 'D' ? 'Dr' : 'Cr'),
                    },
                    {
                      title: 'COA',
                      render: (_, ln) => `${ln.coaKode ?? ln.coaId} — ${ln.coaNama ?? ''}`,
                    },
                    {
                      title: 'Nominal',
                      dataIndex: 'nominal',
                      align: 'right',
                      render: formatRp,
                    },
                    {
                      title: 'Keterangan sistem',
                      dataIndex: 'keteranganSistem',
                      ellipsis: { showTitle: false },
                      render: (v: string | null) => renderClampedText(v),
                    },
                    {
                      title: 'Keterangan transaksi',
                      dataIndex: 'keteranganUser',
                      ellipsis: { showTitle: false },
                      render: (v: string | null) => renderClampedText(v),
                    },
                  ]}
                />
              </div>
            ),
          }}
          columns={[
            { title: 'ID', dataIndex: 'id', width: 72 },
            { title: 'Tanggal', dataIndex: 'businessDate', width: 110 },
            { title: 'Event', dataIndex: 'eventType', width: 180 },
            {
              title: 'Keterangan sistem',
              dataIndex: 'keterangan',
              ellipsis: { showTitle: false },
              render: (v: string | null) => renderClampedText(v),
            },
            {
              title: 'Keterangan transaksi',
              dataIndex: 'keteranganTeller',
              ellipsis: { showTitle: false },
              render: (v: string | null) => renderClampedText(v),
            },
            {
              title: 'Kontrak',
              dataIndex: 'loanContractId',
              width: 90,
              render: (v) => v ?? '—',
            },
          ]}
        />
      </div>
    </div>
  )
}
