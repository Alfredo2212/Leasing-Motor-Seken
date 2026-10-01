import { useCallback, useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { Alert, Button, Space, Spin, Table, Tag, Typography, message } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import {
  getLaporanNasabahDetail,
  type LaporanNasabahDetail,
  type LaporanNasabahRekeningKredit,
} from '../../api/laporanNasabah'
import styles from './NominatifKredit.module.css'

const { Title, Text } = Typography

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '—'
  const [y, m, d] = iso.split('-')
  if (!y || !m || !d) return iso
  return `${d}/${m}/${y}`
}

function labelStatusKredit(status: string) {
  switch (status) {
    case 'ACTIVE':
      return { text: 'Aktif', color: 'green' }
    case 'PAID_OFF':
      return { text: 'Lunas', color: 'blue' }
    case 'MENUNGGU_OTORISASI_DROPPING':
      return { text: 'Menunggu Otorisasi', color: 'gold' }
    case 'DITOLAK':
      return { text: 'Ditolak', color: 'red' }
    default:
      return { text: status, color: 'default' }
  }
}

function classifyLoadError(msg: string): { type: 'warning' | 'error'; title: string } {
  const lower = msg.toLowerCase()
  if (lower.includes('draft')) {
    return { type: 'warning', title: 'Nasabah draft tidak ditampilkan' }
  }
  if (lower.includes('tidak ditemukan') || lower.includes('not found')) {
    return { type: 'error', title: 'Nasabah tidak ditemukan' }
  }
  if (lower.includes('akses') || lower.includes('izin') || lower.includes('forbidden')) {
    return { type: 'error', title: 'Akses ditolak' }
  }
  return { type: 'error', title: 'Gagal memuat detail' }
}

export function LaporanNasabahDetailPage() {
  const { debiturId: rawId } = useParams()
  const navigate = useNavigate()
  const debiturId = Number(rawId)
  const idValid = Number.isFinite(debiturId) && debiturId > 0

  const [loading, setLoading] = useState(false)
  const [data, setData] = useState<LaporanNasabahDetail | null>(null)
  const [loadError, setLoadError] = useState<string | null>(null)

  const load = useCallback(async () => {
    if (!idValid) {
      setData(null)
      setLoadError('ID nasabah tidak valid.')
      return
    }
    setLoading(true)
    setLoadError(null)
    try {
      const detail = await getLaporanNasabahDetail(debiturId)
      setData(detail)
    } catch (err) {
      setData(null)
      const msg = err instanceof Error ? err.message : 'Gagal memuat detail nasabah'
      setLoadError(msg)
      message.error(msg)
    } finally {
      setLoading(false)
    }
  }, [idValid, debiturId])

  useEffect(() => {
    void load()
  }, [load])

  const rekeningColumns: ColumnsType<LaporanNasabahRekeningKredit> = [
    {
      title: 'No. Rekening Kredit',
      dataIndex: 'nomorRekeningKredit',
      width: 180,
      render: (v: string | null) => (
        <span className={styles.nasabahNama}>{v || '—'}</span>
      ),
    },
    {
      title: 'Nomor Kontrak',
      dataIndex: 'nomorKontrak',
      width: 160,
      render: (v: string | null) => v || '—',
    },
    {
      title: 'Produk',
      render: (_, r) => {
        if (!r.produkNama && !r.produkKode) return '—'
        return (
          <>
            {r.produkNama ?? '—'}
            {r.produkKode ? <Text type="secondary"> ({r.produkKode})</Text> : null}
          </>
        )
      },
    },
    {
      title: 'Status',
      dataIndex: 'statusKredit',
      width: 160,
      render: (v: string) => {
        const s = labelStatusKredit(v)
        return <Tag color={s.color}>{s.text}</Tag>
      },
    },
  ]

  const identitas = data?.identitas
  const rekening = data?.rekeningKredit ?? []
  const errMeta = loadError ? classifyLoadError(loadError) : null

  return (
    <div className={styles.page}>
      <div className={styles.header}>
        <div>
          <Title level={3} className={styles.title}>
            Laporan Nasabah — Detail
          </Title>
          <p className={styles.subtitle}>
            Ringkasan identitas dan daftar rekening kredit milik satu CIF. Mutasi menyusul.
          </p>
        </div>
        <Space wrap>
          {identitas ? (
            identitas.aktif ? (
              <Tag color="green">Aktif</Tag>
            ) : (
              <Tag color="default">Tidak aktif</Tag>
            )
          ) : null}
          {identitas?.status ? <Tag color="blue">{identitas.status}</Tag> : null}
        </Space>
      </div>

      {data ? (
        <Alert
          type="info"
          showIcon
          className={styles.posisiAlert}
          message={`Posisi per tanggal sistem: ${formatDateId(data.tanggalSistem)}`}
          description="Data identitas dan rekening mengikuti kondisi terkini di database."
        />
      ) : null}

      {loadError && !loading ? (
        <Alert
          type={errMeta?.type ?? 'error'}
          showIcon
          className={styles.errorAlert}
          message={errMeta?.title ?? 'Gagal memuat detail'}
          description={loadError}
          action={
            <Space wrap>
              {idValid ? (
                <Button size="small" onClick={() => void load()}>
                  Coba lagi
                </Button>
              ) : null}
              <Button size="small" onClick={() => navigate('/pelaporan/nasabah')}>
                Kembali
              </Button>
            </Space>
          }
        />
      ) : null}

      <Spin spinning={loading}>
        {data && identitas ? (
          <>
            <div className={`${styles.detailCard} ${styles.blockGap}`}>
              <p className={styles.sectionTitle}>Data Nasabah</p>
              <div className={styles.detailGrid}>
                <div>
                  <span className={styles.fieldLabel}>CIF</span>
                  <div className={styles.fieldValue}>{identitas.cif ?? '—'}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Nama</span>
                  <div className={styles.fieldValue}>{identitas.nama ?? '—'}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>NIK</span>
                  <div className={styles.fieldValue}>{identitas.nik ?? '—'}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>No. Handphone</span>
                  <div className={styles.fieldValue}>{identitas.hp ?? '—'}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Alamat</span>
                  <div className={styles.fieldValue}>{identitas.alamatRingkas ?? '—'}</div>
                </div>
                <div>
                  <span className={styles.fieldLabel}>Status aktif</span>
                  <div className={styles.fieldValue}>
                    {identitas.aktif ? 'Aktif' : 'Tidak aktif'}
                    {identitas.status ? (
                      <Text type="secondary"> · {identitas.status}</Text>
                    ) : null}
                  </div>
                </div>
              </div>
            </div>

            <div className={`${styles.tableCard} ${styles.blockGap}`}>
              <p className={styles.sectionTitle}>Rekening Kredit</p>
              {rekening.length === 0 ? (
                <Alert
                  type="info"
                  showIcon
                  message="Belum ada rekening kredit"
                  description="Nasabah ini belum memiliki rekening kredit (bukan draft). Mutasi juga akan kosong."
                />
              ) : (
                <Table
                  rowKey="loanContractId"
                  size="middle"
                  pagination={false}
                  columns={rekeningColumns}
                  dataSource={rekening}
                  scroll={{ x: 720 }}
                />
              )}
              <p className={styles.hintText}>
                Daftar norek saja — detail penuh rekening ada di Nominatif Kredit.
              </p>
            </div>

            <div className={`${styles.tableCard} ${styles.blockGap}`}>
              <p className={styles.sectionTitle}>Mutasi</p>
              <Alert
                type="info"
                showIcon
                message="Mutasi menyusul"
                description="Tabel mutasi gabungan (jurnal + teller) akan ditambahkan pada fase berikutnya."
              />
            </div>

            <div className={styles.footerBar}>
              <Button onClick={() => navigate('/pelaporan/nasabah')}>Kembali</Button>
              <Text type="secondary">
                Atau buka <Link to="/pelaporan/nasabah">console laporan nasabah</Link>
              </Text>
            </div>
          </>
        ) : loading ? (
          <div className={styles.loadingPlaceholder}>
            <Text type="secondary">Memuat detail nasabah…</Text>
          </div>
        ) : null}
      </Spin>
    </div>
  )
}
