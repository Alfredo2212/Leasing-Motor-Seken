import { useCallback, useEffect, useState } from 'react'
import { useLocation, useNavigate, useParams } from 'react-router-dom'
import { Alert, App, Button, Space, Spin, Typography } from 'antd'
import { ArrowLeftOutlined, DownloadOutlined, FileExcelOutlined } from '@ant-design/icons'
import {
  getSuratPk,
  unduhSuratPk,
  type SuratPkBagian,
  type SuratPkDetail,
  type SuratPkField,
} from '../../../api/suratPk'
import { SettingPageLayout } from '../../setting/SettingPageLayout'
import layout from '../../setting/SettingPage.module.css'
import styles from './SuratPk.module.css'
import { fmtNilai, fmtTanggal, StatusKreditTag } from './suratPkUi'

const LEBAR = new Set(['HARI_TANGGAL', 'ALAMAT_KTP', 'ALAMAT_SEKARANG', 'ALAMAT_PERUSAHAAN', 'BPKB_ALAMAT', 'PENJAMIN_ALAMAT'])

/** Subjudul di dalam satu bagian, mengikuti susunan sheet Inputan. */
const SUBJUDUL: Record<string, string> = {
  PASANGAN_NAMA: 'Istri / Suami',
  HARGA_OTR: 'Harga dan Pembayaran',
}

function kelompokkan(fields: SuratPkField[]) {
  const kelompok: { judul: string | null; fields: SuratPkField[] }[] = []
  for (const f of fields) {
    const judul = SUBJUDUL[f.kode] ?? null
    if (judul || kelompok.length === 0) kelompok.push({ judul, fields: [] })
    kelompok[kelompok.length - 1].fields.push(f)
  }
  return kelompok
}

function FieldView({ field }: { field: SuratPkField }) {
  const nilai = fmtNilai(field)
  return (
    <div className={`${styles.field} ${LEBAR.has(field.kode) ? styles.wide : ''}`}>
      <dt className={styles.label}>{field.label}</dt>
      <dd className={`${styles.value} ${nilai == null ? styles.empty : ''}`}>{nilai ?? '—'}</dd>
      <dd className={styles.source}>Sumber: {field.sumber}</dd>
    </div>
  )
}

function InfoAgunan({ jumlah }: { jumlah: number }) {
  if (jumlah === 1) return null
  return (
    <Alert
      type="info"
      showIcon
      style={{ marginBottom: 16 }}
      message={
        jumlah === 0
          ? 'Kredit ini belum memiliki agunan lengkap. Data kendaraan dibiarkan kosong.'
          : `Kredit ini memiliki ${jumlah} agunan lengkap. Pemilihan agunan belum tersedia, jadi data kendaraan dibiarkan kosong.`
      }
    />
  )
}

function BagianView({ bagian, jumlahAgunan }: { bagian: SuratPkBagian; jumlahAgunan: number }) {
  return (
    <section className={layout.panel} aria-label={bagian.label}>
      <h2 className={styles.sectionTitle}>{bagian.label}</h2>
      {bagian.kode === 'DATA_KENDARAAN' ? <InfoAgunan jumlah={jumlahAgunan} /> : null}
      {kelompokkan(bagian.fields).map((k) => (
        <div key={k.judul ?? bagian.kode}>
          {k.judul ? <h3 className={styles.groupTitle}>{k.judul}</h3> : null}
          <dl className={styles.grid}>
            {k.fields.map((f) => (
              <FieldView key={f.kode} field={f} />
            ))}
          </dl>
        </div>
      ))}
    </section>
  )
}

/** Preview baca-saja isian Surat PK dan tombol unduh Excel. */
export function SuratPkDetailPage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const location = useLocation()
  const { id } = useParams()
  const kreditId = Number(id)
  const daftar = `/pengajuan/surat-pk${(location.state as { daftar?: string } | null)?.daftar ?? ''}`

  const [detail, setDetail] = useState<SuratPkDetail | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [mengunduh, setMengunduh] = useState(false)

  const load = useCallback(async () => {
    setLoading(true)
    setError(null)
    setDetail(null)
    try {
      if (!Number.isInteger(kreditId) || kreditId <= 0) {
        throw new Error('Kredit tidak ditemukan.')
      }
      setDetail(await getSuratPk(kreditId))
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Gagal memuat Surat PK')
    } finally {
      setLoading(false)
    }
  }, [kreditId])

  useEffect(() => {
    void load()
  }, [load])

  const unduh = async () => {
    setMengunduh(true)
    try {
      const namaFile = await unduhSuratPk(kreditId)
      message.success(`${namaFile} berhasil diunduh`)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal mengunduh Excel Surat PK')
    } finally {
      setMengunduh(false)
    }
  }

  const tombolUnduh = (
    <Button type="primary" icon={<DownloadOutlined />} loading={mengunduh} onClick={() => void unduh()}>
      Unduh Excel
    </Button>
  )
  const kredit = detail?.kredit

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Pengajuan Kredit', to: '/pengajuan' },
        { label: 'Surat PK', to: daftar },
        { label: kredit?.noReferensi ?? 'Detail' },
      ]}
      title={kredit ? `${kredit.noReferensi ?? ''} — ${kredit.namaNasabah ?? ''}` : 'Surat PK'}
      description="Pratinjau isian yang akan ditulis ke file Excel"
      icon={<FileExcelOutlined />}
      actions={
        <Space wrap>
          <Button icon={<ArrowLeftOutlined />} onClick={() => navigate(daftar)}>
            Kembali
          </Button>
          {detail ? tombolUnduh : null}
        </Space>
      }
    >
      {loading ? (
        <div className={layout.panel} style={{ padding: 48, textAlign: 'center' }}>
          <Spin />
        </div>
      ) : error || !detail || !kredit ? (
        <div className={layout.panel}>
          <Alert
            type="error"
            showIcon
            message={error ?? 'Gagal memuat Surat PK'}
            action={
              <Button size="small" onClick={() => void load()}>
                Muat ulang
              </Button>
            }
          />
        </div>
      ) : (
        <div className={styles.stack}>
          <div className={layout.panel}>
            <Space size="middle" wrap>
              <StatusKreditTag status={kredit.status} />
              <Typography.Text type="secondary">CIF: {kredit.cif ?? '—'}</Typography.Text>
              <Typography.Text type="secondary">No. Kontrak: {kredit.nomorKontrak ?? '—'}</Typography.Text>
              <Typography.Text type="secondary">Cabang: {kredit.kodeCabang ?? '—'}</Typography.Text>
              <Typography.Text type="secondary">
                Tanggal sistem: {fmtTanggal(detail.tanggalSistem)}
              </Typography.Text>
            </Space>
            <div style={{ marginTop: 8 }}>
              <Typography.Text type="secondary">
                Data masih baca-saja. File Excel berisi semua sheet dan tetap dapat diunduh meski ada
                data kosong.
              </Typography.Text>
            </div>
          </div>
          {detail.bagian.map((b) => (
            <BagianView key={b.kode} bagian={b} jumlahAgunan={detail.jumlahAgunan} />
          ))}
          <div style={{ display: 'flex', justifyContent: 'flex-end' }}>{tombolUnduh}</div>
        </div>
      )}
    </SettingPageLayout>
  )
}
