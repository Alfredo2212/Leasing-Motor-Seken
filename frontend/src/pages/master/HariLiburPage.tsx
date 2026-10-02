import { useEffect, useState } from 'react'
import { App, Button, Checkbox, DatePicker, Form } from 'antd'
import type { Dayjs } from 'dayjs'
import dayjs from 'dayjs'
import { getHariLibur, updateHariLibur } from '../../api/parameter'
import styles from '../setting/SettingPage.module.css'

const HARI_MINGGU = [
  { value: 1, label: 'Senin' },
  { value: 2, label: 'Selasa' },
  { value: 3, label: 'Rabu' },
  { value: 4, label: 'Kamis' },
  { value: 5, label: 'Jumat' },
  { value: 6, label: 'Sabtu' },
  { value: 7, label: 'Minggu' },
]

function datesToDayjs(dates: string[] | undefined): Dayjs[] {
  return (dates ?? []).map((d) => dayjs(d, 'YYYY-MM-DD')).filter((d) => d.isValid())
}

function dayjsToDates(dates: Dayjs[] | null | undefined): string[] {
  return (dates ?? []).map((d) => d.format('YYYY-MM-DD'))
}

export function HariLiburPage() {
  const { message } = App.useApp()
  const [form] = Form.useForm()
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)

  const load = async () => {
    setLoading(true)
    try {
      const libur = await getHariLibur()
      form.setFieldsValue({
        liburFixDays: libur.liburFixDays,
        liburTambahan: libur.liburTambahan ?? [],
        hariMasukOverride: libur.hariMasukOverride ?? [],
      })
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat pengaturan hari libur')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const onSave = async () => {
    try {
      const values = await form.validateFields()
      setSaving(true)
      const result = await updateHariLibur(values)
      message.success(result.message)
      form.setFieldsValue({
        liburFixDays: result.data.liburFixDays,
        liburTambahan: result.data.liburTambahan ?? [],
        hariMasukOverride: result.data.hariMasukOverride ?? [],
      })
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className={`${styles.panel} ${styles.panelNarrow}`} style={{ maxWidth: 640 }}>
      <Form form={form} layout="vertical" disabled={loading}>
        <Form.Item name="liburFixDays" label="Libur fix (pola minggu)">
          <Checkbox.Group options={HARI_MINGGU} />
        </Form.Item>
        <Form.Item
          name="liburTambahan"
          label="Libur tambahan"
          extra="Pilih tanggal libur tambahan (bisa banyak)."
          getValueProps={(value: string[] | undefined) => ({ value: datesToDayjs(value) })}
          normalize={dayjsToDates}
        >
          <DatePicker
            multiple
            format="YYYY-MM-DD"
            placeholder="Pilih tanggal"
            style={{ width: '100%' }}
          />
        </Form.Item>
        <Form.Item
          name="hariMasukOverride"
          label="Hari masuk override"
          extra="Tanggal yang biasanya libur fix tetap masuk kerja (bisa banyak)."
          getValueProps={(value: string[] | undefined) => ({ value: datesToDayjs(value) })}
          normalize={dayjsToDates}
        >
          <DatePicker
            multiple
            format="YYYY-MM-DD"
            placeholder="Pilih tanggal"
            style={{ width: '100%' }}
          />
        </Form.Item>
        <Button type="primary" loading={saving} onClick={() => void onSave()}>
          Simpan
        </Button>
      </Form>
    </div>
  )
}
