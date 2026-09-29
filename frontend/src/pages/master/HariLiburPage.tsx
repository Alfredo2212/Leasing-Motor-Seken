import { useEffect, useState } from 'react'
import { Button, Checkbox, Form, Select, message } from 'antd'
import { CalendarOutlined } from '@ant-design/icons'
import { getHariLibur, updateHariLibur } from '../../api/parameter'
import { SettingPageLayout } from '../setting/SettingPageLayout'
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

export function HariLiburPage() {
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
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Master', to: '/master' },
        { label: 'Pengaturan Hari Libur' },
      ]}
      title="Pengaturan Hari Libur"
      description="Libur mingguan, tanggal libur tambahan, dan override hari masuk"
      icon={<CalendarOutlined />}
    >
      <div className={`${styles.panel} ${styles.panelNarrow}`} style={{ maxWidth: 640 }}>
        <Form form={form} layout="vertical" disabled={loading}>
          <Form.Item name="liburFixDays" label="Libur fix (pola minggu)">
            <Checkbox.Group options={HARI_MINGGU} />
          </Form.Item>
          <Form.Item
            name="liburTambahan"
            label="Libur tambahan"
            extra="Ketik tanggal YYYY-MM-DD lalu Enter (bisa banyak)."
          >
            <Select mode="tags" tokenSeparators={[',']} placeholder="contoh 2026-03-01" />
          </Form.Item>
          <Form.Item
            name="hariMasukOverride"
            label="Hari masuk override"
            extra="Tanggal yang biasanya libur fix tetap masuk kerja."
          >
            <Select mode="tags" tokenSeparators={[',']} placeholder="contoh 2026-08-08" />
          </Form.Item>
          <Button type="primary" loading={saving} onClick={() => void onSave()}>
            Simpan
          </Button>
        </Form>
      </div>
    </SettingPageLayout>
  )
}
