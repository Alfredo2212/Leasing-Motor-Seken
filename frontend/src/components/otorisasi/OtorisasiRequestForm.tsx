import { Button, Form, Input, Typography } from 'antd'
import type { OtorisasiKandidat } from '../../api/otorisasi'
import { LongLabelSelect } from '../form/LongLabelSelect'

const { Title } = Typography

const DEFAULT_EMPTY_PLACEHOLDER = 'Tidak ada tukang otor dengan limit mencukupi'

export type OtorisasiRequestSubmitValues = {
  assigneeUserId: number
  password?: string
}

type OtorisasiRequestFormValues = {
  assigneeUserId?: number
  password?: string
}

export type OtorisasiRequestFormProps = {
  kandidat: OtorisasiKandidat[]
  loading?: boolean
  /** Extra disable (pengaturan, modal lain terbuka, dll.) — select + kedua tombol. */
  disabled?: boolean
  /** Disable tombol Setuju saja (mis. peringatan KOL terbuka). Select dan Minta Otorisasi tetap. */
  mejaDisabled?: boolean
  /** Placeholder select saat ada kandidat. */
  assigneePlaceholder: string
  /** Placeholder select saat kandidat kosong. */
  emptyPlaceholder?: string
  /** Label opsi. Default: `{fullName} ({username})`. */
  formatOptionLabel?: (kandidat: OtorisasiKandidat) => string
  onRemote: (values: OtorisasiRequestSubmitValues) => void | Promise<void>
  onMeja: (values: OtorisasiRequestSubmitValues) => void | Promise<void>
}

/**
 * Shared requester window body: dropdown assignee → Minta Otorisasi (REMOTE)
 * → blok Otorisasi langsung (password + Setuju / MEJA). Form owned internally.
 */
export function OtorisasiRequestForm({
  kandidat,
  loading,
  disabled,
  mejaDisabled,
  assigneePlaceholder,
  emptyPlaceholder = DEFAULT_EMPTY_PLACEHOLDER,
  formatOptionLabel = (k) => `${k.fullName} (${k.username})`,
  onRemote,
  onMeja,
}: OtorisasiRequestFormProps) {
  const [form] = Form.useForm<OtorisasiRequestFormValues>()
  const noKandidat = kandidat.length === 0
  const controlsDisabled = noKandidat || Boolean(disabled)

  const submit = async (jalur: 'REMOTE' | 'MEJA') => {
    if (jalur === 'MEJA' && mejaDisabled) return
    try {
      const fields =
        jalur === 'MEJA' ? (['assigneeUserId', 'password'] as const) : (['assigneeUserId'] as const)
      const values = await form.validateFields([...fields])
      if (values.assigneeUserId == null) return
      const payload: OtorisasiRequestSubmitValues = {
        assigneeUserId: values.assigneeUserId,
      }
      if (jalur === 'MEJA') {
        payload.password = values.password
        await onMeja(payload)
      } else {
        await onRemote(payload)
      }
    } catch (err) {
      if (err && typeof err === 'object' && 'errorFields' in err) return
    }
  }

  return (
    <Form form={form} layout="vertical">
      <Form.Item
        name="assigneeUserId"
        label="Tukang otor"
        rules={[{ required: true, message: 'Pilih assignee' }]}
      >
        <LongLabelSelect
          options={kandidat.map((k) => ({
            value: k.userId,
            label: formatOptionLabel(k),
          }))}
          placeholder={noKandidat ? emptyPlaceholder : assigneePlaceholder}
          disabled={controlsDisabled}
        />
      </Form.Item>
      <Button
        type="default"
        loading={loading}
        disabled={controlsDisabled}
        onClick={() => void submit('REMOTE')}
        block
      >
        Minta Otorisasi
      </Button>
      <Title level={5} style={{ marginTop: 16 }}>
        Otorisasi langsung
      </Title>
      <Form.Item name="password" label="Password login assignee">
        <Input.Password />
      </Form.Item>
      <Button
        type="primary"
        loading={loading}
        disabled={controlsDisabled || Boolean(mejaDisabled)}
        onClick={() => void submit('MEJA')}
        block
      >
        Setuju
      </Button>
    </Form>
  )
}
