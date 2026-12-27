import { useEffect, useState } from 'react'
import {
  App,
  Breadcrumb,
  Button,
  Card,
  Col,
  Row,
  Steps,
  Tag,
  Typography,
} from 'antd'
import { useNavigate, useParams } from 'react-router-dom'
import {
  cabutOtorisasi,
  getOtorisasiDetail,
  type OtorisasiDetail,
} from '../api/otorisasi'
import { JadwalNotebookPreview } from '../components/JadwalNotebookPreview'
import { OtorisasiDetailSections } from '../components/otorisasi/OtorisasiDetailSections'
import { OtorisasiPutusanForm } from '../components/otorisasi/OtorisasiPutusanForm'
import {
  formatOtorisasiDt,
  formatOtorisasiRp,
  jenisOtorisasiLabel,
} from '../components/otorisasi/otorisasiUi'
import { PrintValidasiModal } from '../printValidasi/PrintValidasiModal'
import { offerPrintSetelahSetujuOtor } from '../printValidasi/otorPrintValidasi'
import { usePrintValidasi } from '../printValidasi/usePrintValidasi'
import styles from './OtorisasiPendingDetailPage.module.css'

const { Title, Text, Paragraph } = Typography

export function OtorisasiPendingDetailPage() {
  const { id } = useParams()
  const requestId = Number(id)
  const navigate = useNavigate()
  const { message, modal } = App.useApp()
  const printValidasi = usePrintValidasi()
  const [detail, setDetail] = useState<OtorisasiDetail | null>(null)
  const [loading, setLoading] = useState(true)
  const [acting, setActing] = useState(false)
  const [previewOpen, setPreviewOpen] = useState(false)

  const load = async () => {
    if (Number.isNaN(requestId)) {
      message.error('ID otorisasi tidak valid')
      navigate('/otorisasi/pending', { replace: true })
      return
    }
    setLoading(true)
    try {
      const d = await getOtorisasiDetail(requestId)
      setDetail(d)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat detail')
      navigate('/otorisasi/pending', { replace: true })
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    printValidasi.discard()
    void load()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [requestId])

  const doCabut = async () => {
    if (!detail || acting) return
    printValidasi.discard()
    try {
      setActing(true)
      const res = await cabutOtorisasi(detail.id)
      message.success(res.message)
      navigate('/otorisasi/pending', { replace: true })
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal mencabut')
    } finally {
      setActing(false)
    }
  }

  const tandaiDiputus = (status: string) => {
    setDetail((cur) =>
      cur
        ? {
            ...cur,
            status,
            canPutus: false,
            canCabut: false,
          }
        : cur,
    )
  }

  if (loading || !detail) {
    return (
      <div className={styles.page}>
        <Text type="secondary">Memuat detail otorisasi…</Text>
      </div>
    )
  }

  const currentStepIndex = detail.timeline.findIndex((s) => s.state === 'CURRENT')
  const stepsCurrent = currentStepIndex >= 0 ? currentStepIndex : detail.timeline.length - 1

  return (
    <div className={styles.page}>
      <Breadcrumb
        style={{ marginBottom: 12 }}
        items={[
          { title: 'Otorisasi' },
          { title: <a onClick={() => navigate('/otorisasi/pending')}>Otorisasi Pending</a> },
          { title: 'Detail Otorisasi' },
        ]}
      />

      <Row gutter={[16, 16]}>
        <Col xs={24} lg={16}>
          <Card className={styles.mainCard}>
            <div className={styles.headerRow}>
              <div>
                <Title level={4} style={{ margin: 0 }}>
                  Detail Otorisasi
                </Title>
                <Text type="secondary">
                  No. Request: <Text code>#{detail.id}</Text>
                </Text>
              </div>
              <Tag color="processing">{detail.status}</Tag>
              {detail.viaEdge ? <Tag color="cyan">via Edge</Tag> : null}
            </div>

            <Paragraph className={styles.lead}>
              Permintaan <Text strong>{jenisOtorisasiLabel(detail.jenis)}</Text>
              {detail.debtorNama ? (
                <>
                  {' '}
                  untuk debitur <Text strong>{detail.debtorNama}</Text>
                </>
              ) : null}
              {detail.plafon != null ? <> · plafon {formatOtorisasiRp(detail.plafon)}</> : null}.
              Diajukan oleh <Text strong>{detail.pengajuNama ?? '-'}</Text> pada{' '}
              {formatOtorisasiDt(detail.createdAt)}.
            </Paragraph>

            {/* MENUNGGU → Preview Jurnal (dry-run); status lain → Jurnal ACTUAL/NONE dari API. */}
            <OtorisasiDetailSections
              detail={detail}
              transaksiExtra={
                detail.jenis === 'DROPPING_KREDIT' && detail.loanContractId != null ? (
                  <Button size="small" onClick={() => setPreviewOpen(true)}>
                    Lihat Preview Jadwal
                  </Button>
                ) : null
              }
            />

            <div className={styles.section}>
              <Text strong style={{ fontSize: 13 }}>
                Riwayat Proses
              </Text>
              <Steps
                direction="vertical"
                size="small"
                current={stepsCurrent}
                style={{ marginTop: 12 }}
                items={detail.timeline.map((s) => ({
                  title: s.label,
                  description: (
                    <span>
                      {s.actorNama ? `${s.actorNama}` : ''}
                      {s.at ? ` · ${formatOtorisasiDt(s.at)}` : ''}
                      {s.catatan ? ` — ${s.catatan}` : ''}
                      {s.state === 'WAITING' ? ' (belum)' : ''}
                    </span>
                  ),
                  status:
                    s.state === 'DONE' ? 'finish' : s.state === 'CURRENT' ? 'process' : 'wait',
                }))}
              />
            </div>
          </Card>
        </Col>

        <Col xs={24} lg={8}>
          <Card className={styles.sideCard} title="Panel Otorisasi">
            <div className={styles.sideMeta}>
              <div>
                <Text type="secondary">Peran Anda</Text>
                <div>
                  {detail.viewerIsAssignee && detail.viewerIsPengaju
                    ? 'Pengaju & Assignee'
                    : detail.viewerIsAssignee
                      ? 'Tukang otor (assignee)'
                      : detail.viewerIsPengaju
                        ? 'Pengaju (read-only)'
                        : 'Pemirsa'}
                </div>
              </div>
              <div>
                <Text type="secondary">Ditugaskan ke</Text>
                <div>{detail.assigneeNama ?? '-'}</div>
              </div>
            </div>

            {detail.canPutus && (
              <OtorisasiPutusanForm
                requestId={detail.id}
                size="large"
                jenis={detail.jenis}
                loanContractId={detail.loanContractId}
                showError={(text) => message.error(text)}
                onSuccess={(res, aksi) => {
                  if (aksi === 'SETUJU') {
                    const hasil = offerPrintSetelahSetujuOtor({
                      jenis: detail.jenis,
                      snapshotRingkas: detail.snapshotRingkas,
                      header: res.printValidasi,
                      offer: printValidasi.offer,
                      discard: printValidasi.discard,
                      showError: (text) => message.error(text),
                    })
                    if (hasil === 'offered') {
                      message.success(res.message)
                      tandaiDiputus(res.request.status || 'DISETUJUI')
                      return
                    }
                    modal.success({
                      title: 'Otorisasi disetujui',
                      content: res.message,
                      okText: 'Mengerti',
                      onOk: () => navigate('/otorisasi/pending', { replace: true }),
                    })
                    return
                  }
                  message.success(res.message)
                  navigate('/otorisasi/pending', { replace: true })
                }}
              />
            )}

            {printValidasi.canPrint && !printValidasi.modalOpen && (
              <Button block style={{ marginTop: 16 }} onClick={printValidasi.reopen}>
                Cetak validasi
              </Button>
            )}

            {detail.canCabut && (
              <div style={{ marginTop: 16 }}>
                {!detail.canPutus && (
                  <Paragraph type="secondary">
                    Anda adalah pengaju. Detail bersifat baca saja. Anda dapat mencabut permintaan
                    selama masih menunggu otorisasi.
                  </Paragraph>
                )}
                <Button danger block ghost={detail.canPutus} loading={acting} onClick={() => void doCabut()}>
                  Cabut Permintaan
                </Button>
              </div>
            )}

            {!detail.canPutus && !detail.canCabut && !printValidasi.canPrint && (
              <Paragraph type="secondary" style={{ marginTop: 16 }}>
                Tidak ada aksi tersedia untuk peran Anda pada request ini
                {detail.status !== 'MENUNGGU' ? ' (sudah diputus).' : '.'}
              </Paragraph>
            )}

            <Button
              style={{ marginTop: 16 }}
              block
              onClick={() => navigate('/otorisasi/pending')}
            >
              Kembali ke Pending
            </Button>
          </Card>
        </Col>
      </Row>

      <JadwalNotebookPreview
        open={previewOpen}
        loanId={detail.loanContractId}
        onClose={() => setPreviewOpen(false)}
      />

      <PrintValidasiModal
        open={printValidasi.modalOpen}
        header={printValidasi.header}
        onNanti={printValidasi.onNanti}
        onPrinted={printValidasi.onPrinted}
      />
    </div>
  )
}
