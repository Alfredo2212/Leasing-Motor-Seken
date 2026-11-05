import { ArrowLeftOutlined } from '@ant-design/icons'
import { App, Button, Modal, Space, Spin, Tag, Typography } from 'antd'
import type { OtorisasiDetail, OtorisasiListItem, OtorisasiMutation } from '../../api/otorisasi'
import { OtorisasiDetailSections } from './OtorisasiDetailSections'
import { OtorisasiPutusanForm, type PutusanAksi } from './OtorisasiPutusanForm'
import { formatOtorisasiDt, formatOtorisasiRp, jenisOtorisasiLabel } from './otorisasiUi'
import styles from './OtorisasiAssigneeModal.module.css'

const { Text, Title } = Typography

export type OtorisasiAssigneeModalProps = {
  open: boolean
  items: OtorisasiListItem[]
  selectedId: number | null
  detail: OtorisasiDetail | null
  detailLoading: boolean
  onSelect: (id: number) => void
  onBackToList: () => void
  onDismiss: () => void
  /** After successful putusan — host refreshes stack. */
  onPutusanSuccess: (res: OtorisasiMutation, aksi: PutusanAksi, requestId: number) => void
  /** After putusan API error (race / conflict) — host refreshes / drops stale. */
  onPutusanError: (requestId: number, err: Error) => void
}

export function OtorisasiAssigneeModal({
  open,
  items,
  selectedId,
  detail,
  detailLoading,
  onSelect,
  onBackToList,
  onDismiss,
  onPutusanSuccess,
  onPutusanError,
}: OtorisasiAssigneeModalProps) {
  const inDetail = selectedId != null

  const title = inDetail
    ? detail
      ? `Detail: ${jenisOtorisasiLabel(detail.jenis)}`
      : 'Detail otorisasi'
    : `Otorisasi menunggu (${items.length})`

  const footer = (
    <Space style={{ width: '100%', justifyContent: 'space-between' }}>
      <p className={styles.footerNote}>
        Tutup hanya menyembunyikan popup — status tetap Menunggu.
      </p>
      <Space>
        {inDetail ? (
          <Button icon={<ArrowLeftOutlined />} onClick={onBackToList}>
            Kembali
          </Button>
        ) : null}
        <Button type="primary" onClick={onDismiss}>
          Tutup
        </Button>
      </Space>
    </Space>
  )

  return (
    <Modal
      open={open}
      title={title}
      onCancel={onDismiss}
      footer={footer}
      destroyOnClose
      width={760}
      maskClosable={false}
      centered
      styles={{ body: { maxHeight: 'min(70vh, 640px)', overflowY: 'auto' } }}
    >
      {inDetail ? (
        <DetailView
          detail={detail}
          loading={detailLoading}
          onPutusanSuccess={onPutusanSuccess}
          onPutusanError={onPutusanError}
        />
      ) : (
        <StackList items={items} onSelect={onSelect} />
      )}
    </Modal>
  )
}

function StackList({
  items,
  onSelect,
}: {
  items: OtorisasiListItem[]
  onSelect: (id: number) => void
}) {
  return (
    <>
      <p className={styles.hint} style={{ marginBottom: 12 }}>
        Ada permintaan yang menunggu putusan Anda. Pilih salah satu untuk melihat detail sebelum
        memutus.
      </p>
      <ul className={styles.stackList}>
        {items.map((row) => (
          <li key={row.id}>
            <button type="button" className={styles.stackItem} onClick={() => onSelect(row.id)}>
              <div className={styles.stackItemTop}>
                <Text strong>{jenisOtorisasiLabel(row.jenis)}</Text>
                <Tag color="processing">{row.status}</Tag>
              </div>
              <div className={styles.stackMeta}>
                <span>
                  Pengaju: <strong>{row.pengajuNama ?? '-'}</strong>
                </span>
                {row.jenis === 'PENGKINIAN_DATA' ? (
                  <span>
                    {(row.noReferensiInternal ?? '').startsWith('CIF ') ? 'Nasabah' : 'Referensi'}:{' '}
                    <strong>{row.noReferensiInternal ?? '-'}</strong>
                  </span>
                ) : (
                  <>
                    <span>
                      Ref: <strong>{row.noReferensiInternal ?? '-'}</strong>
                    </span>
                    <span>
                      Plafon: <strong>{formatOtorisasiRp(row.plafon)}</strong>
                    </span>
                  </>
                )}
                <span>
                  Diajukan: <strong>{formatOtorisasiDt(row.createdAt)}</strong>
                </span>
              </div>
            </button>
          </li>
        ))}
      </ul>
    </>
  )
}

function DetailView({
  detail,
  loading,
  onPutusanSuccess,
  onPutusanError,
}: {
  detail: OtorisasiDetail | null
  loading: boolean
  onPutusanSuccess: (res: OtorisasiMutation, aksi: PutusanAksi, requestId: number) => void
  onPutusanError: (requestId: number, err: Error) => void
}) {
  const { message } = App.useApp()

  if (loading || !detail) {
    return (
      <div style={{ textAlign: 'center', padding: '24px 0' }}>
        <Spin />
        <div style={{ marginTop: 12 }}>
          <Text type="secondary">Memuat detail…</Text>
        </div>
      </div>
    )
  }

  return (
    <div className={styles.detailBody}>
      <div>
        <Title level={5} style={{ margin: '0 0 2px' }}>
          {jenisOtorisasiLabel(detail.jenis)}
        </Title>
        <Text type="secondary" style={{ fontSize: 12 }}>
          No. Request <Text code>#{detail.id}</Text> · <Tag color="processing">{detail.status}</Tag>
        </Text>
      </div>

      {/* MENUNGGU assignee: jurnal.mode=PREVIEW dari GET /api/otorisasi/{id} */}
      <OtorisasiDetailSections detail={detail} />

      {detail.canPutus ? (
        <div className={styles.putusanPanel}>
          <Text strong>Panel putusan</Text>
          <OtorisasiPutusanForm
            requestId={detail.id}
            jenis={detail.jenis}
            loanContractId={detail.loanContractId}
            showError={(text) => message.error(text)}
            onSuccess={(res, aksi) => onPutusanSuccess(res, aksi, detail.id)}
            onError={(err) => onPutusanError(detail.id, err)}
          />
        </div>
      ) : (
        <p className={styles.hint}>
          Aksi putusan tidak tersedia untuk request ini
          {detail.status !== 'MENUNGGU' ? ' (sudah diputus).' : '.'}
        </p>
      )}
    </div>
  )
}
