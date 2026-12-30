import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { useLocation, useNavigate, useParams } from 'react-router-dom'
import { Alert, App, Button, DatePicker, Input, Select, Space, Spin, Tag, Typography } from 'antd'
import {
  ArrowLeftOutlined,
  DownloadOutlined,
  FileExcelOutlined,
  SaveOutlined,
  UndoOutlined,
  WarningOutlined,
} from '@ant-design/icons'
import dayjs from 'dayjs'
import {
  getHariTanggal,
  getSuratPk,
  simpanSuratPk,
  SuratPkBentrokError,
  unduhSuratPk,
  type SuratPkAgunan,
  type SuratPkDetail,
  type SuratPkField,
} from '../../../api/suratPk'
import { SettingPageLayout } from '../../setting/SettingPageLayout'
import layout from '../../setting/SettingPage.module.css'
import styles from './SuratPk.module.css'
import {
  ANGKA_BIASA,
  bacaAngka,
  daftarPerubahan,
  editKetik,
  editRevert,
  nilaiAsli,
  nilaiEfektif,
  salahIsian,
  sedangDiubah,
  tampilAngka,
  type Edit,
  type Edits,
} from './suratPkForm'
import { fmtNilai, fmtTanggal, fmtWaktu, StatusKreditTag } from './suratPkUi'

const LEBAR = new Set(['HARI_TANGGAL', 'ALAMAT_KTP', 'ALAMAT_SEKARANG', 'ALAMAT_PERUSAHAAN', 'BPKB_ALAMAT', 'PENJAMIN_ALAMAT'])

/** Subjudul di dalam satu bagian, mengikuti susunan sheet Inputan. */
const SUBJUDUL: Record<string, string> = {
  PASANGAN_NAMA: 'Istri / Suami',
  HARGA_OTR: 'Harga dan Pembayaran',
}

const TANGGAL_MIN = dayjs('1900-03-01')
const TANGGAL_MAKS = dayjs('9999-12-31')

function kelompokkan(fields: SuratPkField[]) {
  const kelompok: { judul: string | null; fields: SuratPkField[] }[] = []
  for (const f of fields) {
    const judul = SUBJUDUL[f.kode] ?? null
    if (judul || kelompok.length === 0) kelompok.push({ judul, fields: [] })
    kelompok[kelompok.length - 1].fields.push(f)
  }
  return kelompok
}

function pesanError(err: unknown, cadangan: string) {
  return err instanceof Error ? err.message : cadangan
}

function labelAgunan(a: SuratPkAgunan) {
  return `${a.merkTipe || 'Kendaraan'} · ${a.nomorPolisi || '—'} · BPKB ${a.nomorBpkb || '—'}`
}

function IsianField({
  field,
  nilai,
  salah,
  disabled,
  onChange,
}: {
  field: SuratPkField
  nilai: string
  salah: boolean
  disabled: boolean
  onChange: (v: string) => void
}) {
  const id = `suratpk-${field.kode}`
  if (field.tipe === 'TANGGAL') {
    return (
      <DatePicker
        id={id}
        style={{ width: '100%' }}
        format="DD/MM/YYYY"
        placeholder="Pilih tanggal"
        value={nilai ? dayjs(nilai) : null}
        minDate={TANGGAL_MIN}
        maxDate={TANGGAL_MAKS}
        allowClear={!field.wajib}
        disabled={disabled}
        onChange={(d) => onChange(d ? d.format('YYYY-MM-DD') : '')}
      />
    )
  }
  if (field.tipe === 'ANGKA') {
    return (
      <Input
        id={id}
        inputMode={ANGKA_BIASA.has(field.kode) ? 'numeric' : 'decimal'}
        prefix={ANGKA_BIASA.has(field.kode) ? undefined : 'Rp'}
        suffix={field.kode === 'JANGKA_WAKTU' ? 'bulan' : undefined}
        value={tampilAngka(field.kode, nilai)}
        status={salah ? 'error' : undefined}
        disabled={disabled}
        onChange={(e) => onChange(bacaAngka(field.kode, e.target.value))}
      />
    )
  }
  const props = {
    id,
    value: nilai,
    disabled,
    maxLength: 32767,
    onChange: (e: { target: { value: string } }) => onChange(e.target.value),
  }
  return LEBAR.has(field.kode) ? <Input.TextArea {...props} autoSize={{ minRows: 1, maxRows: 5 }} /> : <Input {...props} />
}

function FieldView({
  field,
  edit,
  asli,
  nilai,
  diubah,
  salah,
  bolehEdit,
  sibuk,
  onChange,
  onRevert,
}: {
  field: SuratPkField
  edit: Edit | undefined
  asli: string | null
  nilai: string | null
  diubah: boolean
  salah: string | null
  bolehEdit: boolean
  sibuk: boolean
  onChange: (v: string) => void
  onRevert: () => void
}) {
  const overwrite = diubah && !field.manual
  const asliBerubah = field.asliBerubah && !edit
  const bisaDiisi = bolehEdit && !field.terkunci
  const tampil = fmtNilai(field, nilai)
  return (
    <div
      className={`${styles.field} ${LEBAR.has(field.kode) ? styles.wide : ''} ${overwrite ? styles.changed : ''}`}
      data-field={field.kode}
    >
      <div className={styles.labelRow}>
        <label className={styles.label} htmlFor={bisaDiisi ? `suratpk-${field.kode}` : undefined}>
          {field.label}
        </label>
        {overwrite ? (
          <Tag color="blue" bordered={false}>
            Diubah
          </Tag>
        ) : null}
        {bisaDiisi && diubah ? (
          <Button
            type="link"
            size="small"
            className={styles.revert}
            icon={<UndoOutlined />}
            disabled={sibuk}
            aria-label={`${field.manual ? 'Kosongkan' : 'Kembalikan'} ${field.label}`}
            onClick={onRevert}
          >
            {field.manual ? 'Kosongkan' : 'Kembalikan'}
          </Button>
        ) : null}
      </div>
      {bisaDiisi ? (
        <IsianField
          field={field}
          nilai={edit && !edit.revert ? edit.nilai : (nilai ?? '')}
          salah={salah != null}
          disabled={sibuk}
          onChange={onChange}
        />
      ) : (
        <div className={`${styles.value} ${tampil == null ? styles.empty : ''}`}>{tampil ?? '—'}</div>
      )}
      {salah ? <div className={styles.error}>{salah}</div> : null}
      <div className={styles.source}>Sumber: {field.sumber}</div>
      {overwrite ? (
        <div className={styles.source}>
          Nilai asli: {fmtNilai(field, asli) ?? '(kosong)'}
        </div>
      ) : null}
      {asliBerubah ? (
        <div className={styles.stale}>
          <WarningOutlined /> Nilai asli berubah sejak disimpan. Sebelumnya:{' '}
          {fmtNilai(field, field.nilaiAsliLama) ?? '(kosong)'}
        </div>
      ) : null}
    </div>
  )
}

function InfoAgunan({
  detail,
  sibuk,
  onPilih,
}: {
  detail: SuratPkDetail
  sibuk: boolean
  onPilih: (id: number) => void
}) {
  if (detail.jumlahAgunan === 0) {
    return (
      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 16 }}
        message={
          detail.bolehSimpan
            ? 'Kredit ini belum memiliki agunan lengkap. Data kendaraan dapat diisi manual.'
            : 'Kredit ini belum memiliki agunan lengkap.'
        }
      />
    )
  }
  if (detail.jumlahAgunan === 1) return null
  const terpilih = detail.agunan.find((a) => a.id === detail.agunanId)
  return (
    <div className={styles.picker}>
      <label className={styles.label} htmlFor="suratpk-agunan">
        Agunan yang dipakai
      </label>
      {detail.bolehSimpan ? (
        <Select<number>
          id="suratpk-agunan"
          style={{ width: 520, maxWidth: '100%' }}
          placeholder="Pilih satu agunan"
          value={detail.agunanId ?? undefined}
          disabled={sibuk}
          options={detail.agunan.map((a) => ({ value: a.id, label: labelAgunan(a) }))}
          onChange={onPilih}
        />
      ) : (
        <div className={styles.value}>{terpilih ? labelAgunan(terpilih) : 'Belum dipilih'}</div>
      )}
      {detail.agunanId == null ? (
        <Alert
          type="info"
          showIcon
          style={{ marginTop: 12 }}
          message={`Kredit ini memiliki ${detail.jumlahAgunan} agunan lengkap. Data kendaraan dibiarkan kosong sampai satu agunan dipilih.`}
        />
      ) : null}
    </div>
  )
}

/** Isian Surat PK: lihat, ubah, kembalikan, simpan, dan unduh Excel. */
export function SuratPkDetailPage() {
  const { message, modal } = App.useApp()
  const navigate = useNavigate()
  const location = useLocation()
  const { id } = useParams()
  const kreditId = Number(id)
  const daftar = `/pengajuan/surat-pk${(location.state as { daftar?: string } | null)?.daftar ?? ''}`

  const [detail, setDetail] = useState<SuratPkDetail | null>(null)
  const [agunanAwal, setAgunanAwal] = useState<number | null>(null)
  const [edits, setEdits] = useState<Edits>({})
  const [hariTanggal, setHariTanggal] = useState<Record<string, string | null>>({})
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [bentrok, setBentrok] = useState<string | null>(null)
  const [menyimpan, setMenyimpan] = useState(false)
  const [mengunduh, setMengunduh] = useState(false)
  const [memuatAgunan, setMemuatAgunan] = useState(false)
  const sibuk = menyimpan || mengunduh || memuatAgunan

  const terapkan = useCallback((d: SuratPkDetail) => {
    setDetail(d)
    setAgunanAwal(d.agunanId)
    setEdits({})
    setBentrok(null)
  }, [])

  const load = useCallback(async () => {
    setLoading(true)
    setError(null)
    setDetail(null)
    try {
      if (!Number.isInteger(kreditId) || kreditId <= 0) {
        throw new Error('Kredit tidak ditemukan.')
      }
      terapkan(await getSuratPk(kreditId))
    } catch (err) {
      setError(pesanError(err, 'Gagal memuat Surat PK'))
    } finally {
      setLoading(false)
    }
  }, [kreditId, terapkan])

  useEffect(() => {
    void load()
  }, [load])

  const fields = useMemo(() => detail?.bagian.flatMap((b) => b.fields) ?? [], [detail])
  const semua = useMemo(() => new Map(fields.map((f) => [f.kode, f])), [fields])
  const perubahan = useMemo(() => daftarPerubahan(fields, edits), [fields, edits])
  const berubah = detail != null && (perubahan.length > 0 || detail.agunanId !== agunanAwal)
  const jumlahStale = fields.filter((f) => f.asliBerubah && !edits[f.kode]).length

  // Pratinjau Hari dan tanggal saat Tanggal diubah.
  const tgl = semua.get('TANGGAL')
  const tglBaru = tgl && edits.TANGGAL && semua.get('HARI_TANGGAL')?.ikutTanggal ? nilaiEfektif(tgl, edits, tgl.nilaiAsli) : null
  useEffect(() => {
    if (!tglBaru || tglBaru in hariTanggal) return
    let batal = false
    getHariTanggal(tglBaru)
      .then((teks) => {
        if (!batal) setHariTanggal((h) => ({ ...h, [tglBaru]: teks }))
      })
      .catch(() => {
        // Nilai tetap dihitung server saat disimpan.
      })
    return () => {
      batal = true
    }
  }, [tglBaru, hariTanggal])

  const konfirmasiTinggal = useCallback(
    (lanjut: () => void) =>
      modal.confirm({
        title: 'Tinggalkan halaman?',
        content: 'Perubahan yang belum disimpan akan hilang.',
        okText: 'Tinggalkan',
        cancelText: 'Batal',
        okButtonProps: { danger: true },
        onOk: lanjut,
      }),
    [modal],
  )

  useEffect(() => {
    if (!berubah) return
    const cegahTutup = (e: BeforeUnloadEvent) => e.preventDefault()
    let lolos = false
    // Breadcrumb memakai tombol biasa, jadi kliknya dicegat di sini.
    const cegahKlik = (e: MouseEvent) => {
      const target = (e.target as Element | null)?.closest?.(`button.${layout.crumbLink}`)
      if (lolos || !(target instanceof HTMLElement)) return
      e.preventDefault()
      e.stopPropagation()
      konfirmasiTinggal(() => {
        lolos = true
        target.click()
        lolos = false
      })
    }
    window.addEventListener('beforeunload', cegahTutup)
    document.addEventListener('click', cegahKlik, true)
    return () => {
      window.removeEventListener('beforeunload', cegahTutup)
      document.removeEventListener('click', cegahKlik, true)
    }
  }, [berubah, konfirmasiTinggal])

  const setEdit = (kode: string, e: Edit | undefined) =>
    setEdits((prev) => {
      const next = { ...prev }
      if (e) next[kode] = e
      else delete next[kode]
      return next
    })

  const tanganiError = (err: unknown, cadangan: string) => {
    const pesan = pesanError(err, cadangan)
    if (err instanceof SuratPkBentrokError) {
      setBentrok(pesan)
      modal.confirm({
        title: 'Data Surat PK telah berubah',
        content: `${pesan} Perubahan Anda yang belum disimpan akan hilang saat dimuat ulang.`,
        okText: 'Muat ulang',
        cancelText: 'Nanti',
        onOk: () => void load(),
      })
    } else {
      message.error(pesan)
    }
  }

  const simpan = async (): Promise<boolean> => {
    if (!detail) return false
    const salah = fields.find((f) => salahIsian(f, edits))
    if (salah) {
      message.error(`${salah.label}: ${salahIsian(salah, edits)}`)
      document.getElementById(`suratpk-${salah.kode}`)?.focus()
      return false
    }
    setMenyimpan(true)
    try {
      terapkan(
        await simpanSuratPk(kreditId, {
          versi: detail.versi,
          nasabahId: detail.nasabahId,
          agunanId: detail.agunanId,
          perubahan,
        }),
      )
      message.success('Surat PK berhasil disimpan')
      return true
    } catch (err) {
      tanganiError(err, 'Gagal menyimpan Surat PK')
      return false
    } finally {
      setMenyimpan(false)
    }
  }

  const unduh = async () => {
    setMengunduh(true)
    try {
      const namaFile = await unduhSuratPk(kreditId)
      message.success(`${namaFile} berhasil diunduh`)
    } catch (err) {
      message.error(pesanError(err, 'Gagal mengunduh Excel Surat PK'))
    } finally {
      setMengunduh(false)
    }
  }

  const klikUnduh = () => {
    if (!berubah) {
      void unduh()
      return
    }
    modal.confirm({
      title: 'Ada perubahan yang belum disimpan',
      content: 'File Excel memakai data yang sudah disimpan. Simpan perubahan sebelum mengunduh?',
      okText: 'Simpan & Unduh',
      cancelText: 'Batal',
      onOk: async () => {
        if (await simpan()) void unduh()
      },
    })
  }

  const muatAgunan = async (agunanId: number) => {
    if (!detail) return
    setMemuatAgunan(true)
    try {
      const d = await getSuratPk(kreditId, agunanId)
      if (d.versi !== detail.versi || d.nasabahId !== detail.nasabahId) {
        throw new SuratPkBentrokError('Surat PK ini sudah berubah. Muat ulang untuk melihat data terbaru.')
      }
      setDetail(d)
      setEdits((prev) =>
        Object.fromEntries(Object.entries(prev).filter(([kode]) => !semua.get(kode)?.kendaraan)),
      )
    } catch (err) {
      tanganiError(err, 'Gagal memuat data agunan')
    } finally {
      setMemuatAgunan(false)
    }
  }

  const pilihAgunan = (agunanId: number) => {
    if (!perubahan.some((p) => semua.get(p.kode)?.kendaraan)) {
      void muatAgunan(agunanId)
      return
    }
    modal.confirm({
      title: 'Ganti agunan?',
      content: 'Perubahan data kendaraan yang belum disimpan akan hilang. Perubahan lain tetap ada.',
      okText: 'Ganti',
      cancelText: 'Batal',
      onOk: () => muatAgunan(agunanId),
    })
  }

  const kembali = () => (berubah ? konfirmasiTinggal(() => navigate(daftar)) : navigate(daftar))

  const tombol: ReactNode = (
    <Space wrap>
      {berubah ? <Typography.Text type="warning">Ada perubahan belum disimpan</Typography.Text> : null}
      {detail?.bolehSimpan ? (
        <Button
          type={berubah ? 'primary' : 'default'}
          icon={<SaveOutlined />}
          loading={menyimpan}
          disabled={sibuk && !menyimpan}
          onClick={() => void simpan()}
        >
          Simpan
        </Button>
      ) : null}
      <Button
        type={berubah ? 'default' : 'primary'}
        icon={<DownloadOutlined />}
        loading={mengunduh}
        disabled={sibuk && !mengunduh}
        onClick={klikUnduh}
      >
        Unduh Excel
      </Button>
    </Space>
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
      description="Isian yang akan ditulis ke file Excel"
      icon={<FileExcelOutlined />}
      actions={
        <Space wrap>
          <Button icon={<ArrowLeftOutlined />} onClick={kembali}>
            Kembali
          </Button>
          {detail ? tombol : null}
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
              <Typography.Text type="secondary">
                {detail.disimpanPada
                  ? `Terakhir disimpan oleh ${detail.disimpanOleh ?? '—'} pada ${fmtWaktu(detail.disimpanPada)}`
                  : 'Belum pernah disimpan'}
              </Typography.Text>
            </Space>
            <div style={{ marginTop: 8 }}>
              <Typography.Text type="secondary">
                {detail.bolehSimpan
                  ? 'Perubahan di sini hanya berlaku untuk Surat PK ini dan tidak mengubah data Nasabah, Kredit, atau Agunan. '
                  : ''}
                File Excel berisi semua sheet dan tetap dapat diunduh meski ada data kosong.
              </Typography.Text>
            </div>
          </div>
          {!detail.bolehSimpan ? (
            <Alert
              type="info"
              showIcon
              message="Kredit ini bukan dari cabang home Anda. Surat PK hanya dapat dilihat dan diunduh."
            />
          ) : null}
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
          {detail.pemberitahuan.map((p) => (
            <Alert
              key={p}
              type="warning"
              showIcon
              message={p}
              description={detail.bolehSimpan ? 'Pemberitahuan ini hilang setelah Surat PK disimpan.' : undefined}
            />
          ))}
          {jumlahStale > 0 ? (
            <Alert
              type="warning"
              showIcon
              message={`Nilai asli pada ${jumlahStale} isian yang diubah telah berganti. Nilai yang Anda simpan tetap dipakai sampai dikembalikan.`}
            />
          ) : null}
          {detail.bagian.map((b) => (
            <section key={b.kode} className={layout.panel} aria-label={b.label}>
              <h2 className={styles.sectionTitle}>{b.label}</h2>
              {b.kode === 'DATA_KENDARAAN' ? (
                <InfoAgunan detail={detail} sibuk={sibuk} onPilih={pilihAgunan} />
              ) : null}
              {kelompokkan(b.fields).map((k) => (
                <div key={k.judul ?? b.kode}>
                  {k.judul ? <h3 className={styles.groupTitle}>{k.judul}</h3> : null}
                  <div className={styles.grid}>
                    {k.fields.map((f) => {
                      const asli = nilaiAsli(f, edits, semua, hariTanggal)
                      return (
                        <FieldView
                          key={f.kode}
                          field={f}
                          edit={edits[f.kode]}
                          asli={asli}
                          nilai={nilaiEfektif(f, edits, asli)}
                          diubah={sedangDiubah(f, edits)}
                          salah={salahIsian(f, edits)}
                          bolehEdit={detail.bolehSimpan}
                          sibuk={menyimpan || memuatAgunan}
                          onChange={(v) => setEdit(f.kode, editKetik(f, edits, asli, v))}
                          onRevert={() => setEdit(f.kode, editRevert(f))}
                        />
                      )
                    })}
                  </div>
                </div>
              ))}
            </section>
          ))}
          <div style={{ display: 'flex', justifyContent: 'flex-end' }}>{tombol}</div>
        </div>
      )}
    </SettingPageLayout>
  )
}
