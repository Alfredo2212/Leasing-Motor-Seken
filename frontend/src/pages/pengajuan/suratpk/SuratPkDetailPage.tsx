import { Fragment, useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { useLocation, useNavigate, useParams } from 'react-router-dom'
import { Alert, App, Button, DatePicker, Input, Progress, Select, Space, Spin, Typography } from 'antd'
import {
  ArrowLeftOutlined,
  CopyOutlined,
  DownloadOutlined,
  FileExcelOutlined,
  ReloadOutlined,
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
  type SuratPkBagian,
  type SuratPkDetail,
  type SuratPkField,
} from '../../../api/suratPk'
import { formatRp } from '../../../utils/formatMoney'
import { SettingPageLayout } from '../../setting/SettingPageLayout'
import layout from '../../setting/SettingPage.module.css'
import styles from './SuratPk.module.css'
import {
  ANGKA_BIASA,
  PESAN_KOSONG,
  bacaAngka,
  daftarPerubahan,
  editKetik,
  editRevert,
  keadaanUnduhan,
  kelengkapan,
  komponenTotalKosong,
  nilaiAsli,
  nilaiEfektif,
  pertahankanEdits,
  petunjukIsi,
  rencanaSalin,
  salahIsian,
  sedangDiubah,
  statusField,
  tampilAngka,
  totalSewaBeli,
  type Edit,
  type Edits,
  type Keadaan,
  type Kelengkapan,
} from './suratPkForm'
import { SuratPkRiwayatUnduhan } from './SuratPkRiwayatUnduhan'
import { fmtNilai, fmtTanggal, fmtWaktu, KelengkapanTag, StatusFieldTag, StatusKreditTag } from './suratPkUi'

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

function lompatKe(kode: string) {
  document.getElementById(`suratpk-bagian-${kode}`)?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

function Ringkasan({
  total,
  bagian,
}: {
  total: Kelengkapan
  bagian: { bagian: SuratPkBagian; k: Kelengkapan }[]
}) {
  return (
    <section className={layout.panel} aria-label="Ringkasan kelengkapan">
      <div className={styles.sectionHead}>
        <h2 className={styles.sectionTitle}>Kelengkapan data</h2>
        <Typography.Text>
          {total.terisi} dari {total.total} isian terisi
        </Typography.Text>
      </div>
      <Progress
        percent={total.total ? Math.floor((total.terisi / total.total) * 100) : 100}
        status={total.lengkap ? 'success' : 'normal'}
        strokeColor={total.lengkap ? '#52c41a' : '#faad14'}
        size="small"
      />
      <div className={styles.summary}>
        {bagian.map(({ bagian: b, k }) => (
          <button key={b.kode} type="button" className={styles.summaryItem} onClick={() => lompatKe(b.kode)}>
            <span>{b.label}</span>
            <KelengkapanTag k={k} />
          </button>
        ))}
      </div>
      <div className={styles.source}>Isian opsional tidak dihitung.</div>
    </section>
  )
}

function TotalSewaBeli({ total, kurang }: { total: number; kurang: SuratPkField[] }) {
  return (
    <div className={styles.field} data-field="TOTAL_SEWA_BELI">
      <div className={styles.labelRow}>
        <span className={styles.label}>Total Harga Sewa Beli</span>
        <StatusFieldTag status="RUMUS" />
      </div>
      <div className={`${styles.value} ${styles.formula}`}>{formatRp(total)}</div>
      <div className={styles.source}>Rumus: OTR − Uang muka + Administrasi + Bunga</div>
      {kurang.length > 0 ? (
        <div className={styles.stale}>
          <WarningOutlined /> {kurang.map((f) => f.label).join(' dan ')} masih kosong, jadi total ini belum
          lengkap.
        </div>
      ) : null}
    </div>
  )
}

function PeringatanKosong({
  bagian,
  kurang,
}: {
  bagian: { bagian: SuratPkBagian; k: Kelengkapan }[]
  kurang: SuratPkField[]
}) {
  return (
    <div className={styles.stack}>
      <div>{PESAN_KOSONG}</div>
      {kurang.length > 0 ? (
        <Alert
          type="warning"
          showIcon
          message={`${kurang.map((f) => f.label).join(' dan ')} masih kosong. Total Harga Sewa Beli tetap dihitung Excel, tetapi hasilnya belum lengkap.`}
        />
      ) : null}
      <div className={styles.emptyList}>
        {bagian
          .filter(({ k }) => !k.lengkap)
          .map(({ bagian: b, k }) => (
            <div key={b.kode}>
              <strong>
                {b.label} ({k.kosong.length})
              </strong>
              <div>{k.kosong.map((f) => f.label).join(', ')}</div>
            </div>
          ))}
      </div>
    </div>
  )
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
  keadaan,
  edit,
  asli,
  salah,
  bolehEdit,
  sibuk,
  onChange,
  onRevert,
}: {
  keadaan: Keadaan
  edit: Edit | undefined
  asli: string | null
  salah: string | null
  bolehEdit: boolean
  sibuk: boolean
  onChange: (v: string) => void
  onRevert: () => void
}) {
  const { field, nilai, diubah } = keadaan
  const status = statusField(keadaan)
  const petunjuk = petunjukIsi(keadaan, bolehEdit)
  const overwrite = diubah && !field.manual
  const asliBerubah = field.asliBerubah && !edit
  const bisaDiisi = bolehEdit && !field.terkunci
  const tampil = fmtNilai(field, nilai)
  return (
    <div
      className={`${styles.field} ${LEBAR.has(field.kode) ? styles.wide : ''} ${overwrite ? styles.changed : ''} ${status === 'KOSONG' ? styles.missing : ''}`}
      data-field={field.kode}
    >
      <div className={styles.labelRow}>
        <label className={styles.label} htmlFor={bisaDiisi ? `suratpk-${field.kode}` : undefined}>
          {field.label}
        </label>
        <StatusFieldTag status={status} />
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
      {petunjuk ? <div className={styles.hint}>{petunjuk}</div> : null}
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
  const [memuatUlang, setMemuatUlang] = useState(false)
  const [revisiRiwayat, setRevisiRiwayat] = useState(0)
  const memuat = memuatAgunan || memuatUlang
  const sibuk = menyimpan || mengunduh || memuat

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

  const keadaan = useMemo(() => {
    const hasil = new Map<string, Keadaan & { asli: string | null }>()
    const ktp = semua.get('ALAMAT_KTP')
    const ktpDiisi = ktp != null && sedangDiubah(ktp, edits)
    for (const f of fields) {
      const asli = nilaiAsli(f, edits, semua, hariTanggal)
      hasil.set(f.kode, {
        field: f,
        asli,
        nilai: nilaiEfektif(f, edits, asli),
        diubah: sedangDiubah(f, edits),
        salinanStaf: f.asliRumus && ktpDiisi,
      })
    }
    return hasil
  }, [fields, semua, edits, hariTanggal])

  const rekap = (akanDisimpan: boolean) =>
    (detail?.bagian ?? []).map((bagian) => ({
      bagian,
      k: kelengkapan(bagian.fields.map((f) => keadaanUnduhan(keadaan.get(f.kode)!, akanDisimpan))),
    }))
  const rekapLayar = rekap(false)
  const totalLayar = kelengkapan([...keadaan.values()])
  const total = totalSewaBeli((kode) => keadaan.get(kode)?.nilai ?? null)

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

  const isianValid = () => {
    const salah = fields.find((f) => salahIsian(f, edits))
    if (!salah) return true
    message.error(`${salah.label}: ${salahIsian(salah, edits)}`)
    document.getElementById(`suratpk-${salah.kode}`)?.focus()
    return false
  }

  const simpan = async (): Promise<boolean> => {
    if (!detail || !isianValid()) return false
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
      setRevisiRiwayat((n) => n + 1)
    } catch (err) {
      message.error(pesanError(err, 'Gagal mengunduh Excel Surat PK'))
    } finally {
      setMengunduh(false)
    }
  }

  const klikUnduh = () => {
    if (berubah && !isianValid()) return
    const bagian = rekap(berubah)
    const kosong = bagian.flatMap(({ k }) => k.kosong)
    const peringatan =
      kosong.length > 0 ? <PeringatanKosong bagian={bagian} kurang={komponenTotalKosong(kosong)} /> : null
    if (!berubah) {
      if (!peringatan) {
        void unduh()
        return
      }
      modal.confirm({
        title: 'Unduh dengan data kosong?',
        content: peringatan,
        width: 560,
        okText: 'Tetap Unduh',
        cancelText: 'Batal',
        onOk: () => void unduh(),
      })
      return
    }
    modal.confirm({
      title: 'Ada perubahan yang belum disimpan',
      content: (
        <div className={styles.stack}>
          <div>File Excel memakai data yang sudah disimpan. Simpan perubahan sebelum mengunduh?</div>
          {peringatan}
        </div>
      ),
      width: peringatan ? 560 : undefined,
      okText: 'Simpan & Unduh',
      cancelText: 'Batal',
      onOk: async () => {
        if (await simpan()) void unduh()
      },
    })
  }

  /** Memuat ulang data sumber sambil mempertahankan perubahan di layar. */
  const muatUlang = async () => {
    if (!detail) return
    setMemuatUlang(true)
    try {
      let d = await getSuratPk(kreditId)
      if (d.versi !== detail.versi || d.nasabahId !== detail.nasabahId) {
        if (berubah) {
          throw new SuratPkBentrokError('Surat PK ini sudah berubah. Muat ulang untuk melihat data terbaru.')
        }
        terapkan(d)
        message.success('Data Surat PK dimuat ulang')
        return
      }
      const awal = d.agunanId
      const pilihan = detail.agunanId
      if (pilihan != null && pilihan !== agunanAwal && d.agunan.some((a) => a.id === pilihan)) {
        d = await getSuratPk(kreditId, pilihan)
        if (d.versi !== detail.versi || d.nasabahId !== detail.nasabahId) {
          throw new SuratPkBentrokError('Surat PK ini sudah berubah. Muat ulang untuk melihat data terbaru.')
        }
      }
      const sisa = d.bolehSimpan
        ? pertahankanEdits(edits, d.bagian.flatMap((b) => b.fields), d.agunanId === detail.agunanId)
        : {}
      setDetail(d)
      setAgunanAwal(awal)
      setEdits(sisa)
      setBentrok(null)
      setRevisiRiwayat((n) => n + 1)
      if (perubahan.some((p) => !sisa[p.kode])) {
        message.warning('Data dimuat ulang. Perubahan yang tidak berlaku lagi dibuang karena agunan atau akses berubah.')
      } else {
        message.success(
          Object.keys(sisa).length > 0
            ? 'Data dimuat ulang. Perubahan yang belum disimpan tetap ada.'
            : 'Data Surat PK dimuat ulang',
        )
      }
    } catch (err) {
      tanganiError(err, 'Gagal memuat ulang Surat PK')
    } finally {
      setMemuatUlang(false)
    }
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

  /** Hanya mengisi form; tersimpan setelah Simpan. */
  const salin = () => {
    const sumber = detail?.salinan
    if (!sumber) return
    const { isi, tertimpa } = rencanaSalin(sumber.nilai, keadaan)
    if (isi.length === 0) {
      message.info('Data pasangan dan tanggungan sudah sama dengan Surat PK sebelumnya.')
      return
    }
    const terapkanSalinan = () => {
      setEdits((prev) => {
        const next = { ...prev }
        for (const { field, nilai } of isi) {
          const e = editKetik(field, prev, keadaan.get(field.kode)?.asli ?? null, nilai)
          if (e) next[field.kode] = e
          else delete next[field.kode]
        }
        return next
      })
      message.success(`${isi.length} isian disalin. Tekan Simpan untuk menyimpannya.`)
    }
    if (tertimpa.length === 0) {
      terapkanSalinan()
      return
    }
    modal.confirm({
      title: 'Ganti isian yang sudah ada?',
      content: `Isian berikut akan diganti dengan data dari ${sumber.noReferensi ?? 'Surat PK sebelumnya'}: ${tertimpa.map((f) => f.label).join(', ')}.`,
      okText: 'Ganti',
      cancelText: 'Batal',
      onOk: terapkanSalinan,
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
          {detail ? (
            <Button
              icon={<ReloadOutlined />}
              loading={memuatUlang}
              disabled={sibuk && !memuatUlang}
              onClick={() => void muatUlang()}
            >
              Muat ulang
            </Button>
          ) : null}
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
          <Ringkasan total={totalLayar} bagian={rekapLayar} />
          {rekapLayar.map(({ bagian: b, k: isi }) => (
            <section
              key={b.kode}
              id={`suratpk-bagian-${b.kode}`}
              className={`${layout.panel} ${styles.section}`}
              aria-label={b.label}
            >
              <div className={styles.sectionHead}>
                <h2 className={styles.sectionTitle}>{b.label}</h2>
                <KelengkapanTag k={isi} />
              </div>
              {b.kode === 'DATA_PENYEWA' && detail.bolehSimpan && detail.salinan ? (
                <div className={styles.copy}>
                  <Button icon={<CopyOutlined />} disabled={sibuk} onClick={salin}>
                    Salin dari Surat PK sebelumnya
                  </Button>
                  <span className={styles.source}>
                    Data pasangan dan jumlah tanggungan dari {detail.salinan.noReferensi ?? 'kredit lain'},
                    disimpan {fmtWaktu(detail.salinan.disimpanPada)}.
                  </span>
                </div>
              ) : null}
              {b.kode === 'DATA_KENDARAAN' ? (
                <InfoAgunan detail={detail} sibuk={sibuk} onPilih={pilihAgunan} />
              ) : null}
              {kelompokkan(b.fields).map((k) => (
                <div key={k.judul ?? b.kode}>
                  {k.judul ? (
                    <h3 className={styles.groupTitle}>
                      {k.judul}
                      {k.fields.every((f) => f.opsional) ? ' (opsional)' : ''}
                    </h3>
                  ) : null}
                  {k.fields[0]?.kode === 'PENJAMIN_NAMA' ? (
                    <div className={styles.note}>Data penjamin opsional. Isi hanya bila ada penjamin.</div>
                  ) : null}
                  <div className={styles.grid}>
                    {k.fields.map((f) => {
                      const kd = keadaan.get(f.kode)!
                      return (
                        <Fragment key={f.kode}>
                          {f.kode === 'JANGKA_WAKTU' ? (
                            <TotalSewaBeli total={total} kurang={komponenTotalKosong(isi.kosong)} />
                          ) : null}
                          <FieldView
                            keadaan={kd}
                            edit={edits[f.kode]}
                            asli={kd.asli}
                            salah={salahIsian(f, edits)}
                            bolehEdit={detail.bolehSimpan}
                            sibuk={menyimpan || memuat}
                            onChange={(v) => setEdit(f.kode, editKetik(f, edits, kd.asli, v))}
                            onRevert={() => setEdit(f.kode, editRevert(f))}
                          />
                        </Fragment>
                      )
                    })}
                  </div>
                </div>
              ))}
            </section>
          ))}
          <SuratPkRiwayatUnduhan kreditId={kreditId} revisi={revisiRiwayat} />
          <div style={{ display: 'flex', justifyContent: 'flex-end' }}>{tombol}</div>
        </div>
      )}
    </SettingPageLayout>
  )
}
