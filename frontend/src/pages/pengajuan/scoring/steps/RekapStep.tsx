import { Alert, Button, Descriptions, List, Space, Table, Tag, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import {
  JENIS_KREDIT_LABEL,
  JENIS_PEMOHON_LABEL,
  KATEGORI_KELAYAKAN_LABEL,
  KEPEMILIKAN_AGUNAN_LABEL,
  PEKERJAAN_LABEL,
  SKEMA_KREDIT_LABEL,
  type RekapBarisHasil,
  type ScoringPesan,
} from '../../../../api/scoring'
import {
  fmtPersen,
  fmtRupiah,
  fmtSkor,
  KesimpulanTag,
  NilaiHitung,
  STEP_JUDUL,
  stepUntukField,
  type StepProps,
} from '../scoringUi'

const { Title, Text } = Typography

type Props = StepProps & {
  pesan: ScoringPesan[]
  /** true setelah percobaan Finalkan pertama: pesan BLOCKING ditampilkan merah. */
  tegas: boolean
  onBukaStep: (step: number) => void
}

export function RekapStep({ input, hasil, readOnly, pesan, tegas, onBukaStep }: Props) {
  const p = input.dataPemohon
  const rekap = hasil?.rekap
  const teks = (v: string | null | undefined) => (v && v.trim() ? v : '—')

  const columns: ColumnsType<RekapBarisHasil & { no: number }> = [
    { title: 'No', key: 'no', width: 50, dataIndex: 'no' },
    { title: 'Aspek', key: 'label', dataIndex: 'label' },
    {
      title: 'Bobot',
      key: 'bobot',
      align: 'right',
      render: (_, r) => <NilaiHitung>{fmtPersen(r.bobot)}</NilaiHitung>,
    },
    {
      title: 'Skor',
      key: 'skor',
      align: 'right',
      render: (_, r) => <NilaiHitung>{fmtSkor(r.skor)}</NilaiHitung>,
    },
    {
      title: 'Hasil',
      key: 'hasil',
      align: 'right',
      render: (_, r) => <NilaiHitung>{fmtSkor(r.hasil)}</NilaiHitung>,
    },
  ]

  return (
    <Space direction="vertical" size="large" style={{ width: '100%' }}>
      <Descriptions bordered size="small" column={{ xs: 1, sm: 1, md: 1, lg: 1, xl: 1, xxl: 2 }}
        title="Data pemohon"
      >
        <Descriptions.Item label="Nama pemohon">{teks(p.namaPemohon)}</Descriptions.Item>
        <Descriptions.Item label="Pekerjaan">
          {p.pekerjaan ? PEKERJAAN_LABEL[p.pekerjaan] : '—'}
        </Descriptions.Item>
        <Descriptions.Item label="Jenis pemohon">
          {p.jenisPemohon ? JENIS_PEMOHON_LABEL[p.jenisPemohon] : '—'}
        </Descriptions.Item>
        <Descriptions.Item label="Jenis kredit">{JENIS_KREDIT_LABEL.KONSUMSI}</Descriptions.Item>
        <Descriptions.Item label="Nominal permohonan">
          {fmtRupiah(p.nominalPermohonan)}
        </Descriptions.Item>
        <Descriptions.Item label="Jenis agunan">{teks(p.jenisAgunan)}</Descriptions.Item>
        <Descriptions.Item label="Kepemilikan agunan">
          {p.kepemilikanAgunan ? KEPEMILIKAN_AGUNAN_LABEL[p.kepemilikanAgunan] : '—'}
        </Descriptions.Item>
        <Descriptions.Item label="Skema kredit">
          {p.skemaKredit ? SKEMA_KREDIT_LABEL[p.skemaKredit] : '—'}
        </Descriptions.Item>
      </Descriptions>

      <Space direction="vertical" size="small" style={{ width: '100%' }}>
        <Title level={5} style={{ margin: 0 }}>
          Hasil penilaian 5C
        </Title>
        {!p.skemaKredit || !p.pekerjaan ? (
          <Alert
            type="info"
            showIcon
            message="Pilih Skema Kredit dan Pekerjaan di langkah Data Pemohon untuk menentukan bobot Rekap 5C."
          />
        ) : null}
        <Table
          size="small"
          rowKey="aspek"
          pagination={false}
          columns={columns}
          dataSource={(rekap?.baris ?? []).map((b, i) => ({ ...b, no: i + 1 }))}
          summary={() => (
            <Table.Summary.Row>
              <Table.Summary.Cell index={0} colSpan={2}>
                <Text strong>Total</Text>
              </Table.Summary.Cell>
              <Table.Summary.Cell index={2} align="right">
                <NilaiHitung strong>{fmtPersen(rekap?.totalBobot)}</NilaiHitung>
              </Table.Summary.Cell>
              <Table.Summary.Cell index={3} />
              <Table.Summary.Cell index={4} align="right">
                <NilaiHitung strong>{fmtSkor(rekap?.totalSkor)}</NilaiHitung>
              </Table.Summary.Cell>
            </Table.Summary.Row>
          )}
        />
      </Space>

      <Descriptions bordered size="small" column={1} labelStyle={{ width: 240 }}>
        <Descriptions.Item label="Total skor (maks. 5)">
          <NilaiHitung strong>{fmtSkor(rekap?.totalSkor)}</NilaiHitung>
        </Descriptions.Item>
        <Descriptions.Item label="Hasil penilaian">
          {rekap?.lengkap ? (
            <KesimpulanTag
              kesimpulan={rekap.kategoriSkor ? KATEGORI_KELAYAKAN_LABEL[rekap.kategoriSkor] : null}
            />
          ) : (
            <Text type="secondary">Belum lengkap</Text>
          )}
        </Descriptions.Item>
        <Descriptions.Item label="Kesimpulan akhir">
          {rekap?.lengkap ? (
            <Space direction="vertical" size={4}>
              <KesimpulanTag kesimpulan={rekap.kesimpulan} />
              {rekap.kalimatKesimpulan ? <Text>{rekap.kalimatKesimpulan}</Text> : null}
            </Space>
          ) : (
            <Text type="secondary">Belum lengkap</Text>
          )}
        </Descriptions.Item>
      </Descriptions>

      {rekap && !rekap.lengkap ? (
        <Alert
          type="info"
          showIcon
          message="Rekap belum lengkap"
          description="Total skor dan kesimpulan baru tersimpan setelah semua indikator berbobot terisi."
        />
      ) : null}

      {readOnly ? null : (
        <DaftarPemeriksaan pesan={pesan} tegas={tegas} onBukaStep={onBukaStep} />
      )}
    </Space>
  )
}

function DaftarPemeriksaan({
  pesan,
  tegas,
  onBukaStep,
}: Pick<Props, 'pesan' | 'tegas' | 'onBukaStep'>) {
  return (
    <Space direction="vertical" size="small" style={{ width: '100%' }}>
      <Title level={5} style={{ margin: 0 }}>
        Pemeriksaan sebelum Finalkan
      </Title>
      {pesan.length === 0 ? (
        <Alert type="success" showIcon message="Semua isian lengkap. Scoring siap difinalkan." />
      ) : (
        <List
          size="small"
          bordered
          dataSource={pesan}
          renderItem={(m) => {
            const step = stepUntukField(m.field)
            return (
              <List.Item
                actions={[
                  <Button key="buka" type="link" size="small" onClick={() => onBukaStep(step)}>
                    Buka {STEP_JUDUL[step]}
                  </Button>,
                ]}
              >
                <Space size="small">
                  {m.severity === 'BLOCKING' ? (
                    <Tag color={tegas ? 'red' : 'orange'}>
                      {tegas ? 'Wajib diperbaiki' : 'Belum lengkap'}
                    </Tag>
                  ) : (
                    <Tag color="gold">Peringatan</Tag>
                  )}
                  <Text>{m.pesan}</Text>
                </Space>
              </List.Item>
            )
          }}
        />
      )}
    </Space>
  )
}
