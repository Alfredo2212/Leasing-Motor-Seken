import { Col, Form, Input, Radio, Row, Select } from 'antd'
import {
  JENIS_KREDIT_LABEL,
  JENIS_PEMOHON_LABEL,
  KEPEMILIKAN_AGUNAN_LABEL,
  PEKERJAAN_LABEL,
  SKEMA_KREDIT_LABEL,
  type JenisPemohon,
  type KepemilikanAgunan,
  type Pekerjaan,
  type SkemaKredit,
} from '../../../../api/scoring'
import { fmtPersen, RupiahInput, type StepProps } from '../scoringUi'

function opsi<T extends string>(label: Record<T, string>) {
  return (Object.keys(label) as T[]).map((value) => ({ value, label: label[value] }))
}

export function DataPemohonStep({ input, param, readOnly, ubah, statusField }: StepProps) {
  const p = input.dataPemohon
  const item = (path: string) => ({ validateStatus: statusField(`dataPemohon.${path}`) })

  return (
    <Form layout="vertical" disabled={readOnly}>
      <Row gutter={16}>
        <Col xs={24} md={12}>
          <Form.Item label="Nama Pemohon" required {...item('namaPemohon')}>
            <Input
              value={p.namaPemohon ?? ''}
              maxLength={160}
              placeholder="Nama lengkap pemohon"
              onChange={(e) => {
                const v = e.target.value
                ubah((d) => {
                  d.dataPemohon.namaPemohon = v
                })
              }}
            />
          </Form.Item>
        </Col>
        <Col xs={24} md={12}>
          <Form.Item label="Nominal Permohonan" {...item('nominalPermohonan')}>
            <RupiahInput
              value={p.nominalPermohonan}
              disabled={readOnly}
              status={statusField('dataPemohon.nominalPermohonan')}
              onChange={(v) =>
                ubah((d) => {
                  d.dataPemohon.nominalPermohonan = v
                })
              }
            />
          </Form.Item>
        </Col>
        <Col xs={24} md={12}>
          <Form.Item
            label="Pekerjaan"
            extra="Menentukan kolom bobot Capital dan Condition."
            {...item('pekerjaan')}
          >
            <Radio.Group
              value={p.pekerjaan}
              options={opsi(PEKERJAAN_LABEL)}
              onChange={(e) =>
                ubah((d) => {
                  d.dataPemohon.pekerjaan = e.target.value as Pekerjaan
                })
              }
            />
          </Form.Item>
        </Col>
        <Col xs={24} md={12}>
          <Form.Item
            label="Jenis Pemohon"
            extra="Menentukan kolom bobot Capacity."
            {...item('jenisPemohon')}
          >
            <Radio.Group
              value={p.jenisPemohon}
              options={opsi(JENIS_PEMOHON_LABEL)}
              onChange={(e) =>
                ubah((d) => {
                  d.dataPemohon.jenisPemohon = e.target.value as JenisPemohon
                })
              }
            />
          </Form.Item>
        </Col>
        <Col xs={24} md={12}>
          <Form.Item label="Jenis Kredit">
            <Input value={JENIS_KREDIT_LABEL.KONSUMSI} disabled />
          </Form.Item>
        </Col>
        <Col xs={24} md={12}>
          <Form.Item
            label="Skema Kredit"
            extra="Menentukan bobot Rekap 5C."
            {...item('skemaKredit')}
          >
            <Radio.Group
              value={p.skemaKredit}
              options={opsi(SKEMA_KREDIT_LABEL)}
              onChange={(e) =>
                ubah((d) => {
                  d.dataPemohon.skemaKredit = e.target.value as SkemaKredit
                })
              }
            />
          </Form.Item>
        </Col>
        <Col xs={24} md={12}>
          <Form.Item label="Jenis Agunan" {...item('jenisAgunan')}>
            <Select<string>
              allowClear
              placeholder="Pilih jenis agunan"
              value={p.jenisAgunan ?? undefined}
              options={param.jenisAgunan.map((j) => ({
                value: j.nama,
                label: `${j.nama} (skala ${j.skala})`,
              }))}
              onChange={(v) =>
                ubah((d) => {
                  d.dataPemohon.jenisAgunan = v ?? null
                })
              }
            />
          </Form.Item>
        </Col>
        <Col xs={24} md={12}>
          <Form.Item
            label="Kepemilikan Agunan"
            extra={`Agunan milik pihak lain mengurangi skor Collateral sebesar ${fmtPersen(param.faktorPengurangPihakLainPersen)}.`}
            {...item('kepemilikanAgunan')}
          >
            <Radio.Group
              value={p.kepemilikanAgunan}
              options={opsi(KEPEMILIKAN_AGUNAN_LABEL)}
              onChange={(e) =>
                ubah((d) => {
                  d.dataPemohon.kepemilikanAgunan = e.target.value as KepemilikanAgunan
                })
              }
            />
          </Form.Item>
        </Col>
      </Row>
    </Form>
  )
}
