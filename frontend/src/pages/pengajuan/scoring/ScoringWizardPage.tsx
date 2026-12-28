import { useCallback, useEffect, useMemo, useRef, useState, type ReactNode } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import {
  Alert,
  App,
  Badge,
  Button,
  Card,
  Col,
  Divider,
  Row,
  Space,
  Spin,
  Steps,
  Tag,
  Typography,
} from 'antd'
import { FundProjectionScreenOutlined, PrinterOutlined } from '@ant-design/icons'
import {
  createScoring,
  finalkanScoring,
  getScoring,
  hitungScoring,
  KATEGORI_KELAYAKAN_LABEL,
  ScoringValidasiError,
  updateScoring,
  type HitungResponse,
  type ScoringDetail,
  type ScoringPdfJenis,
  type ScoringPesan,
} from '../../../api/scoring'
import { getScoringParameter, type ScoringParameterData } from '../../../api/scoringParameter'
import { SettingPageLayout } from '../../setting/SettingPageLayout'
import styles from '../../setting/SettingPage.module.css'
import {
  cetakScoringPdf,
  fmtPersen,
  fmtSkor,
  fmtWaktu,
  inputBaru,
  KesimpulanTag,
  lengkapiInput,
  PDF_SCORING,
  PesanLangkah,
  STEP_JUDUL,
  STEP_REKAP,
  StatusScoringTag,
  stepPertamaBlocking,
  stepUntukField,
  type InputLengkap,
  type StatusField,
  type StepProps,
  type Ubah,
} from './scoringUi'
import { CapacityStep } from './steps/CapacityStep'
import { CapitalStep } from './steps/CapitalStep'
import { CharacterStep } from './steps/CharacterStep'
import { CollateralStep } from './steps/CollateralStep'
import { ConditionStep } from './steps/ConditionStep'
import { DataPemohonStep } from './steps/DataPemohonStep'
import { KonsumsiStep } from './steps/KonsumsiStep'
import { NilaiAgunanStep } from './steps/NilaiAgunanStep'
import { RekapStep } from './steps/RekapStep'

const { Text } = Typography

const DEBOUNCE_HITUNG_MS = 400
const WARNA_ERROR = '#ff4d4f'
const WARNA_WARNING = '#faad14'

function DaftarPesanModal({ pesan }: { pesan: ScoringPesan[] }) {
  const blocking = pesan.filter((p) => p.severity === 'BLOCKING')
  return (
    <Space direction="vertical" size="small">
      <ul style={{ margin: 0, paddingLeft: 18 }}>
        {blocking.map((p, i) => (
          <li key={`${i}-${p.field}-${p.pesan}`}>
            {p.pesan} <Text type="secondary">({STEP_JUDUL[stepUntukField(p.field)]})</Text>
          </li>
        ))}
      </ul>
      <Text type="secondary">
        Langkah pertama yang bermasalah sudah dibuka. Tutup jendela ini untuk memperbaiki isian.
      </Text>
    </Space>
  )
}

function RingkasanPanel({
  hitung,
  menghitung,
  hitungError,
  readOnly,
  tegas,
  onBukaRekap,
}: {
  hitung: HitungResponse | null
  menghitung: boolean
  hitungError: string | null
  readOnly: boolean
  tegas: boolean
  onBukaRekap: () => void
}) {
  const rekap = hitung?.hasil.rekap
  const lengkap = rekap?.lengkap ? rekap : null
  const nBlocking = hitung?.pesan.filter((p) => p.severity === 'BLOCKING').length ?? 0
  return (
    <Card
      size="small"
      title={readOnly ? 'Hasil Penilaian' : 'Hasil Sementara'}
      extra={menghitung && !readOnly ? <Spin size="small" /> : null}
      style={{ position: 'sticky', top: 16 }}
    >
      <Space direction="vertical" size="small" style={{ width: '100%' }}>
        {hitungError ? <Alert type="error" showIcon message={hitungError} /> : null}
        {(rekap?.baris ?? []).map((b) => (
          <div key={b.aspek} style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}>
            <Text>
              {b.label}{' '}
              <Text type="secondary" style={{ fontSize: 12 }}>
                (bobot {fmtPersen(b.bobot)})
              </Text>
            </Text>
            <Text strong style={{ fontVariantNumeric: 'tabular-nums' }}>
              {fmtSkor(b.skor)}
            </Text>
          </div>
        ))}
        <Divider style={{ margin: '4px 0' }} />
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'baseline' }}>
          <Text strong>Total Skor</Text>
          <Text strong style={{ fontSize: 22, fontVariantNumeric: 'tabular-nums' }}>
            {fmtSkor(rekap?.totalSkor)}
          </Text>
        </div>
        <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}>
          <Text>Hasil penilaian</Text>
          {lengkap ? (
            <KesimpulanTag
              kesimpulan={
                lengkap.kategoriSkor ? KATEGORI_KELAYAKAN_LABEL[lengkap.kategoriSkor] : null
              }
            />
          ) : (
            <Text type="secondary">Belum lengkap</Text>
          )}
        </div>
        <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}>
          <Text strong>Kesimpulan</Text>
          {lengkap ? (
            <KesimpulanTag kesimpulan={lengkap.kesimpulan} />
          ) : (
            <Text type="secondary">Belum lengkap</Text>
          )}
        </div>
        {lengkap?.overrideCollateral ? (
          <Text type="danger" style={{ fontSize: 12 }}>
            {lengkap.kalimatKesimpulan}
          </Text>
        ) : null}
        {!readOnly && hitung ? (
          <>
            <Divider style={{ margin: '4px 0' }} />
            {nBlocking === 0 ? (
              <Text type="success">Siap difinalkan</Text>
            ) : (
              <Space size={4} wrap>
                <Text type={tegas ? 'danger' : 'warning'}>
                  {nBlocking} isian belum lengkap untuk difinalkan
                </Text>
                <Button type="link" size="small" style={{ padding: 0 }} onClick={onBukaRekap}>
                  Lihat daftar
                </Button>
              </Space>
            )}
          </>
        ) : null}
      </Space>
    </Card>
  )
}

/** Pengajuan Kredit → Scoring: wizard 9 langkah (baru, ubah Draft, atau lihat Final). */
export function ScoringWizardPage() {
  const { message, modal } = App.useApp()
  const navigate = useNavigate()
  const params = useParams()
  const idParam = params.id != null ? Number(params.id) : null

  const [detail, setDetail] = useState<ScoringDetail | null>(null)
  const [param, setParam] = useState<ScoringParameterData | null>(null)
  const [input, setInput] = useState<InputLengkap | null>(null)
  const [tersimpan, setTersimpan] = useState('')
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [hitung, setHitung] = useState<HitungResponse | null>(null)
  const [menghitung, setMenghitung] = useState(false)
  const [hitungError, setHitungError] = useState<string | null>(null)
  const [step, setStep] = useState(0)
  const [tegas, setTegas] = useState(false)
  const [saving, setSaving] = useState(false)
  const [mencetak, setMencetak] = useState<ScoringPdfJenis | null>(null)
  const [pesanSimpan, setPesanSimpan] = useState<ScoringPesan[]>([])

  // Dibaca dari callback modal.confirm, yang bisa dipanggil ulang setelah render berikutnya.
  const recordIdRef = useRef<number | null>(null)
  const inputRef = useRef<InputLengkap | null>(null)
  const paramRef = useRef<ScoringParameterData | null>(null)
  inputRef.current = input
  paramRef.current = param

  const readOnly = detail?.status === 'FINAL'

  const terapkanDetail = useCallback((d: ScoringDetail) => {
    const lengkap = lengkapiInput(d.input, d.parameter)
    recordIdRef.current = d.id
    setDetail(d)
    setParam(d.parameter)
    setInput(lengkap)
    setTersimpan(JSON.stringify(lengkap))
    setHitung(
      d.status === 'FINAL' ? { hasil: d.hasil, pesan: d.pesan, bisaDifinalkan: true } : null,
    )
  }, [])

  const load = useCallback(
    async (id: number | null) => {
      setLoading(true)
      setLoadError(null)
      setHitung(null)
      setHitungError(null)
      setPesanSimpan([])
      setTegas(false)
      setStep(0)
      try {
        if (id == null) {
          const res = await getScoringParameter()
          const awal = inputBaru(res.data)
          recordIdRef.current = null
          setDetail(null)
          setParam(res.data)
          setInput(awal)
          setTersimpan(JSON.stringify(awal))
        } else {
          terapkanDetail(await getScoring(id))
        }
      } catch (err) {
        const msg = err instanceof Error ? err.message : 'Gagal memuat Scoring'
        setLoadError(msg)
        message.error(msg)
      } finally {
        setLoading(false)
      }
    },
    [message, terapkanDetail],
  )

  useEffect(() => {
    // Setelah Simpan Draft pertama URL berganti ke /:id; record itu sudah dimuat.
    if (idParam != null && idParam === recordIdRef.current) return
    if (idParam != null && !Number.isInteger(idParam)) {
      setLoading(false)
      setLoadError('Scoring tidak ditemukan')
      return
    }
    void load(idParam)
  }, [idParam, load])

  useEffect(() => {
    if (!input || !param || readOnly) return
    const ctrl = new AbortController()
    setMenghitung(true)
    const timer = window.setTimeout(() => {
      hitungScoring(input, recordIdRef.current, ctrl.signal)
        .then((res) => {
          setHitung(res)
          setHitungError(null)
        })
        .catch((err: unknown) => {
          if (ctrl.signal.aborted) return
          setHitungError(err instanceof Error ? err.message : 'Gagal menghitung Scoring')
        })
        .finally(() => {
          if (!ctrl.signal.aborted) setMenghitung(false)
        })
    }, DEBOUNCE_HITUNG_MS)
    return () => {
      window.clearTimeout(timer)
      ctrl.abort()
    }
  }, [input, param, readOnly])

  const berubah = useMemo(
    () => !readOnly && input != null && JSON.stringify(input) !== tersimpan,
    [input, tersimpan, readOnly],
  )

  useEffect(() => {
    if (!berubah) return
    const cegah = (e: BeforeUnloadEvent) => {
      e.preventDefault()
    }
    window.addEventListener('beforeunload', cegah)
    return () => window.removeEventListener('beforeunload', cegah)
  }, [berubah])

  const ubah = useCallback<Ubah>((fn) => {
    setInput((prev) => {
      if (!prev) return prev
      const next = structuredClone(prev)
      fn(next)
      return next
    })
  }, [])

  // ---------------------------------------------------------------- pesan per langkah

  const pesan = useMemo(() => (readOnly ? [] : (hitung?.pesan ?? [])), [hitung, readOnly])

  const pesanPerStep = useMemo(() => {
    const out: ScoringPesan[][] = STEP_JUDUL.map(() => [])
    for (const p of pesan) out[stepUntukField(p.field)].push(p)
    return out
  }, [pesan])

  const statusField = useMemo<StatusField>(() => {
    const peta = new Map<string, ScoringPesan[]>()
    for (const p of [...pesan, ...pesanSimpan]) {
      if (!p.field) continue
      peta.set(p.field, [...(peta.get(p.field) ?? []), p])
    }
    return (path) => {
      const list = peta.get(path)
      if (!list) return undefined
      if (tegas && list.some((p) => p.severity === 'BLOCKING')) return 'error'
      if (list.some((p) => p.severity === 'WARNING')) return 'warning'
      return undefined
    }
  }, [pesan, pesanSimpan, tegas])

  // ---------------------------------------------------------------- aksi

  /** Create (scoring baru) atau update Draft dengan input di layar. */
  const simpanKeServer = async (): Promise<ScoringDetail> => {
    const kirim = inputRef.current
    if (!kirim) throw new Error('Data scoring belum dimuat')
    const id = recordIdRef.current
    const saved = id == null ? await createScoring(kirim) : await updateScoring(id, kirim)
    recordIdRef.current = saved.id
    setDetail(saved)
    if (JSON.stringify(saved.parameter) !== JSON.stringify(paramRef.current)) {
      setParam(saved.parameter)
      setInput((prev) => (prev ? lengkapiInput(prev, saved.parameter) : prev))
    }
    setTersimpan(JSON.stringify(kirim))
    setPesanSimpan([])
    if (id == null) {
      navigate(`/pengajuan/scoring/${saved.id}`, { replace: true })
    }
    return saved
  }

  const namaKosong = () => {
    if (inputRef.current?.dataPemohon.namaPemohon?.trim()) return false
    message.warning('Nama pemohon wajib diisi')
    setStep(0)
    return true
  }

  const onSimpanDraft = async () => {
    if (namaKosong()) return
    setSaving(true)
    try {
      const pertama = recordIdRef.current == null
      const saved = await simpanKeServer()
      message.success(
        pertama ? `Draft disimpan dengan nomor ${saved.nomorScoring}` : 'Draft disimpan',
      )
    } catch (err) {
      if (err instanceof ScoringValidasiError) {
        setPesanSimpan(err.pesan)
        const s = stepPertamaBlocking(err.pesan)
        if (s != null) setStep(s)
      }
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan draft Scoring')
    } finally {
      setSaving(false)
    }
  }

  const onFinalkan = () => {
    if (namaKosong()) return
    const konfirmasi = modal.confirm({
      title: 'Finalkan scoring?',
      content:
        'Perubahan di layar akan disimpan, lalu scoring dikunci. Scoring final tidak dapat diubah atau dihapus, dan dapat dicetak.',
      okText: 'Finalkan',
      cancelText: 'Batal',
      onOk: async () => {
        setTegas(true)
        try {
          const saved = await simpanKeServer()
          const fin = await finalkanScoring(saved.id)
          terapkanDetail(fin)
          message.success(`Scoring ${fin.nomorScoring} sudah final`)
        } catch (err) {
          if (err instanceof ScoringValidasiError) {
            const s = stepPertamaBlocking(err.pesan)
            if (s != null) setStep(s)
            konfirmasi.update({
              title: 'Scoring belum dapat difinalkan',
              content: <DaftarPesanModal pesan={err.pesan} />,
              okText: 'Coba lagi',
            })
          } else {
            message.error(err instanceof Error ? err.message : 'Gagal memfinalkan Scoring')
          }
          throw err
        }
      },
    })
  }

  const kembali = () => {
    if (!berubah) {
      navigate('/pengajuan/scoring')
      return
    }
    modal.confirm({
      title: 'Tinggalkan halaman?',
      content: 'Perubahan yang belum disimpan akan hilang.',
      okText: 'Tinggalkan',
      cancelText: 'Batal',
      okButtonProps: { danger: true },
      onOk: () => navigate('/pengajuan/scoring'),
    })
  }

  const cetak = async (jenis: ScoringPdfJenis) => {
    if (!detail) return
    setMencetak(jenis)
    try {
      await cetakScoringPdf(detail.id, jenis)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat PDF Scoring')
    } finally {
      setMencetak(null)
    }
  }

  // ---------------------------------------------------------------- render

  const stepItems = STEP_JUDUL.map((judul, i) => {
    const list = pesanPerStep[i]
    const nBlocking = list.filter((p) => p.severity === 'BLOCKING').length
    const jumlah = list.length
    const warna = nBlocking > 0 && tegas ? WARNA_ERROR : WARNA_WARNING
    return {
      title: (
        <Space size={4}>
          {judul}
          {jumlah > 0 ? <Badge count={jumlah} size="small" color={warna} /> : null}
        </Space>
      ),
      status: tegas && nBlocking > 0 ? ('error' as const) : undefined,
    }
  })

  let isiStep: ReactNode = null
  if (input && param) {
    const props: StepProps = {
      input,
      param,
      hasil: hitung?.hasil ?? null,
      readOnly,
      ubah,
      statusField,
    }
    const daftar: ReactNode[] = [
      <DataPemohonStep key="pemohon" {...props} />,
      <NilaiAgunanStep key="agunan" {...props} />,
      <KonsumsiStep key="konsumsi" {...props} />,
      <CharacterStep key="character" {...props} />,
      <CapacityStep key="capacity" {...props} />,
      <CapitalStep key="capital" {...props} />,
      <CollateralStep key="collateral" {...props} />,
      <ConditionStep key="condition" {...props} />,
      <RekapStep
        key="rekap"
        {...props}
        pesan={pesan}
        tegas={tegas}
        onBukaStep={setStep}
      />,
    ]
    isiStep = daftar[step]
  }

  const actions = detail?.status === 'FINAL' ? (
    <Space wrap>
      <Button onClick={kembali}>Kembali</Button>
      {PDF_SCORING.map((p) => (
        <Button
          key={p.jenis}
          icon={<PrinterOutlined />}
          loading={mencetak === p.jenis}
          onClick={() => void cetak(p.jenis)}
        >
          Cetak {p.label}
        </Button>
      ))}
    </Space>
  ) : input ? (
    <Space wrap>
      {berubah ? <Tag color="orange">Belum disimpan</Tag> : null}
      <Button onClick={kembali}>Kembali</Button>
      <Button loading={saving} onClick={() => void onSimpanDraft()}>
        Simpan Draft
      </Button>
      <Button type="primary" disabled={saving} onClick={onFinalkan}>
        Finalkan
      </Button>
    </Space>
  ) : (
    <Button onClick={kembali}>Kembali</Button>
  )

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Pengajuan Kredit', to: '/pengajuan' },
        { label: 'Scoring', to: '/pengajuan/scoring' },
        { label: detail?.nomorScoring ?? (idParam == null ? 'Scoring Baru' : 'Detail') },
      ]}
      title={detail ? `${detail.nomorScoring} — ${detail.namaPemohon}` : 'Scoring Baru'}
      description="Analisis kelayakan kredit konsumsi dengan metode 5C"
      icon={<FundProjectionScreenOutlined />}
      actions={loading || loadError ? null : actions}
    >
      <div className={styles.panel}>
        {loading ? (
          <div style={{ padding: 48, textAlign: 'center' }}>
            <Spin />
          </div>
        ) : loadError || !input ? (
          <Alert
            type="error"
            showIcon
            message={loadError ?? 'Gagal memuat Scoring'}
            action={
              <Space>
                <Button size="small" onClick={() => navigate('/pengajuan/scoring')}>
                  Kembali ke daftar
                </Button>
                {idParam == null || Number.isInteger(idParam) ? (
                  <Button size="small" onClick={() => void load(idParam)}>
                    Muat ulang
                  </Button>
                ) : null}
              </Space>
            }
          />
        ) : (
          <Space direction="vertical" size="middle" style={{ width: '100%' }}>
            {detail ? (
              <Space size="small" wrap>
                <StatusScoringTag status={detail.status} />
                <Text type="secondary">
                  Dibuat oleh {detail.createdByName ?? '—'} pada {fmtWaktu(detail.createdAt)}
                  {detail.finalizedAt ? ` · Final pada ${fmtWaktu(detail.finalizedAt)}` : ''}
                </Text>
              </Space>
            ) : (
              <Text type="secondary">
                Nomor scoring diberikan saat draft pertama kali disimpan. Parameter Scoring saat
                ini disalin ke scoring ini dan tidak berubah walau parameter diubah kemudian.
              </Text>
            )}
            {readOnly ? (
              <Alert
                type="info"
                showIcon
                message="Scoring sudah final dan terkunci. Data hanya dapat dilihat dan dicetak."
              />
            ) : null}
            {pesanSimpan.length > 0 ? (
              <Alert
                type="error"
                showIcon
                closable
                onClose={() => setPesanSimpan([])}
                message="Draft ditolak server"
                description={
                  <ul style={{ margin: 0, paddingLeft: 18 }}>
                    {pesanSimpan.map((p, i) => (
                      <li key={`${i}-${p.pesan}`}>{p.pesan}</li>
                    ))}
                  </ul>
                }
              />
            ) : null}

            <div style={{ overflowX: 'auto', paddingBottom: 4 }}>
              <Steps
                size="small"
                labelPlacement="vertical"
                current={step}
                onChange={setStep}
                items={stepItems}
                style={{ minWidth: 900 }}
              />
            </div>

            <Row gutter={[16, 16]}>
              <Col xs={24} xl={17}>
                <Space direction="vertical" size="middle" style={{ width: '100%' }}>
                  {!readOnly && step !== STEP_REKAP ? (
                    <PesanLangkah pesan={pesanPerStep[step]} tegas={tegas} />
                  ) : null}
                  {isiStep}
                  <Space style={{ width: '100%', justifyContent: 'space-between' }}>
                    <Button disabled={step === 0} onClick={() => setStep((s) => s - 1)}>
                      Sebelumnya
                    </Button>
                    <Button
                      type="primary"
                      ghost
                      disabled={step === STEP_REKAP}
                      onClick={() => setStep((s) => s + 1)}
                    >
                      Berikutnya
                    </Button>
                  </Space>
                </Space>
              </Col>
              <Col xs={24} xl={7}>
                <RingkasanPanel
                  hitung={hitung}
                  menghitung={menghitung}
                  hitungError={hitungError}
                  readOnly={readOnly}
                  tegas={tegas}
                  onBukaRekap={() => setStep(STEP_REKAP)}
                />
              </Col>
            </Row>
          </Space>
        )}
      </div>
    </SettingPageLayout>
  )
}
