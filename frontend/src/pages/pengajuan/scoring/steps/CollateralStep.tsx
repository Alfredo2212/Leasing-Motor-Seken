import { Descriptions, Space, Typography } from 'antd'
import { fmtAngka, fmtPersen, fmtRupiah, fmtSkor, NilaiHitung, type StepProps } from '../scoringUi'
import { IndikatorTabel, indeksBerbobot, KeteranganSkala, SkorAspek } from './IndikatorTabel'

const { Text } = Typography

export function CollateralStep(props: StepProps) {
  const { input, param, hasil } = props
  const c = hasil?.collateralDetail
  const r = param.ambangRasioAgunan
  return (
    <Space direction="vertical" size="large" style={{ width: '100%' }}>
      <Space direction="vertical" size="middle" style={{ width: '100%' }}>
        <IndikatorTabel
          aspek="COLLATERAL"
          kolom="TUNGGAL"
          indeks={indeksBerbobot(param.collateral, 'TUNGGAL')}
          props={props}
        />
        <KeteranganSkala />
        <Text type="secondary">
          Rasio agunan = nilai likuidasi ÷ usulan plafon kredit. Skala 1 bila rasio &lt;{' '}
          {fmtAngka(r[0])}, 2 bila &lt; {fmtAngka(r[1])}, 3 bila &lt; {fmtAngka(r[2])}, 4 bila
          &lt; {fmtAngka(r[3])}, selain itu 5.
        </Text>
      </Space>

      <Descriptions
        bordered
        size="small"
        column={1}
        title="Perhitungan Collateral"
        labelStyle={{ width: 320 }}
      >
        <Descriptions.Item label="Jenis agunan">
          <NilaiHitung>
            {c?.jenisAgunan ?? input.dataPemohon.jenisAgunan ?? '—'}
            {c?.skalaJenisAgunan != null ? ` (skala ${c.skalaJenisAgunan})` : ''}
          </NilaiHitung>
        </Descriptions.Item>
        <Descriptions.Item label="Nilai agunan (nilai likuidasi)">
          <NilaiHitung>{fmtRupiah(c?.nilaiAgunan)}</NilaiHitung>
        </Descriptions.Item>
        <Descriptions.Item label="Usulan plafon kredit">
          <NilaiHitung>{fmtRupiah(c?.usulanPlafon)}</NilaiHitung>
        </Descriptions.Item>
        <Descriptions.Item label="Rasio agunan terhadap plafon">
          <NilaiHitung>{c?.rasioAgunan == null ? '—' : `${fmtAngka(c.rasioAgunan)}×`}</NilaiHitung>
        </Descriptions.Item>
        <Descriptions.Item label="Subtotal (jumlah hasil, maks. 5)">
          <NilaiHitung>{fmtSkor(c?.subtotal)}</NilaiHitung>
        </Descriptions.Item>
        {c?.milikPihakLain ? (
          <Descriptions.Item
            label={`Pengurang agunan milik pihak lain (${fmtPersen(c.faktorPengurangPersen)})`}
          >
            <NilaiHitung>− {fmtSkor(c.nilaiPengurang)}</NilaiHitung>
          </Descriptions.Item>
        ) : null}
      </Descriptions>

      <SkorAspek aspek="COLLATERAL" skor={c?.skor} />
      {input.dataPemohon.skemaKredit === 'NON_KTA' ? (
        <Text type="secondary">
          Skema Non KTA: bila skor Collateral di bawah {fmtSkor(param.minimumCollateral)}, kesimpulan
          akhir menjadi Tidak layak.
        </Text>
      ) : null}
    </Space>
  )
}
