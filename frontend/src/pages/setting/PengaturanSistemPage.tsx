import { useEffect, useState } from 'react'
import {
  App,
  Button,
  ColorPicker,
  Form,
  Input,
  Space,
  Switch,
  Upload,
} from 'antd'
import type { Color } from 'antd/es/color-picker'
import type { UploadFile } from 'antd/es/upload/interface'
import { BgColorsOutlined, DeleteOutlined, UploadOutlined } from '@ant-design/icons'
import {
  brandingLogoUrl,
  brandingLoginBackgroundUrl,
  deleteBrandingLogo,
  deleteLoginBackground,
  getBranding,
  updateBranding,
  uploadBrandingLogo,
  uploadLoginBackground,
  type CompanyBranding,
} from '../../api/branding'
import { useBranding } from '../../branding/BrandingContext'
import {
  DEFAULT_SYSTEM_NAME,
  DEFAULT_TAGLINE,
} from '../../branding/brandingDefaults'
import { BrandMark } from '../../components/BrandMark'
import {
  brand,
  deriveSidebarDeep,
  deriveSidebarMid,
} from '../../theme/motokreditTheme'
import { SettingPageLayout } from './SettingPageLayout'
import settingStyles from './SettingPage.module.css'
import styles from './PengaturanSistemPage.module.css'

const HEX_PATTERN = /^#[0-9A-Fa-f]{6}$/
const LOGO_ACCEPT = 'image/jpeg,image/png,image/webp,.jpg,.jpeg,.png,.webp'
const LOGO_MAX_BYTES = 2 * 1024 * 1024
const LOGIN_BG_MAX_BYTES = 5 * 1024 * 1024

type FormValues = {
  namaSistem: string
  namaPdf: string
  tagline: string
  colorPrimary: string
  colorSidebar: string
  alamat: string
  telepon: string
  emailPerusahaan: string
  emailIt: string
  kopSuratAktif: boolean
}

function normalizeHex(
  value: string | Color | null | undefined,
  fallback: string = brand.colorPrimary,
): string {
  if (value == null || value === '') {
    return fallback
  }
  if (typeof value === 'string') {
    const raw = value.startsWith('#') ? value : `#${value}`
    return raw.slice(0, 7).toUpperCase()
  }
  return value.toHexString().slice(0, 7).toUpperCase()
}

function isValidHex(value: string | null | undefined): boolean {
  return Boolean(value && HEX_PATTERN.test(value))
}

function effectiveColor(
  value: string | null | undefined,
  fallback: string = brand.colorPrimary,
): string {
  return isValidHex(value) ? value!.toUpperCase() : fallback
}

function fileFromList(list: UploadFile[] | undefined): File | null {
  const file = list?.[0]?.originFileObj
  return file instanceof File ? file : null
}

function validateImageFile(
  file: File,
  maxBytes: number,
  sizeLabel: string,
): string | null {
  const name = file.name.toLowerCase()
  const okExt =
    name.endsWith('.jpg') ||
    name.endsWith('.jpeg') ||
    name.endsWith('.png') ||
    name.endsWith('.webp')
  const okMime =
    file.type === 'image/jpeg' ||
    file.type === 'image/png' ||
    file.type === 'image/webp' ||
    file.type === ''
  if (!okExt || !okMime) {
    return 'Format file harus JPG, PNG, atau WebP.'
  }
  if (file.size > maxBytes) {
    return `Ukuran file maksimal ${sizeLabel}.`
  }
  return null
}

function cacheKey(branding: CompanyBranding | null): string {
  if (!branding?.updatedAt) {
    return String(Date.now())
  }
  return branding.updatedAt
}

export function PengaturanSistemPage() {
  const { message } = App.useApp()
  const { apply: applyRuntimeBranding } = useBranding()
  const [form] = Form.useForm<FormValues>()
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [uploadingLogo, setUploadingLogo] = useState(false)
  const [uploadingBg, setUploadingBg] = useState(false)
  const [branding, setBranding] = useState<CompanyBranding | null>(null)

  const watchNamaSistem = Form.useWatch('namaSistem', form)
  const watchNamaPdf = Form.useWatch('namaPdf', form)
  const watchTagline = Form.useWatch('tagline', form)
  const watchColor = Form.useWatch('colorPrimary', form)
  const watchSidebarColor = Form.useWatch('colorSidebar', form)
  const watchAlamat = Form.useWatch('alamat', form)
  const watchTelepon = Form.useWatch('telepon', form)
  const watchEmail = Form.useWatch('emailPerusahaan', form)
  const watchKopSuratAktif = Form.useWatch('kopSuratAktif', form)
  const previewKopAktif = watchKopSuratAktif !== false

  const previewNamaSistem =
    (watchNamaSistem ?? branding?.namaSistem ?? '').trim() || DEFAULT_SYSTEM_NAME
  const previewNamaPdf =
    (watchNamaPdf ?? branding?.namaPdf ?? '').trim() || previewNamaSistem
  const previewTaglineRaw = (watchTagline ?? branding?.tagline ?? '').trim()
  const previewTagline = previewTaglineRaw || DEFAULT_TAGLINE
  const showDefaultTagline = !previewTaglineRaw
  const previewColor = effectiveColor(watchColor ?? branding?.colorPrimary)
  const previewSidebar = effectiveColor(
    watchSidebarColor ?? branding?.colorSidebar,
    brand.colorNavyDeep,
  )
  const previewAlamat = (watchAlamat ?? branding?.alamat ?? '').trim()
  const previewTelepon = (watchTelepon ?? branding?.telepon ?? '').trim()
  const previewEmail = (watchEmail ?? branding?.emailPerusahaan ?? '').trim()
  const contactLine = [previewTelepon, previewEmail].filter(Boolean).join(' · ')
  const hasLogo = Boolean(branding?.hasLogo)
  const hasLoginBg = Boolean(branding?.hasLoginBackground)
  const logoSrc = hasLogo ? brandingLogoUrl(cacheKey(branding)) : null
  const loginBgSrc = hasLoginBg ? brandingLoginBackgroundUrl(cacheKey(branding)) : null

  const applyBranding = (next: CompanyBranding) => {
    setBranding(next)
    applyRuntimeBranding(next)
    form.setFieldsValue({
      namaSistem: next.namaSistem ?? '',
      namaPdf: next.namaPdf ?? '',
      tagline: next.tagline ?? '',
      colorPrimary: effectiveColor(next.colorPrimary),
      colorSidebar: effectiveColor(next.colorSidebar, brand.colorNavyDeep),
      alamat: next.alamat ?? '',
      telepon: next.telepon ?? '',
      emailPerusahaan: next.emailPerusahaan ?? '',
      emailIt: next.emailIt ?? '',
      kopSuratAktif: next.kopSuratAktif !== false,
    })
  }

  const load = async () => {
    setLoading(true)
    try {
      const data = await getBranding()
      applyBranding(data)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat pengaturan sistem')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const onFinish = async (values: FormValues) => {
    const colorRaw =
      typeof values.colorPrimary === 'string'
        ? values.colorPrimary.trim()
        : normalizeHex(values.colorPrimary)
    const colorPrimary = colorRaw ? normalizeHex(colorRaw) : brand.colorPrimary
    if (colorRaw && !isValidHex(colorPrimary)) {
      message.error('Warna primer harus format #RRGGBB')
      return
    }
    const sidebarRaw =
      typeof values.colorSidebar === 'string'
        ? values.colorSidebar.trim()
        : normalizeHex(values.colorSidebar, brand.colorNavyDeep)
    const colorSidebar = sidebarRaw
      ? normalizeHex(sidebarRaw, brand.colorNavyDeep)
      : brand.colorNavyDeep
    if (sidebarRaw && !isValidHex(colorSidebar)) {
      message.error('Warna sidebar harus format #RRGGBB')
      return
    }
    setSaving(true)
    try {
      const result = await updateBranding({
        namaSistem: values.namaSistem?.trim() ?? '',
        namaPdf: values.namaPdf?.trim() ?? '',
        tagline: values.tagline?.trim() ?? '',
        colorPrimary,
        colorSidebar,
        alamat: values.alamat?.trim() ?? '',
        telepon: values.telepon?.trim() ?? '',
        emailPerusahaan: values.emailPerusahaan?.trim() ?? '',
        emailIt: values.emailIt?.trim() ?? '',
        kopSuratAktif: values.kopSuratAktif !== false,
      })
      applyBranding(result.branding)
      message.success(result.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan pengaturan sistem')
    } finally {
      setSaving(false)
    }
  }

  const onLogoSelect = async (fileList: UploadFile[]) => {
    const file = fileFromList(fileList)
    if (!file) {
      return
    }
    const error = validateImageFile(file, LOGO_MAX_BYTES, '2MB')
    if (error) {
      message.error(error)
      return
    }
    setUploadingLogo(true)
    try {
      const result = await uploadBrandingLogo(file)
      applyBranding(result.branding)
      message.success(result.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal mengunggah logo')
    } finally {
      setUploadingLogo(false)
    }
  }

  const onLoginBgSelect = async (fileList: UploadFile[]) => {
    const file = fileFromList(fileList)
    if (!file) {
      return
    }
    const error = validateImageFile(file, LOGIN_BG_MAX_BYTES, '5MB')
    if (error) {
      message.error(error)
      return
    }
    setUploadingBg(true)
    try {
      const result = await uploadLoginBackground(file)
      applyBranding(result.branding)
      message.success(result.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal mengunggah gambar latar login')
    } finally {
      setUploadingBg(false)
    }
  }

  const onDeleteLogo = async () => {
    setUploadingLogo(true)
    try {
      const result = await deleteBrandingLogo()
      applyBranding(result.branding)
      message.success(result.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menghapus logo')
    } finally {
      setUploadingLogo(false)
    }
  }

  const onDeleteLoginBg = async () => {
    setUploadingBg(true)
    try {
      const result = await deleteLoginBackground()
      applyBranding(result.branding)
      message.success(result.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menghapus gambar latar login')
    } finally {
      setUploadingBg(false)
    }
  }

  const busy = loading || saving || uploadingLogo || uploadingBg

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Setting', to: '/setting' },
        { label: 'Pengaturan Sistem' },
      ]}
      title="Pengaturan Sistem"
      description="Atur identitas, logo, warna merek, dan kontak perusahaan untuk tampilan aplikasi serta kop surat."
      icon={<BgColorsOutlined />}
    >
      {/*
        File logo & latar login disimpan lokal di disk server:
        data/uploads/company — tidak memerlukan CDN / internet.
      */}
      <Form
        form={form}
        layout="vertical"
        onFinish={onFinish}
        disabled={loading}
        initialValues={{
          colorPrimary: brand.colorPrimary,
          colorSidebar: brand.colorNavyDeep,
          kopSuratAktif: true,
        }}
      >
        <div className={styles.layout}>
          <p className={styles.sectionHint} style={{ marginTop: 0, marginBottom: 0 }}>
            Logo dan gambar latar disimpan lokal di folder <code>data/uploads/company</code> pada
            server — tidak memerlukan koneksi internet atau CDN.
          </p>
          <div className={styles.previewStrip}>
            <div>
              <p className={styles.previewLabel}>Preview sidebar</p>
              <div
                className={styles.sidebarSwatch}
                style={{
                  background: `linear-gradient(180deg, ${previewSidebar} 0%, ${deriveSidebarMid(previewSidebar)} 55%, ${deriveSidebarDeep(previewSidebar)} 100%)`,
                }}
              >
                <div className={styles.sidebarBrand}>
                  <span className={styles.sidebarLogo}>
                    {logoSrc ? (
                      <img className={styles.sidebarLogoImg} src={logoSrc} alt="" />
                    ) : (
                      <BrandMark size={22} />
                    )}
                  </span>
                  <span className={styles.sidebarName}>{previewNamaSistem}</span>
                </div>
                <p className={styles.sidebarTagline}>
                  {showDefaultTagline ? DEFAULT_TAGLINE : previewTagline}
                </p>
                <div
                  className={styles.sidebarAccent}
                  style={{ background: previewColor }}
                  aria-hidden
                />
              </div>
            </div>
            <div>
              <p className={styles.previewLabel}>Preview kop surat</p>
              {previewKopAktif ? (
                <div className={styles.letterheadPreview}>
                  <div className={styles.letterheadRow}>
                    <span
                      className={styles.letterheadLogo}
                      style={{ background: previewSidebar }}
                    >
                      {logoSrc ? (
                        <img className={styles.letterheadLogoImg} src={logoSrc} alt="" />
                      ) : (
                        <BrandMark size={28} />
                      )}
                    </span>
                    <div>
                      <p className={styles.letterheadName}>{previewNamaPdf}</p>
                      {previewAlamat ? (
                        <p className={styles.letterheadMeta}>{previewAlamat}</p>
                      ) : null}
                      {contactLine ? (
                        <p className={styles.letterheadMeta}>{contactLine}</p>
                      ) : null}
                    </div>
                  </div>
                  <p className={styles.letterheadTitle}>Judul Laporan (contoh)</p>
                </div>
              ) : (
                <div className={`${styles.letterheadPreview} ${styles.letterheadPreviewOff}`}>
                  <p className={styles.letterheadOffTitle}>Kop surat nonaktif</p>
                  <p className={styles.letterheadOffHint}>
                    Ekspor PDF dan Excel tidak menampilkan kop surat.
                  </p>
                </div>
              )}
            </div>
          </div>

          <div className={settingStyles.panel}>
            <p className={styles.sectionTitle}>Identitas</p>
            <p className={styles.sectionHint}>
              Nama sistem tampil di sidebar, login, judul browser, dan copyright. Nama PDF dipakai
              sebagai kop surat.
            </p>
            <Form.Item
              label="Nama sistem"
              name="namaSistem"
              rules={[{ max: 100, message: 'Nama sistem maksimal 100 karakter' }]}
              extra={`Kosongkan untuk memakai default: ${DEFAULT_SYSTEM_NAME}`}
            >
              <Input maxLength={100} placeholder={DEFAULT_SYSTEM_NAME} allowClear />
            </Form.Item>
            <Form.Item
              label="Nama PDF / kop surat"
              name="namaPdf"
              rules={[{ max: 100, message: 'Nama PDF maksimal 100 karakter' }]}
              extra="Nama perusahaan pada letterhead PDF & Excel"
            >
              <Input maxLength={100} placeholder="PT Contoh Pembiayaan" allowClear />
            </Form.Item>
            <Form.Item
              label="Tagline"
              name="tagline"
              rules={[{ max: 80, message: 'Tagline maksimal 80 karakter' }]}
              extra={`Opsional. Kosongkan untuk tagline default: "${DEFAULT_TAGLINE}"`}
            >
              <Input maxLength={80} showCount placeholder={DEFAULT_TAGLINE} allowClear />
            </Form.Item>
          </div>

          <div className={settingStyles.panel}>
            <p className={styles.sectionTitle}>Branding</p>
            <p className={styles.sectionHint}>
              Warna utama untuk aksen aplikasi. Warna sidebar juga dipakai sebagai tint overlay
              halaman login. Logo dipakai di UI dan kop surat. Latar login mengisi seluruh halaman
              login.
            </p>

            <Form.Item label="Warna utama" extra={`Default: ${brand.colorPrimary}`}>
              <Space className={styles.colorRow} wrap>
                <ColorPicker
                  disabled={busy}
                  disabledAlpha
                  showText
                  format="hex"
                  value={previewColor}
                  onChangeComplete={(color) => {
                    form.setFieldValue('colorPrimary', normalizeHex(color))
                  }}
                />
                <Form.Item
                  name="colorPrimary"
                  noStyle
                  rules={[
                    {
                      validator: async (_, value) => {
                        const hex =
                          typeof value === 'string' ? value.trim() : normalizeHex(value)
                        if (!hex) {
                          return
                        }
                        if (!HEX_PATTERN.test(hex)) {
                          throw new Error('Warna primer harus format #RRGGBB')
                        }
                      },
                    },
                  ]}
                >
                  <Input
                    className={styles.colorHex}
                    maxLength={7}
                    placeholder={brand.colorPrimary}
                    onBlur={(e) => {
                      const next = e.target.value.trim()
                      if (!next) {
                        form.setFieldValue('colorPrimary', brand.colorPrimary)
                        return
                      }
                      const hex = normalizeHex(next)
                      form.setFieldValue('colorPrimary', hex)
                      if (!isValidHex(hex)) {
                        message.error('Warna primer harus format #RRGGBB')
                      }
                    }}
                  />
                </Form.Item>
              </Space>
            </Form.Item>

            <Form.Item
              label="Warna sidebar / login"
              extra={`Default: ${brand.colorNavyDeep}. Dipakai di menu sidebar dan overlay semi-transparan halaman login.`}
            >
              <Space className={styles.colorRow} wrap>
                <ColorPicker
                  disabled={busy}
                  disabledAlpha
                  showText
                  format="hex"
                  value={previewSidebar}
                  onChangeComplete={(color) => {
                    form.setFieldValue(
                      'colorSidebar',
                      normalizeHex(color, brand.colorNavyDeep),
                    )
                  }}
                />
                <Form.Item
                  name="colorSidebar"
                  noStyle
                  rules={[
                    {
                      validator: async (_, value) => {
                        const hex =
                          typeof value === 'string'
                            ? value.trim()
                            : normalizeHex(value, brand.colorNavyDeep)
                        if (!hex) {
                          return
                        }
                        if (!HEX_PATTERN.test(hex)) {
                          throw new Error('Warna sidebar harus format #RRGGBB')
                        }
                      },
                    },
                  ]}
                >
                  <Input
                    className={styles.colorHex}
                    maxLength={7}
                    placeholder={brand.colorNavyDeep}
                    onBlur={(e) => {
                      const next = e.target.value.trim()
                      if (!next) {
                        form.setFieldValue('colorSidebar', brand.colorNavyDeep)
                        return
                      }
                      const hex = normalizeHex(next, brand.colorNavyDeep)
                      form.setFieldValue('colorSidebar', hex)
                      if (!isValidHex(hex)) {
                        message.error('Warna sidebar harus format #RRGGBB')
                      }
                    }}
                  />
                </Form.Item>
              </Space>
            </Form.Item>

            <Form.Item label="Logo">
              <div className={styles.uploadBlock}>
                <div className={styles.uploadPreviewRow}>
                  <div
                    className={styles.logoPreview}
                    style={{ background: previewSidebar }}
                  >
                    {logoSrc ? (
                      <img className={styles.logoPreviewImg} src={logoSrc} alt="Preview logo" />
                    ) : (
                      <BrandMark size={40} />
                    )}
                  </div>
                  <div className={styles.uploadActions}>
                    <Upload
                      accept={LOGO_ACCEPT}
                      maxCount={1}
                      showUploadList={false}
                      beforeUpload={() => false}
                      disabled={busy}
                      onChange={({ fileList }) => void onLogoSelect(fileList)}
                    >
                      <Button icon={<UploadOutlined />} loading={uploadingLogo} disabled={busy}>
                        Unggah logo
                      </Button>
                    </Upload>
                    {hasLogo ? (
                      <Button
                        danger
                        icon={<DeleteOutlined />}
                        onClick={() => void onDeleteLogo()}
                        disabled={busy}
                      >
                        Hapus
                      </Button>
                    ) : null}
                  </div>
                </div>
                <p className={styles.sectionHint}>
                  PNG, JPG, atau WebP. Maksimal 2MB. Jika kosong, dipakai ikon default{' '}
                  {DEFAULT_SYSTEM_NAME}.
                </p>
              </div>
            </Form.Item>

            <Form.Item label="Latar halaman login" style={{ marginBottom: 0 }}>
              <div className={styles.uploadBlock}>
                <div className={styles.uploadPreviewRow}>
                  <div className={styles.bgPreview}>
                    {loginBgSrc ? (
                      <img
                        className={styles.bgPreviewImg}
                        src={loginBgSrc}
                        alt="Preview latar login"
                      />
                    ) : (
                      <span className={styles.bgPreviewEmpty}>Latar default login</span>
                    )}
                  </div>
                  <div className={styles.uploadActions}>
                    <Upload
                      accept={LOGO_ACCEPT}
                      maxCount={1}
                      showUploadList={false}
                      beforeUpload={() => false}
                      disabled={busy}
                      onChange={({ fileList }) => void onLoginBgSelect(fileList)}
                    >
                      <Button icon={<UploadOutlined />} loading={uploadingBg} disabled={busy}>
                        Unggah latar
                      </Button>
                    </Upload>
                    {hasLoginBg ? (
                      <Button
                        danger
                        icon={<DeleteOutlined />}
                        onClick={() => void onDeleteLoginBg()}
                        disabled={busy}
                      >
                        Hapus
                      </Button>
                    ) : null}
                  </div>
                </div>
                <p className={styles.sectionHint}>
                  PNG, JPG, atau WebP. Maksimal 5MB. Jika kosong, tampilan login tetap seperti
                  sekarang.
                </p>
              </div>
            </Form.Item>
          </div>

          <div className={settingStyles.panel}>
            <p className={styles.sectionTitle}>Kontak &amp; Kop Surat</p>
            <p className={styles.sectionHint}>
              Data di bawah tampil pada letterhead PDF/Excel. Email IT terpisah untuk kontak
              dukungan teknis.
            </p>
            <Form.Item
              label="Kop surat PDF &amp; Excel"
              name="kopSuratAktif"
              valuePropName="checked"
              extra="Jika nonaktif, semua ekspor PDF dan Excel tidak menampilkan kop surat."
            >
              <Switch checkedChildren="Aktif" unCheckedChildren="Nonaktif" />
            </Form.Item>
            <Form.Item
              label="Alamat"
              name="alamat"
              rules={[{ max: 300, message: 'Alamat maksimal 300 karakter' }]}
            >
              <Input.TextArea rows={3} maxLength={300} showCount allowClear />
            </Form.Item>
            <Form.Item
              label="Telepon"
              name="telepon"
              rules={[{ max: 100, message: 'Telepon maksimal 100 karakter' }]}
            >
              <Input maxLength={100} allowClear placeholder="021-1234567" />
            </Form.Item>
            <Form.Item
              label="Email perusahaan"
              name="emailPerusahaan"
              rules={[
                { max: 100, message: 'Email perusahaan maksimal 100 karakter' },
                { type: 'email', message: 'Format email perusahaan tidak valid' },
              ]}
            >
              <Input maxLength={100} allowClear placeholder="info@perusahaan.co.id" />
            </Form.Item>
            <Form.Item
              label="Email IT / dukungan"
              name="emailIt"
              rules={[
                { max: 100, message: 'Email IT maksimal 100 karakter' },
                { type: 'email', message: 'Format email IT tidak valid' },
              ]}
              style={{ marginBottom: 0 }}
            >
              <Input maxLength={100} allowClear placeholder="it@perusahaan.co.id" />
            </Form.Item>
          </div>

          <div className={styles.actions}>
            <Button type="primary" htmlType="submit" loading={saving} disabled={busy && !saving}>
              Simpan
            </Button>
            <Button onClick={() => void load()} disabled={busy}>
              Muat ulang
            </Button>
          </div>
        </div>
      </Form>
    </SettingPageLayout>
  )
}
