import { Alert, Col, Descriptions, Form, Input, InputNumber, Row, Space, Table, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { FaktorHasil, FaktorInput } from '../../../../api/scoring'
import {
  fmtPersen,
  fmtRupiah,
  NilaiHitung,
  PersenInput,
  RupiahInput,
  type InputLengkap,
  type StatusField,
  type StepProps,
} from '../scoringUi'

const { Title, Text } = Typography

type FaktorKey = 'faktorPengurang' | 'faktorPenambah'
type FaktorRow = FaktorInput & { idx: number; nilai: number | null }

function FaktorTable({
  judul,
  field,
  rows,
  hasil,
  jumlah,
  readOnly,
  ubah,
  statusField,
}: {
  judul: string
  field: FaktorKey
  rows: FaktorInput[]
  hasil: FaktorHasil[] | undefined
  jumlah: number | undefined
  readOnly: boolean
  ubah: (fn: (d: InputLengkap) => void) => void
  statusField: StatusField
}) {
  const data: FaktorRow[] = rows.map((r, idx) => ({ ...r, idx, nilai: hasil?.[idx]?.nilai ?? null }))
  const ubahBaris = (idx: number, fn: (f: FaktorInput) => void) =>
    ubah((d) => fn(d.nilaiAgunan[field][idx]))

  const columns: ColumnsType<FaktorRow> = [
    { title: 'No', key: 'no', width: 50, render: (_, r) => r.idx + 1 },
    {
      title: 'Faktor',
      key: 'label',
      render: (_, r) => (
        <Input
          value={r.label ?? ''}
          disabled={readOnly}
          maxLength={160}
          onChange={(e) => {
            const v = e.target.value
            ubahBaris(r.idx, (f) => {
              f.label = v
            })
          }}
        />
      ),
    },
    {
      title: 'Penjelasan',
      key: 'penjelasan',
      render: (_, r) => (
        <Input
          value={r.penjelasan ?? ''}
          disabled={readOnly}
          maxLength={500}
          onChange={(e) => {
            const v = e.target.value
            ubahBaris(r.idx, (f) => {
              f.penjelasan = v
            })
          }}
        />
      ),
    },
    {
      title: 'Persen',
      key: 'persen',
      width: 150,
      render: (_, r) => (
        <PersenInput
          value={r.persen}
          disabled={readOnly}
          width={130}
          status={statusField(`nilaiAgunan.${field}[${r.idx}].persen`)}
          onChange={(v) =>
            ubahBaris(r.idx, (f) => {
              f.persen = v
            })
          }
        />
      ),
    },
    {
      title: 'Nilai',
      key: 'nilai',
      width: 160,
      align: 'right',
      render: (_, r) => <NilaiHitung>{r.nilai == null ? '—' : fmtRupiah(r.nilai)}</NilaiHitung>,
    },
  ]

  return (
    <Space direction="vertical" size="small" style={{ width: '100%' }}>
      <Title level={5} style={{ margin: 0 }}>
        {judul}
      </Title>
      <Table<FaktorRow>
        size="small"
        rowKey="idx"
        pagination={false}
        columns={columns}
        dataSource={data}
        summary={() => (
          <Table.Summary.Row>
            <Table.Summary.Cell index={0} colSpan={4}>
              <Text strong>Jumlah {judul.toLowerCase()}</Text>
            </Table.Summary.Cell>
            <Table.Summary.Cell index={4} align="right">
              <NilaiHitung strong>{fmtRupiah(jumlah)}</NilaiHitung>
            </Table.Summary.Cell>
          </Table.Summary.Row>
        )}
      />
    </Space>
  )
}

type SumberRow = { idx: number; namaSumber: string | null; harga: number | null }

export function NilaiAgunanStep({ input, hasil, readOnly, ubah, statusField }: StepProps) {
  const na = input.nilaiAgunan
  const h = hasil?.nilaiAgunan
  const item = (path: string) => ({ validateStatus: statusField(`nilaiAgunan.${path}`) })

  const sumberColumns: ColumnsType<SumberRow> = [
    { title: 'No', key: 'no', width: 50, render: (_, r) => r.idx + 1 },
    {
      title: 'Nama sumber',
      key: 'nama',
      render: (_, r) => (
        <Input
          value={r.namaSumber ?? ''}
          disabled={readOnly}
          maxLength={160}
          placeholder="Contoh: OLX, dealer, situs lelang"
          onChange={(e) => {
            const v = e.target.value
            ubah((d) => {
              d.nilaiAgunan.sumberHarga[r.idx].namaSumber = v
            })
          }}
        />
      ),
    },
    {
      title: 'Harga',
      key: 'harga',
      width: 240,
      render: (_, r) => (
        <RupiahInput
          value={r.harga}
          disabled={readOnly}
          status={
            statusField(`nilaiAgunan.sumberHarga[${r.idx}].harga`) ??
            statusField('nilaiAgunan.sumberHarga')
          }
          onChange={(v) =>
            ubah((d) => {
              d.nilaiAgunan.sumberHarga[r.idx].harga = v
            })
          }
        />
      ),
    },
  ]

  return (
    <Space direction="vertical" size="large" style={{ width: '100%' }}>
      <Form layout="vertical" disabled={readOnly}>
        <Row gutter={16}>
          <Col xs={24} md={12}>
            <Form.Item label="Nama Agunan" {...item('namaAgunan')}>
              <Input
                value={na.namaAgunan ?? ''}
                maxLength={160}
                placeholder="Contoh: Sepeda motor"
                onChange={(e) => {
                  const v = e.target.value
                  ubah((d) => {
                    d.nilaiAgunan.namaAgunan = v
                  })
                }}
              />
            </Form.Item>
          </Col>
          <Col xs={24} md={12}>
            <Form.Item label="Merek" {...item('merek')}>
              <Input
                value={na.merek ?? ''}
                maxLength={160}
                onChange={(e) => {
                  const v = e.target.value
                  ubah((d) => {
                    d.nilaiAgunan.merek = v
                  })
                }}
              />
            </Form.Item>
          </Col>
          <Col xs={24} md={12}>
            <Form.Item label="Tahun Pembuatan" extra="2000 sampai 2500." {...item('tahunPembuatan')}>
              <InputNumber<number>
                style={{ width: 160 }}
                min={2000}
                max={2500}
                precision={0}
                controls={false}
                value={na.tahunPembuatan}
                onChange={(v) =>
                  ubah((d) => {
                    d.nilaiAgunan.tahunPembuatan = v
                  })
                }
              />
            </Form.Item>
          </Col>
          <Col xs={24} md={12}>
            <Form.Item label="Peruntukan">
              <Input
                value={na.peruntukan ?? ''}
                maxLength={160}
                placeholder="Contoh: Transportasi pribadi"
                onChange={(e) => {
                  const v = e.target.value
                  ubah((d) => {
                    d.nilaiAgunan.peruntukan = v
                  })
                }}
              />
            </Form.Item>
          </Col>
        </Row>
      </Form>

      {h?.tanpaAgunan ? (
        <Alert
          type="info"
          showIcon
          message="Jenis agunan Tanpa Agunan: hasil taksasi bernilai 0 dan sumber harga pasar tidak wajib diisi."
        />
      ) : null}

      <Space direction="vertical" size="small" style={{ width: '100%' }}>
        <Title level={5} style={{ margin: 0 }}>
          Penilaian dengan pendekatan harga pasar
        </Title>
        <Table<SumberRow>
          size="small"
          rowKey="idx"
          pagination={false}
          columns={sumberColumns}
          dataSource={na.sumberHarga.map((s, idx) => ({ ...s, idx }))}
          summary={() => (
            <Table.Summary.Row>
              <Table.Summary.Cell index={0} colSpan={2}>
                <Text strong>Harga rata-rata</Text>{' '}
                <Text type="secondary">
                  (dari {h?.jumlahSumberHarga ?? 0} sumber dengan harga lebih dari 0)
                </Text>
              </Table.Summary.Cell>
              <Table.Summary.Cell index={2} align="right">
                <NilaiHitung strong>{fmtRupiah(h?.hargaRataRata)}</NilaiHitung>
              </Table.Summary.Cell>
            </Table.Summary.Row>
          )}
        />
        <Text type="secondary">Baris kosong atau berharga 0 tidak ikut dirata-rata.</Text>
      </Space>

      <FaktorTable
        judul="Faktor Pengurang"
        field="faktorPengurang"
        rows={na.faktorPengurang}
        hasil={h?.faktorPengurang}
        jumlah={h?.jumlahPengurang}
        readOnly={readOnly}
        ubah={ubah}
        statusField={statusField}
      />
      <FaktorTable
        judul="Faktor Penambah"
        field="faktorPenambah"
        rows={na.faktorPenambah}
        hasil={h?.faktorPenambah}
        jumlah={h?.jumlahPenambah}
        readOnly={readOnly}
        ubah={ubah}
        statusField={statusField}
      />

      <Descriptions bordered size="small" column={1} title="Hasil penilaian agunan">
        <Descriptions.Item label="Harga rata-rata">
          <NilaiHitung>{fmtRupiah(h?.hargaRataRata)}</NilaiHitung>
        </Descriptions.Item>
        <Descriptions.Item label="Jumlah faktor pengurang (−)">
          <NilaiHitung>{fmtRupiah(h?.jumlahPengurang)}</NilaiHitung>
        </Descriptions.Item>
        <Descriptions.Item label="Jumlah faktor penambah (+)">
          <NilaiHitung>{fmtRupiah(h?.jumlahPenambah)}</NilaiHitung>
        </Descriptions.Item>
        <Descriptions.Item label="Nilai agunan">
          <NilaiHitung strong>{fmtRupiah(h?.nilaiAgunan)}</NilaiHitung>
        </Descriptions.Item>
        <Descriptions.Item label="Hasil taksasi">
          <NilaiHitung strong>{fmtRupiah(h?.hasilTaksasi)}</NilaiHitung>
        </Descriptions.Item>
        <Descriptions.Item label="Nilai likuidasi">
          <Space wrap>
            <PersenInput
              value={na.nilaiLikuidasiPersen}
              disabled={readOnly}
              status={statusField('nilaiAgunan.nilaiLikuidasiPersen')}
              onChange={(v) =>
                ubah((d) => {
                  d.nilaiAgunan.nilaiLikuidasiPersen = v
                })
              }
            />
            <Text type="secondary">×</Text>
            <Text type="secondary">hasil taksasi =</Text>
            <NilaiHitung strong>{fmtRupiah(h?.nilaiLikuidasi)}</NilaiHitung>
            {na.nilaiLikuidasiPersen == null && h?.nilaiLikuidasiPersen != null ? (
              <Text type="secondary">(default {fmtPersen(h.nilaiLikuidasiPersen)})</Text>
            ) : null}
          </Space>
        </Descriptions.Item>
      </Descriptions>
    </Space>
  )
}
