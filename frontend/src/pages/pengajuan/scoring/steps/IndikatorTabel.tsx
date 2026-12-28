import { Alert, Input, Select, Space, Table, Tag, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import {
  ASPEK_META,
  PEKERJAAN_LABEL,
  SKALA_LABEL,
  type Aspek5C,
  type IndikatorHasil,
  type IndikatorInput,
  type KolomBobot,
  type StatusRasio,
  type TipeIndikator,
} from '../../../../api/scoring'
import type { IndikatorParameter } from '../../../../api/scoringParameter'
import {
  ASPEK_KEY,
  fmtAngka,
  fmtPersen,
  fmtSkor,
  NilaiHitung,
  type StepProps,
} from '../scoringUi'

const { Text } = Typography

const SKALA_OPTIONS = [1, 2, 3, 4, 5].map((v) => ({ value: v, label: `${v} – ${SKALA_LABEL[v]}` }))

const STATUS_ACUAN: Record<Exclude<StatusRasio, 'OK'>, string> = {
  DATA_BELUM_LENGKAP: 'Data belum lengkap',
  TIDAK_DAPAT_DIHITUNG: 'Tidak dapat dihitung (pembagi bernilai 0)',
}

function teksAcuan(tipe: TipeIndikator, nilai: number | null, jenisAgunan: string | null): string {
  switch (tipe) {
    case 'PERTUMBUHAN_ASET':
    case 'NPM':
      return `${fmtAngka(nilai)}%`
    case 'ISCR':
    case 'DSCR':
    case 'RASIO_AGUNAN':
      return `${fmtAngka(nilai)}×`
    case 'JENIS_AGUNAN':
      return jenisAgunan ?? '—'
    default:
      return '—'
  }
}

type Row = {
  idx: number
  no: number
  ip: IndikatorParameter
  inp: IndikatorInput
  h: IndikatorHasil | undefined
}

/**
 * Tabel indikator satu aspek. `indeks` = indikator parameter yang ditampilkan (default semua);
 * indeks tetap sejajar dengan daftar indikator di parameter snapshot.
 */
export function IndikatorTabel({
  aspek,
  kolom,
  indeks,
  props,
}: {
  aspek: Aspek5C
  kolom: KolomBobot | null
  indeks?: number[]
  props: StepProps
}) {
  const { input, param, hasil, readOnly, ubah, statusField } = props
  const key = ASPEK_KEY[aspek]
  const aspekHasil = hasil?.[key]
  const tampil = indeks ?? param[key].map((_, i) => i)
  const data: Row[] = tampil.map((idx, i) => ({
    idx,
    no: i + 1,
    ip: param[key][idx],
    inp: input[key][idx],
    h: aspekHasil?.indikator[idx],
  }))

  const columns: ColumnsType<Row> = [
    { title: 'No', key: 'no', width: 44, render: (_, r) => r.no },
    {
      title: 'Indikator / Keterangan',
      key: 'label',
      render: (_, r) => (
        <Space direction="vertical" size={4} style={{ width: '100%', minWidth: 180 }}>
          <Space size={4} wrap>
            <Text>{r.ip.label}</Text>
            {r.ip.tipe !== 'MANUAL' ? <Tag color="geekblue">Otomatis</Tag> : null}
          </Space>
          {readOnly ? (
            r.inp.keterangan ? (
              <Text type="secondary" style={{ fontSize: 12 }}>
                {r.inp.keterangan}
              </Text>
            ) : null
          ) : (
            <Input
              size="small"
              placeholder="Keterangan (opsional)"
              value={r.inp.keterangan ?? ''}
              maxLength={500}
              onChange={(e) => {
                const v = e.target.value
                ubah((d) => {
                  d[key][r.idx].keterangan = v
                })
              }}
            />
          )}
        </Space>
      ),
    },
    {
      title: 'Bobot',
      key: 'bobot',
      width: 72,
      align: 'right',
      render: (_, r) => (
        <NilaiHitung>{fmtPersen(r.h?.bobot ?? (kolom ? (r.ip.bobot[kolom] ?? 0) : null))}</NilaiHitung>
      ),
    },
    {
      title: 'Skala',
      key: 'skala',
      width: 190,
      render: (_, r) => {
        if (r.ip.tipe === 'MANUAL') {
          return (
            <Select<number>
              style={{ width: '100%' }}
              allowClear
              placeholder="Pilih skala"
              value={r.inp.skala ?? undefined}
              disabled={readOnly}
              status={statusField(`${key}[${r.idx}].skala`)}
              options={SKALA_OPTIONS}
              onChange={(v) =>
                ubah((d) => {
                  d[key][r.idx].skala = v ?? null
                })
              }
            />
          )
        }
        const status = r.h?.statusAcuan
        const jenisAgunan = input.dataPemohon.jenisAgunan
        return (
          <Space direction="vertical" size={0}>
            {status && status !== 'OK' ? (
              <Text type={statusField(`${key}[${r.idx}]`) ? 'danger' : 'secondary'}>
                {STATUS_ACUAN[status]}
              </Text>
            ) : (
              <Text type="secondary">
                Acuan: {teksAcuan(r.ip.tipe, r.h?.nilaiAcuan ?? null, jenisAgunan)}
              </Text>
            )}
            <NilaiHitung strong>
              {r.h?.skala != null ? `${r.h.skala} – ${SKALA_LABEL[r.h.skala]}` : '—'}
            </NilaiHitung>
          </Space>
        )
      },
    },
    {
      title: 'Hasil',
      key: 'hasil',
      width: 80,
      align: 'right',
      render: (_, r) => <NilaiHitung>{fmtSkor(r.h?.hasil)}</NilaiHitung>,
    },
  ]

  return (
    <Table<Row>
      size="small"
      rowKey="idx"
      pagination={false}
      columns={columns}
      dataSource={data}
      scroll={{ x: 600 }}
      locale={{ emptyText: 'Tidak ada indikator' }}
      summary={() => (
        <Table.Summary.Row>
          <Table.Summary.Cell index={0} colSpan={2}>
            <Text strong>Jumlah</Text>
          </Table.Summary.Cell>
          <Table.Summary.Cell index={2} align="right">
            <NilaiHitung strong>{fmtPersen(aspekHasil?.totalBobot)}</NilaiHitung>
          </Table.Summary.Cell>
          <Table.Summary.Cell index={3} />
          <Table.Summary.Cell index={4} align="right">
            <NilaiHitung strong>{fmtSkor(aspekHasil?.jumlahHasil)}</NilaiHitung>
          </Table.Summary.Cell>
        </Table.Summary.Row>
      )}
    />
  )
}

export function KeteranganSkala() {
  return (
    <Text type="secondary">
      Skala: {[1, 2, 3, 4, 5].map((v) => `${v} ${SKALA_LABEL[v]}`).join(', ')}. Hasil = bobot ×
      skala; skor aspek = jumlah hasil, paling besar 5.
    </Text>
  )
}

/** Indikator dengan bobot > 0 pada kolom terpilih. */
export function indeksBerbobot(list: IndikatorParameter[], kolom: KolomBobot): number[] {
  return list.flatMap((ip, i) => ((ip.bobot[kolom] ?? 0) > 0 ? [i] : []))
}

export function SkorAspek({ aspek, skor }: { aspek: Aspek5C; skor: number | null | undefined }) {
  return (
    <Space size="small">
      <Text strong>Skor {ASPEK_META[aspek].label}:</Text>
      <Text strong style={{ fontSize: 18, fontVariantNumeric: 'tabular-nums' }}>
        {fmtSkor(skor)}
      </Text>
      <Text type="secondary">(maks. 5)</Text>
    </Space>
  )
}

/**
 * Capital dan Condition: kolom bobot dari Pekerjaan; hanya indikator berbobot > 0 yang
 * ditampilkan, dengan catatan bila aspek tidak dipakai untuk pekerjaan itu.
 */
export function AspekPekerjaanStep({ aspek, props }: { aspek: 'CAPITAL' | 'CONDITION'; props: StepProps }) {
  const pekerjaan = props.input.dataPemohon.pekerjaan
  const label = ASPEK_META[aspek].label
  if (!pekerjaan) {
    return (
      <Alert
        type="info"
        showIcon
        message={`Pilih Pekerjaan di langkah Data Pemohon untuk menentukan indikator ${label}.`}
      />
    )
  }
  const indeks = indeksBerbobot(props.param[ASPEK_KEY[aspek]], pekerjaan)
  if (indeks.length === 0) {
    return (
      <Alert
        type="info"
        showIcon
        message={`Aspek ${label} tidak dipakai untuk pemohon ${PEKERJAAN_LABEL[pekerjaan]}`}
        description={`Semua bobot indikator ${label} untuk ${PEKERJAAN_LABEL[pekerjaan]} bernilai 0%, sehingga skor ${label} = 0.`}
      />
    )
  }
  return (
    <Space direction="vertical" size="middle" style={{ width: '100%' }}>
      <Text type="secondary">
        Bobot kolom {PEKERJAAN_LABEL[pekerjaan]}. Indikator berbobot 0% tidak ditampilkan.
      </Text>
      <IndikatorTabel aspek={aspek} kolom={pekerjaan} indeks={indeks} props={props} />
      <KeteranganSkala />
      <SkorAspek aspek={aspek} skor={props.hasil?.[ASPEK_KEY[aspek]].skor} />
    </Space>
  )
}
