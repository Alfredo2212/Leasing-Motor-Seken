import { Alert, Form, InputNumber, Space, Table, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import {
  JENIS_PEMOHON_LABEL,
  type KeuanganTahunInput,
  type RasioHasil,
} from '../../../../api/scoring'
import { fmtAngka, NilaiHitung, RupiahInput, type StepProps } from '../scoringUi'
import { IndikatorTabel, indeksBerbobot, KeteranganSkala, SkorAspek } from './IndikatorTabel'

const { Title, Text } = Typography

const POS_KEUANGAN: { key: keyof KeuanganTahunInput; label: string; bolehNegatif: boolean }[] = [
  { key: 'jumlahAset', label: 'Jumlah aset', bolehNegatif: false },
  { key: 'totalPendapatan', label: 'Total pendapatan', bolehNegatif: false },
  { key: 'labaOperasional', label: 'Laba operasional', bolehNegatif: true },
  { key: 'labaBersih', label: 'Laba bersih', bolehNegatif: true },
  { key: 'angsuranPokok12Bulan', label: 'Angsuran pokok 12 bulan', bolehNegatif: false },
  { key: 'kewajibanBunga12Bulan', label: 'Kewajiban bunga 12 bulan', bolehNegatif: false },
]

type TahunKey = 'tahunLalu' | 'tahunIni'

function teksRasio(r: RasioHasil | undefined, satuan: '%' | '×'): string {
  if (!r) return '—'
  if (r.status === 'TIDAK_DAPAT_DIHITUNG') return 'Tidak dapat dihitung'
  if (r.status === 'DATA_BELUM_LENGKAP' || r.nilai == null) return '—'
  return `${fmtAngka(r.nilai)}${satuan}`
}

function DataKeuangan(props: StepProps) {
  const { input, param, hasil, readOnly, ubah, statusField } = props
  const ku = input.keuangan
  const kh = hasil?.keuangan
  const t = ku.tahunData
  const judulTahun = (k: TahunKey) =>
    k === 'tahunIni' ? (t != null ? `Tahun ${t}` : 'Tahun ini') : t != null ? `Tahun ${t - 1}` : 'Tahun lalu'

  type PosRow = (typeof POS_KEUANGAN)[number]
  const kolomTahun = (k: TahunKey) => ({
    title: judulTahun(k),
    key: k,
    width: 260,
    render: (_: unknown, r: PosRow) => (
      <RupiahInput
        value={ku[k][r.key]}
        disabled={readOnly}
        bolehNegatif={r.bolehNegatif}
        status={statusField(`keuangan.${k}.${r.key}`)}
        onChange={(v) =>
          ubah((d) => {
            d.keuangan[k][r.key] = v
          })
        }
      />
    ),
  })
  const posColumns: ColumnsType<PosRow> = [
    { title: 'Uraian', dataIndex: 'label', key: 'label' },
    kolomTahun('tahunLalu'),
    kolomTahun('tahunIni'),
  ]

  type RasioRow = { key: string; label: string; lalu: string; ini: string; ambang: string }
  const a = param.ambangCapacity
  const ambang = (list: number[], satuan: string) =>
    `skala 2–5 bila > ${list.map((v) => `${fmtAngka(v)}${satuan}`).join(' / ')}`
  const rasioRows: RasioRow[] = [
    {
      key: 'aset',
      label: 'Pertumbuhan aset',
      lalu: '',
      ini: teksRasio(kh?.pertumbuhanAsetPersen, '%'),
      ambang: ambang(a.pertumbuhanAsetPersen, '%'),
    },
    {
      key: 'npm',
      label: 'Net Profit Margin',
      lalu: teksRasio(kh?.tahunLalu.npmPersen, '%'),
      ini: teksRasio(kh?.tahunIni.npmPersen, '%'),
      ambang: ambang(a.npmPersen, '%'),
    },
    {
      key: 'iscr',
      label: 'ISCR',
      lalu: teksRasio(kh?.tahunLalu.iscr, '×'),
      ini: teksRasio(kh?.tahunIni.iscr, '×'),
      ambang: ambang(a.iscr, '×'),
    },
    {
      key: 'dscr',
      label: 'DSCR',
      lalu: teksRasio(kh?.tahunLalu.dscr, '×'),
      ini: teksRasio(kh?.tahunIni.dscr, '×'),
      ambang: ambang(a.dscr, '×'),
    },
  ]
  const rasioColumns: ColumnsType<RasioRow> = [
    { title: 'Rasio', dataIndex: 'label', key: 'label' },
    {
      title: judulTahun('tahunLalu'),
      key: 'lalu',
      align: 'right',
      render: (_, r) => <NilaiHitung>{r.lalu}</NilaiHitung>,
    },
    {
      title: `${judulTahun('tahunIni')} (dinilai)`,
      key: 'ini',
      align: 'right',
      render: (_, r) => <NilaiHitung strong>{r.ini}</NilaiHitung>,
    },
    {
      title: 'Ambang',
      key: 'ambang',
      render: (_, r) => <Text type="secondary">{r.ambang}</Text>,
    },
  ]

  return (
    <Space direction="vertical" size="middle" style={{ width: '100%' }}>
      <Title level={5} style={{ margin: 0 }}>
        Data keuangan
      </Title>
      <Form layout="vertical" disabled={readOnly}>
        <Form.Item
          label="Tahun data"
          extra="Tahun laporan keuangan terakhir; tahun sebelumnya = tahun data − 1."
          validateStatus={statusField('keuangan.tahunData')}
          style={{ marginBottom: 0 }}
        >
          <InputNumber<number>
            style={{ width: 160 }}
            min={1900}
            max={2500}
            precision={0}
            controls={false}
            placeholder="Contoh: 2025"
            value={ku.tahunData}
            onChange={(v) =>
              ubah((d) => {
                d.keuangan.tahunData = v
              })
            }
          />
        </Form.Item>
      </Form>
      <Table<PosRow>
        size="small"
        rowKey="key"
        pagination={false}
        columns={posColumns}
        dataSource={POS_KEUANGAN}
      />
      <Table<RasioRow>
        size="small"
        rowKey="key"
        pagination={false}
        columns={rasioColumns}
        dataSource={rasioRows}
      />
      <Text type="secondary">
        Pertumbuhan aset = (aset tahun ini − aset tahun lalu) ÷ aset tahun lalu × 100. NPM = laba
        bersih ÷ total pendapatan × 100. ISCR = laba operasional ÷ kewajiban bunga. DSCR = laba
        bersih ÷ (angsuran pokok + kewajiban bunga). Nilai yang sama dengan atau di bawah ambang
        pertama mendapat skala 1.
      </Text>
    </Space>
  )
}

export function CapacityStep(props: StepProps) {
  const { input, param, hasil } = props
  const jenis = input.dataPemohon.jenisPemohon
  if (!jenis) {
    return (
      <Alert
        type="info"
        showIcon
        message="Pilih Jenis Pemohon di langkah Data Pemohon untuk menentukan indikator Capacity."
      />
    )
  }
  const indeks = indeksBerbobot(param.capacity, jenis)
  if (indeks.length === 0) {
    return (
      <Alert
        type="info"
        showIcon
        message={`Aspek Capacity tidak dipakai untuk pemohon ${JENIS_PEMOHON_LABEL[jenis]}`}
        description={`Semua bobot indikator Capacity untuk ${JENIS_PEMOHON_LABEL[jenis]} bernilai 0%, sehingga skor Capacity = 0.`}
      />
    )
  }
  const pakaiOtomatis = indeks.some((i) => param.capacity[i].tipe !== 'MANUAL')
  return (
    <Space direction="vertical" size="large" style={{ width: '100%' }}>
      <Space direction="vertical" size="middle" style={{ width: '100%' }}>
        <Text type="secondary">
          Bobot kolom {JENIS_PEMOHON_LABEL[jenis]}. Indikator berbobot 0% tidak ditampilkan.
        </Text>
        <IndikatorTabel aspek="CAPACITY" kolom={jenis} indeks={indeks} props={props} />
        <KeteranganSkala />
        <SkorAspek aspek="CAPACITY" skor={hasil?.capacity.skor} />
      </Space>
      {pakaiOtomatis ? <DataKeuangan {...props} /> : null}
    </Space>
  )
}
