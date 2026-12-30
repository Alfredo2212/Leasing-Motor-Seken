import { useCallback, useEffect, useState } from 'react'
import { Navigate } from 'react-router-dom'
import { Alert, App, Button, Input, Select, Space, Spin, Table, Tag, Typography } from 'antd'
import { SaveOutlined, UndoOutlined } from '@ant-design/icons'
import {
  getSuratPkMapping,
  simpanSuratPkMapping,
  SuratPkBentrokError,
  type SuratPkMapping,
  type SuratPkMappingBaris,
  type SuratPkMappingPerubahan,
} from '../../../api/suratPk'
import { useBranding } from '../../../branding/BrandingContext'
import layout from '../../setting/SettingPage.module.css'
import styles from './SuratPk.module.css'
import { fmtWaktu } from './suratPkUi'

type Isian = { sumber: string; konstanta: string }

const MAKS_KONSTANTA = 200

const CATATAN: Record<string, string> = {
  NO_KONTRAK: 'Baru terisi setelah dropping disetujui.',
  NO_REKENING: 'Baru terisi setelah dropping disetujui.',
  NAMA_CABANG: 'Sebelum dropping, memakai cabang pembuat kredit.',
  TANGGAL_SISTEM: 'Mengikuti field Tanggal pada Surat PK.',
  DOMISILI_JIKA_BEDA: 'Bila domisili sama dengan KTP, rumus salin Alamat KTP dipertahankan.',
  STATUS_DAN_BIDANG: 'Contoh: Wirausaha - Perdagangan',
  USER_PENGUNDUH: 'Nama pengguna yang mengunduh file.',
  USER_PENYIMPAN: 'Nama pengguna yang terakhir menyimpan. Kosong sebelum Surat PK disimpan.',
}

const isianDari = (b: SuratPkMappingBaris): Isian => ({ sumber: b.sumber, konstanta: b.konstanta ?? '' })

const perluKonstanta = (b: SuratPkMappingBaris, sumber: string) =>
  b.pilihan.some((p) => p.kode === sumber && p.perluKonstanta)

const labelSumber = (b: SuratPkMappingBaris, sumber: string) =>
  b.pilihan.find((p) => p.kode === sumber)?.label ?? sumber

function sama(b: SuratPkMappingBaris, i: Isian, sumber: string, konstanta: string | null) {
  return i.sumber === sumber && (!perluKonstanta(b, sumber) || i.konstanta.trim() === (konstanta ?? ''))
}

const adalahBawaan = (b: SuratPkMappingBaris, i: Isian) => sama(b, i, b.sumberBawaan, b.konstantaBawaan)

/** Tab Master Kredit → Surat PK. Tersembunyi saat modul add-on mati. */
export function SuratPkMappingPage() {
  const { activeModules, loading } = useBranding()
  if (loading) {
    return (
      <div className={layout.panel} style={{ padding: 48, textAlign: 'center' }}>
        <Spin />
      </div>
    )
  }
  if (!activeModules.includes('SURAT_PK')) return <Navigate to="/master/kredit/produk" replace />
  return <PengaturanMapping />
}

function PengaturanMapping() {
  const { message } = App.useApp()
  const [data, setData] = useState<SuratPkMapping | null>(null)
  const [isian, setIsian] = useState<Record<string, Isian>>({})
  const [error, setError] = useState<string | null>(null)
  const [bentrok, setBentrok] = useState<string | null>(null)
  const [menyimpan, setMenyimpan] = useState(false)
  const [diperiksa, setDiperiksa] = useState(false)

  const terapkan = useCallback((m: SuratPkMapping) => {
    setData(m)
    setIsian(Object.fromEntries(m.baris.map((b) => [b.kode, isianDari(b)])))
    setBentrok(null)
    setDiperiksa(false)
  }, [])

  const load = useCallback(async () => {
    setError(null)
    setData(null)
    try {
      terapkan(await getSuratPkMapping())
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Gagal memuat pengaturan Surat PK')
    }
  }, [terapkan])

  useEffect(() => {
    void load()
  }, [load])

  if (error || !data) {
    return (
      <div className={layout.panel} style={error ? undefined : { padding: 48, textAlign: 'center' }}>
        {error ? (
          <Alert
            type="error"
            showIcon
            message={error}
            action={
              <Button size="small" onClick={() => void load()}>
                Muat ulang
              </Button>
            }
          />
        ) : (
          <Spin />
        )}
      </div>
    )
  }

  const diubah = data.baris.filter((b) => !sama(b, isian[b.kode], b.sumber, b.konstanta))
  const kosong = (b: SuratPkMappingBaris) =>
    perluKonstanta(b, isian[b.kode].sumber) && !isian[b.kode].konstanta.trim()
  const ubah = (kode: string, i: Isian) => setIsian((prev) => ({ ...prev, [kode]: i }))

  const simpan = async () => {
    const salah = diubah.find(kosong)
    if (salah) {
      setDiperiksa(true)
      message.error(`Konstanta teks untuk ${salah.label} wajib diisi.`)
      return
    }
    const perubahan: SuratPkMappingPerubahan[] = diubah.map((b) => {
      const i = isian[b.kode]
      return {
        kode: b.kode,
        sumber: i.sumber,
        konstanta: perluKonstanta(b, i.sumber) ? i.konstanta.trim() : null,
        bawaan: adalahBawaan(b, i),
      }
    })
    setMenyimpan(true)
    try {
      terapkan(await simpanSuratPkMapping(data.versi, perubahan))
      message.success('Pengaturan Surat PK berhasil disimpan')
    } catch (err) {
      const pesan = err instanceof Error ? err.message : 'Gagal menyimpan pengaturan Surat PK'
      if (err instanceof SuratPkBentrokError) setBentrok(pesan)
      else message.error(pesan)
    } finally {
      setMenyimpan(false)
    }
  }

  const tombol = (
    <Space wrap>
      {diubah.length > 0 ? (
        <>
          <Typography.Text type="warning">Ada perubahan belum disimpan</Typography.Text>
          <Button disabled={menyimpan} onClick={() => terapkan(data)}>
            Batal
          </Button>
        </>
      ) : null}
      <Button
        type="primary"
        icon={<SaveOutlined />}
        loading={menyimpan}
        disabled={diubah.length === 0}
        onClick={() => void simpan()}
      >
        Simpan
      </Button>
    </Space>
  )

  return (
    <div className={`${layout.panel} ${styles.stack}`}>
      <div className={styles.toolbar}>
        <div>
          <div>
            Atur sumber data untuk isian Surat PK. Pengaturan berlaku untuk semua cabang. Isian yang sudah
            diubah pada Surat PK tetap dipertahankan.
          </div>
          <Typography.Text type="secondary">
            {data.diubahPada
              ? `Terakhir diubah oleh ${data.diubahOleh ?? '—'} pada ${fmtWaktu(data.diubahPada)}`
              : 'Memakai pengaturan bawaan'}
          </Typography.Text>
        </div>
        {tombol}
      </div>
      {bentrok ? (
        <Alert
          type="error"
          showIcon
          message={bentrok}
          action={
            <Button size="small" onClick={() => void load()}>
              Muat ulang
            </Button>
          }
        />
      ) : null}
      <Table<SuratPkMappingBaris>
        rowKey="kode"
        size="middle"
        pagination={false}
        dataSource={data.baris}
        scroll={{ x: 720 }}
        columns={[
          {
            title: 'Isian',
            key: 'isian',
            width: 210,
            render: (_, b) => (
              <>
                <div>{b.label}</div>
                <div className={styles.source}>Sel {b.sel}</div>
              </>
            ),
          },
          {
            title: 'Sumber data',
            key: 'sumber',
            render: (_, b) => {
              const i = isian[b.kode]
              if (b.pilihan.length === 1) {
                return (
                  <>
                    <div>{labelSumber(b, i.sumber)}</div>
                    <div className={styles.source}>Diisi staf pada layar Surat PK.</div>
                  </>
                )
              }
              return (
                <div className={styles.mappingInput}>
                  <Select
                    aria-label={`Sumber ${b.label}`}
                    style={{ width: 280, maxWidth: '100%' }}
                    value={i.sumber}
                    disabled={menyimpan}
                    options={b.pilihan.map((p) => ({ value: p.kode, label: p.label }))}
                    onChange={(sumber) =>
                      ubah(b.kode, { sumber, konstanta: i.konstanta || b.konstantaBawaan || '' })
                    }
                  />
                  {perluKonstanta(b, i.sumber) ? (
                    <Input
                      aria-label={`Konstanta ${b.label}`}
                      style={{ width: 210, maxWidth: '100%' }}
                      placeholder="Teks tetap"
                      maxLength={MAKS_KONSTANTA}
                      value={i.konstanta}
                      disabled={menyimpan}
                      status={diperiksa && kosong(b) ? 'error' : undefined}
                      onChange={(e) => ubah(b.kode, { ...i, konstanta: e.target.value })}
                    />
                  ) : null}
                  {diperiksa && kosong(b) ? (
                    <div className={`${styles.error} ${styles.fullRow}`}>Konstanta teks wajib diisi.</div>
                  ) : null}
                  {CATATAN[i.sumber] ? (
                    <div className={`${styles.source} ${styles.fullRow}`}>{CATATAN[i.sumber]}</div>
                  ) : null}
                </div>
              )
            },
          },
          {
            title: 'Bawaan',
            key: 'bawaan',
            width: 220,
            render: (_, b) =>
              adalahBawaan(b, isian[b.kode]) ? (
                <Tag bordered={false}>Bawaan</Tag>
              ) : (
                <>
                  <div className={styles.source}>
                    {labelSumber(b, b.sumberBawaan)}
                    {b.konstantaBawaan ? `: ${b.konstantaBawaan}` : ''}
                  </div>
                  <Button
                    type="link"
                    size="small"
                    className={styles.revert}
                    icon={<UndoOutlined />}
                    disabled={menyimpan}
                    aria-label={`Kembalikan ${b.label} ke bawaan`}
                    onClick={() =>
                      ubah(b.kode, { sumber: b.sumberBawaan, konstanta: b.konstantaBawaan ?? '' })
                    }
                  >
                    Kembalikan ke bawaan
                  </Button>
                </>
              ),
          },
        ]}
      />
      <div style={{ display: 'flex', justifyContent: 'flex-end' }}>{tombol}</div>
    </div>
  )
}
