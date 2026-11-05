import { Button, Form, Input, Space } from 'antd'
import { useState } from 'react'
import {
  putusanOtorisasi,
  type OtorisasiMutation,
} from '../../api/otorisasi'
import { usePeringatanKolGrup } from '../peringatan/usePeringatanKolGrup'

export type PutusanAksi = 'SETUJU' | 'TOLAK' | 'REVISI'

export type OtorisasiPutusanFormProps = {
  requestId: number
  /** Larger primary button (Detail page side panel). Default compact for popup. */
  size?: 'middle' | 'large'
  /** Hanya DROPPING_KREDIT yang menampilkan peringatan KOL grup sebelum Setuju. */
  jenis?: string | null
  loanContractId?: number | null
  onSuccess: (res: OtorisasiMutation, aksi: PutusanAksi) => void
  /** Called after API error (e.g. race / password salah) so host can refresh list. */
  onError?: (err: Error) => void
  /** Surface API / unexpected errors (parent usually uses App.useApp().message). */
  showError: (text: string) => void
}

type FormValues = {
  password: string
  keterangan?: string
}

/**
 * Shared assignee putusan form — password always; keterangan wajib for TOLAK & REVISI.
 * Used by popup modal and OtorisasiPendingDetailPage.
 */
export function OtorisasiPutusanForm({
  requestId,
  size = 'middle',
  jenis,
  loanContractId,
  onSuccess,
  onError,
  showError,
}: OtorisasiPutusanFormProps) {
  const [form] = Form.useForm<FormValues>()
  const [acting, setActing] = useState(false)
  const { denganPeringatan, modal: peringatanKolModal, terbuka: peringatanKolTerbuka } =
    usePeringatanKolGrup()

  const kirim = async (aksi: PutusanAksi, values: FormValues) => {
    setActing(true)
    try {
      const res = await putusanOtorisasi(requestId, {
        aksi,
        password: values.password,
        keterangan: values.keterangan?.trim() || undefined,
      })
      form.resetFields()
      onSuccess(res, aksi)
    } catch (err) {
      const error = err instanceof Error ? err : new Error('Gagal memutus otorisasi')
      showError(error.message)
      onError?.(error)
    } finally {
      setActing(false)
    }
  }

  const doPutusan = async (aksi: PutusanAksi) => {
    if (acting || peringatanKolTerbuka) return
    try {
      const values = await form.validateFields(
        aksi === 'SETUJU' ? ['password'] : ['password', 'keterangan'],
      )
      if (aksi !== 'SETUJU' && !values.keterangan?.trim()) {
        form.setFields([
          {
            name: 'keterangan',
            errors: ['Keterangan wajib untuk Tolak dan Revisi'],
          },
        ])
        return
      }
      if (
        aksi === 'SETUJU' &&
        jenis?.trim() === 'DROPPING_KREDIT' &&
        loanContractId != null
      ) {
        await denganPeringatan(loanContractId, () => kirim(aksi, values))
        return
      }
      await kirim(aksi, values)
    } catch (err) {
      // Ant Design validateFields rejects with errorFields — ignore those.
      if (err && typeof err === 'object' && 'errorFields' in err) return
      const error = err instanceof Error ? err : new Error('Gagal memutus otorisasi')
      showError(error.message)
      onError?.(error)
    }
  }

  return (
    <Form form={form} layout="vertical" style={{ marginTop: 8 }}>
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
        <Input.TextArea rows={size === 'large' ? 3 : 2} placeholder="Opsional untuk Setuju" />
      </Form.Item>
      <Space direction="vertical" style={{ width: '100%' }} size="middle">
        <Button
          type="primary"
          block
          size={size}
          loading={acting}
          disabled={peringatanKolTerbuka}
          onClick={() => void doPutusan('SETUJU')}
        >
          Setuju
        </Button>
        <Button
          danger
          block
          loading={acting}
          disabled={peringatanKolTerbuka}
          onClick={() => void doPutusan('TOLAK')}
        >
          Tolak
        </Button>
        <Button
          block
          loading={acting}
          disabled={peringatanKolTerbuka}
          onClick={() => void doPutusan('REVISI')}
        >
          Revisi
        </Button>
      </Space>
      {peringatanKolModal}
    </Form>
  )
}
