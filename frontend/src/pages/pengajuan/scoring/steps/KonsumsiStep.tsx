import {
  Col,
  Descriptions,
  Input,
  InputNumber,
  Row,
  Space,
  Switch,
  Table,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { PosDanaInput } from '../../../../api/scoring'
import {
  fmtRupiah,
  NilaiHitung,
  PersenInput,
  RupiahInput,
  type StepProps,
} from '../scoringUi'

const { Title, Text } = Typography

type PosKey = 'penghasilan' | 'pengeluaran'
type PosRow = PosDanaInput & { idx: number }

function PosDanaTable({
  judul,
  huruf,
  field,
  total,
  props,
}: {
  judul: string
  huruf: string
  field: PosKey
  total: number | undefined
  props: StepProps
}) {
  const { input, readOnly, ubah, statusField } = props
  const columns: ColumnsType<PosRow> = [
    { title: 'No', key: 'no', width: 50, render: (_, r) => r.idx + 1 },
    {
      title: 'Uraian',
      key: 'label',
      render: (_, r) => (
        <Input
          value={r.label ?? ''}
          disabled={readOnly}
          maxLength={160}
          onChange={(e) => {
            const v = e.target.value
            ubah((d) => {
              d.konsumsi[field][r.idx].label = v
            })
          }}
        />
      ),
    },
    {
      title: 'Jumlah per bulan',
      key: 'jumlah',
      width: 240,
      render: (_, r) => (
        <RupiahInput
          value={r.jumlah}
          disabled={readOnly}
          status={statusField(`konsumsi.${field}[${r.idx}].jumlah`)}
          onChange={(v) =>
            ubah((d) => {
              d.konsumsi[field][r.idx].jumlah = v
            })
          }
        />
      ),
    },
  ]
  return (
    <Space direction="vertical" size="small" style={{ width: '100%' }}>
      <Title level={5} style={{ margin: 0 }}>
        {huruf}. {judul}
      </Title>
      <Table<PosRow>
        size="small"
        rowKey="idx"
        pagination={false}
        columns={columns}
        dataSource={input.konsumsi[field].map((p, idx) => ({ ...p, idx }))}
        summary={() => (
          <Table.Summary.Row>
            <Table.Summary.Cell index={0} colSpan={2}>
              <Text strong>Total {judul.toLowerCase()}</Text>
            </Table.Summary.Cell>
            <Table.Summary.Cell index={2} align="right">
              <NilaiHitung strong>{fmtRupiah(total)}</NilaiHitung>
            </Table.Summary.Cell>
          </Table.Summary.Row>
        )}
      />
    </Space>
  )
}

export function KonsumsiStep(props: StepProps) {
  const { input, hasil, readOnly, ubah, statusField } = props
  const k = input.konsumsi
  const h = hasil?.konsumsi
  const saldoNegatif = h != null && h.saldoDana < 0

  return (
    <Space direction="vertical" size="large" style={{ width: '100%' }}>
      <Row gutter={[16, 16]}>
        <Col xs={24} xxl={12}>
          <PosDanaTable
            judul="Penghasilan"
            huruf="A"
            field="penghasilan"
            total={h?.totalPenghasilan}
            props={props}
          />
        </Col>
        <Col xs={24} xxl={12}>
          <PosDanaTable
            judul="Pengeluaran"
            huruf="B"
            field="pengeluaran"
            total={h?.totalPengeluaran}
            props={props}
          />
        </Col>
      </Row>

      <Descriptions
        bordered
        size="small"
        column={1}
        title="Analisis plafon kredit konsumsi"
        labelStyle={{ width: 320 }}
      >
        <Descriptions.Item label="A. Total penghasilan">
          <NilaiHitung>{fmtRupiah(h?.totalPenghasilan)}</NilaiHitung>
        </Descriptions.Item>
        <Descriptions.Item label="B. Total pengeluaran">
          <NilaiHitung>{fmtRupiah(h?.totalPengeluaran)}</NilaiHitung>
        </Descriptions.Item>
        <Descriptions.Item label="C. Saldo dana (A − B)">
          <Text strong type={saldoNegatif ? 'danger' : undefined}>
            {fmtRupiah(h?.saldoDana)}
          </Text>
        </Descriptions.Item>
        <Descriptions.Item label="D. Dana tersedia untuk angsuran">
          <Space wrap>
            <PersenInput
              value={k.danaTersediaPersen}
              disabled={readOnly}
              status={statusField('konsumsi.danaTersediaPersen')}
              onChange={(v) =>
                ubah((d) => {
                  d.konsumsi.danaTersediaPersen = v
                })
              }
            />
            <Text type="secondary">× saldo dana =</Text>
            <NilaiHitung strong>{fmtRupiah(h?.danaTersedia)}</NilaiHitung>
          </Space>
        </Descriptions.Item>
        <Descriptions.Item label="Jangka waktu">
          <InputNumber<number>
            style={{ width: 160 }}
            min={1}
            max={240}
            precision={0}
            addonAfter="bulan"
            value={k.jangkaWaktuBulan}
            disabled={readOnly}
            status={statusField('konsumsi.jangkaWaktuBulan')}
            onChange={(v) =>
              ubah((d) => {
                d.konsumsi.jangkaWaktuBulan = v
              })
            }
          />
        </Descriptions.Item>
        <Descriptions.Item label="Suku bunga flat per bulan">
          <PersenInput
            value={k.sukuBungaFlatPerBulanPersen}
            digit={4}
            disabled={readOnly}
            status={statusField('konsumsi.sukuBungaFlatPerBulanPersen')}
            onChange={(v) =>
              ubah((d) => {
                d.konsumsi.sukuBungaFlatPerBulanPersen = v
              })
            }
          />
        </Descriptions.Item>
        <Descriptions.Item label="Plafon kredit tertinggi">
          <Space direction="vertical" size={0}>
            <NilaiHitung strong>{fmtRupiah(h?.plafonTertinggi)}</NilaiHitung>
            <Text type="secondary">
              Jangka waktu × dana tersedia ÷ (1 + suku bunga × jangka waktu)
            </Text>
          </Space>
        </Descriptions.Item>
        <Descriptions.Item label="Usulan plafon kredit">
          <Space direction="vertical" size="small" style={{ width: '100%' }}>
            <Space wrap>
              <Switch
                checked={k.usulanPlafonOverride}
                disabled={readOnly}
                onChange={(on) =>
                  ubah((d) => {
                    d.konsumsi.usulanPlafonOverride = on
                    if (on && d.konsumsi.usulanPlafon == null) {
                      d.konsumsi.usulanPlafon = h?.usulanPlafon ?? null
                    }
                  })
                }
              />
              <Text>Ubah manual</Text>
            </Space>
            {k.usulanPlafonOverride ? (
              <RupiahInput
                value={k.usulanPlafon}
                width={260}
                disabled={readOnly}
                status={statusField('konsumsi.usulanPlafon')}
                onChange={(v) =>
                  ubah((d) => {
                    d.konsumsi.usulanPlafon = v
                  })
                }
              />
            ) : (
              <Space direction="vertical" size={0}>
                <NilaiHitung strong>{fmtRupiah(h?.usulanPlafon)}</NilaiHitung>
                <Text type="secondary">
                  Nilai terkecil antara nominal permohonan dan plafon kredit tertinggi.
                </Text>
              </Space>
            )}
          </Space>
        </Descriptions.Item>
      </Descriptions>

      <Descriptions
        bordered
        size="small"
        column={1}
        title="Rencana usulan pemberian kredit"
        labelStyle={{ width: 320 }}
      >
        <Descriptions.Item label="Permohonan kredit">
          <NilaiHitung>{fmtRupiah(h?.rencanaUsulan.permohonanKredit)}</NilaiHitung>
        </Descriptions.Item>
        <Descriptions.Item label="Nilai agunan (nilai likuidasi)">
          <NilaiHitung>{fmtRupiah(h?.rencanaUsulan.nilaiAgunan)}</NilaiHitung>
        </Descriptions.Item>
        <Descriptions.Item label="Usulan plafon kredit">
          <NilaiHitung strong>{fmtRupiah(h?.rencanaUsulan.usulanPlafon)}</NilaiHitung>
        </Descriptions.Item>
        <Descriptions.Item label="Jangka waktu">
          <NilaiHitung>
            {h?.rencanaUsulan.jangkaWaktuBulan == null
              ? '—'
              : `${h.rencanaUsulan.jangkaWaktuBulan} bulan`}
          </NilaiHitung>
        </Descriptions.Item>
      </Descriptions>
    </Space>
  )
}
