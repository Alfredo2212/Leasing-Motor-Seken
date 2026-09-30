import { useEffect, useState } from 'react'
import {
  Breadcrumb,
  Button,
  Card,
  Col,
  Form,
  Input,
  Row,
  Space,
  Steps,
  Tag,
  Typography,
  message,
} from 'antd'
import { useNavigate, useParams } from 'react-router-dom'
import {
  cabutOtorisasi,
  getOtorisasiDetail,
  putusanOtorisasi,
  type OtorisasiDetail,
} from '../api/otorisasi'
import { JadwalNotebookPreview } from '../components/JadwalNotebookPreview'
import styles from './OtorisasiPendingDetailPage.module.css'

const { Title, Text, Paragraph } = Typography

function formatRp(n: number | null | undefined) {
  if (n == null) return '-'
  return `Rp ${n.toLocaleString('id-ID')}`
}

function formatDt(iso: string | null | undefined) {
  if (!iso) return '-'
  try {
    return new Date(iso).toLocaleString('id-ID')
  } catch {
    return iso
  }
}

function jenisLabel(jenis: string) {
  switch (jenis) {
    case 'DROPPING_KREDIT':
      return 'Dropping Kredit'
    case 'OTOR_TRANSAKSI':
      return 'Otorisasi Transaksi'
    case 'OTOR_REVERSAL':
      return 'Otorisasi Reversal'
    case 'OTOR_PELUNASAN_DIPERCEPAT':
      return 'Pelunasan Dipercepat'
    default:
      return jenis
  }
}

function parseSnapshot(json: string | null | undefined): Record<string, unknown> | null {
  if (!json) return null
  try {
    return JSON.parse(json) as Record<string, unknown>
  } catch {
    return null
  }
}

export function OtorisasiPendingDetailPage() {
  const { id } = useParams()
  const requestId = Number(id)
  const navigate = useNavigate()
  const [detail, setDetail] = useState<OtorisasiDetail | null>(null)
  const [loading, setLoading] = useState(true)
  const [acting, setActing] = useState(false)
  const [form] = Form.useForm<{ password: string; keterangan?: string }>()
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
      form.resetFields()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat detail')
      navigate('/otorisasi/pending', { replace: true })
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [requestId])

  const doPutusan = async (aksi: 'SETUJU' | 'TOLAK' | 'REVISI') => {
    if (!detail) return
    try {
      const values = await form.validateFields(
        aksi === 'SETUJU' ? ['password'] : ['password', 'keterangan'],
      )
      setActing(true)
      const res = await putusanOtorisasi(detail.id, {
        aksi,
        password: values.password,
        keterangan: values.keterangan,
      })
      message.success(res.message)
      navigate('/otorisasi/pending', { replace: true })
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setActing(false)
    }
  }

  const doCabut = async () => {
    if (!detail) return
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

  if (loading || !detail) {
    return (
      <div className={styles.page}>
        <Text type="secondary">Memuat detail otorisasi…</Text>
      </div>
    )
  }

  const snap = parseSnapshot(detail.snapshotRingkas)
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
            </div>

            <Paragraph className={styles.lead}>
              Permintaan <Text strong>{jenisLabel(detail.jenis)}</Text>
              {detail.debtorNama ? (
                <>
                  {' '}
                  untuk debitur <Text strong>{detail.debtorNama}</Text>
                </>
              ) : null}
              {detail.plafon != null ? <> · plafon {formatRp(detail.plafon)}</> : null}. Diajukan oleh{' '}
              <Text strong>{detail.pengajuNama ?? '-'}</Text> pada {formatDt(detail.createdAt)}.
            </Paragraph>

            <div className={styles.section}>
              <Text strong>Informasi Transaksi</Text>
              <div className={styles.kvGrid}>
                <div>
                  <Text type="secondary">Jenis</Text>
                  <div>{jenisLabel(detail.jenis)}</div>
                </div>
                <div>
                  <Text type="secondary">Jalur</Text>
                  <div>{detail.jalur}</div>
                </div>
                <div>
                  <Text type="secondary">No. Referensi</Text>
                  <div>{detail.noReferensiInternal ?? '-'}</div>
                </div>
                <div>
                  <Text type="secondary">Status kredit</Text>
                  <div>{detail.loanStatus ?? '-'}</div>
                </div>
                <div>
                  <Text type="secondary">Pengaju</Text>
                  <div>{detail.pengajuNama ?? '-'}</div>
                </div>
                <div>
                  <Text type="secondary">Assignee (tukang otor)</Text>
                  <div>{detail.assigneeNama ?? '-'}</div>
                </div>
                {detail.tenorBulan != null && (
                  <div>
                    <Text type="secondary">Tenor</Text>
                    <div>{detail.tenorBulan} bulan</div>
                  </div>
                )}
                {detail.sukuBungaFlat != null && (
                  <div>
                    <Text type="secondary">Bunga flat</Text>
                    <div>{detail.sukuBungaFlat}% p.a.</div>
                  </div>
                )}
                {detail.plafon != null && (
                  <div>
                    <Text type="secondary">Plafon</Text>
                    <div>{formatRp(detail.plafon)}</div>
                  </div>
                )}
              </div>
            </div>

            {detail.jenis === 'DROPPING_KREDIT' && detail.loanContractId != null && (
              <div className={styles.section}>
                <Space>
                  <Button onClick={() => setPreviewOpen(true)}>Lihat Preview Jadwal</Button>
                </Space>
              </div>
            )}

            {snap && (
              <div className={styles.section}>
                <Text strong>Ringkasan Snapshot</Text>
                <pre className={styles.snapshot}>{JSON.stringify(snap, null, 2)}</pre>
              </div>
            )}

            {!snap && detail.snapshotRingkas && (
              <div className={styles.section}>
                <Text strong>Snapshot</Text>
                <Paragraph type="secondary">{detail.snapshotRingkas}</Paragraph>
              </div>
            )}

            <div className={styles.section}>
              <Text strong>Riwayat Proses</Text>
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
                      {s.at ? ` · ${formatDt(s.at)}` : ''}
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
              <Form form={form} layout="vertical" style={{ marginTop: 16 }}>
                <Form.Item
                  name="password"
                  label="Password login Anda"
                  rules={[{ required: true, message: 'Password wajib' }]}
                >
                  <Input.Password placeholder="Password login" autoComplete="current-password" />
                </Form.Item>
                <Form.Item
                  name="keterangan"
                  label="Keterangan / catatan"
                  extra="Wajib untuk Tolak dan Revisi"
                >
                  <Input.TextArea rows={3} placeholder="Opsional untuk Setuju" />
                </Form.Item>
                <Space direction="vertical" style={{ width: '100%' }} size="middle">
                  <Button
                    type="primary"
                    block
                    size="large"
                    loading={acting}
                    onClick={() => void doPutusan('SETUJU')}
                  >
                    Setujui Transaksi
                  </Button>
                  <Button danger block loading={acting} onClick={() => void doPutusan('TOLAK')}>
                    Tolak Transaksi
                  </Button>
                  <Button block loading={acting} onClick={() => void doPutusan('REVISI')}>
                    Minta Revisi
                  </Button>
                </Space>
              </Form>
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

            {!detail.canPutus && !detail.canCabut && (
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
    </div>
  )
}
