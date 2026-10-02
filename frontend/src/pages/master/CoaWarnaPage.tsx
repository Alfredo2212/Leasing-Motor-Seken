import { useEffect, useMemo, useState } from 'react'
import { App, Button, ColorPicker, Space, Table, Typography } from 'antd'
import type { Color } from 'antd/es/color-picker'
import type { ColumnsType } from 'antd/es/table'
import {
  COA_ROOT_LABELS,
  DEFAULT_COA_WARNA,
  getCoaWarna,
  resetCoaWarna,
  updateCoaWarna,
  type CoaWarnaItem,
} from '../../api/coa'
import styles from '../setting/SettingPage.module.css'

const { Text, Paragraph } = Typography

const ROOTS = ['100000', '200000', '300000', '400000', '500000'] as const
const LEVELS = [1, 2, 3, 4, 5] as const

type MatrixRow = {
  key: string
  rootKode: string
  rootLabel: string
  colors: Record<number, string>
}

function itemsToMap(items: CoaWarnaItem[]): Map<string, string> {
  const map = new Map<string, string>()
  for (const item of items) {
    map.set(`${item.rootKode}:${item.level}`, item.colorHex.toUpperCase())
  }
  return map
}

function mapToItems(map: Map<string, string>): CoaWarnaItem[] {
  const out: CoaWarnaItem[] = []
  for (const root of ROOTS) {
    for (const level of LEVELS) {
      const hex = map.get(`${root}:${level}`) ?? '#000000'
      out.push({ rootKode: root, level, colorHex: hex.toUpperCase() })
    }
  }
  return out
}

function normalizeHex(value: string | Color): string {
  if (typeof value === 'string') {
    const raw = value.startsWith('#') ? value : `#${value}`
    return raw.slice(0, 7).toUpperCase()
  }
  return value.toHexString().slice(0, 7).toUpperCase()
}

export function CoaWarnaPage() {
  const { message, modal } = App.useApp()
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [palette, setPalette] = useState<Map<string, string>>(() => itemsToMap(DEFAULT_COA_WARNA))

  const load = async () => {
    setLoading(true)
    try {
      const data = await getCoaWarna()
      setPalette(itemsToMap(data.items?.length ? data.items : DEFAULT_COA_WARNA))
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat warna COA')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const setCell = (rootKode: string, level: number, hex: string) => {
    setPalette((prev) => {
      const next = new Map(prev)
      next.set(`${rootKode}:${level}`, normalizeHex(hex))
      return next
    })
  }

  const onSave = async () => {
    setSaving(true)
    try {
      const result = await updateCoaWarna(mapToItems(palette))
      message.success(result.message)
      setPalette(itemsToMap(result.data.items))
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan warna COA')
    } finally {
      setSaving(false)
    }
  }

  const onReset = () => {
    modal.confirm({
      title: 'Kembalikan warna default?',
      content:
        'Semua warna root × level akan dikembalikan ke default sistem dan langsung disimpan untuk semua pengguna.',
      okText: 'Ya, reset',
      cancelText: 'Batal',
      onOk: async () => {
        setSaving(true)
        try {
          const result = await resetCoaWarna()
          message.success(result.message)
          setPalette(itemsToMap(result.data.items))
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal mereset warna COA')
          throw err
        } finally {
          setSaving(false)
        }
      },
    })
  }

  const rows: MatrixRow[] = useMemo(
    () =>
      ROOTS.map((rootKode) => ({
        key: rootKode,
        rootKode,
        rootLabel: COA_ROOT_LABELS[rootKode] ?? rootKode,
        colors: Object.fromEntries(
          LEVELS.map((level) => [level, palette.get(`${rootKode}:${level}`) ?? '#000000']),
        ),
      })),
    [palette],
  )

  const columns: ColumnsType<MatrixRow> = [
    {
      title: 'Root',
      dataIndex: 'rootLabel',
      width: 160,
      fixed: 'left',
      render: (label: string, row) => (
        <span>
          <Text strong>{label}</Text>
          <br />
          <Text type="secondary" style={{ fontSize: 12 }}>
            {row.rootKode}
          </Text>
        </span>
      ),
    },
    ...LEVELS.map((level) => ({
      title: level === 5 ? 'Level 5 (Leaf)' : `Level ${level}`,
      dataIndex: ['colors', level] as unknown as string,
      width: 130,
      align: 'center' as const,
      render: (_: unknown, row: MatrixRow) => (
        <ColorPicker
          value={row.colors[level]}
          disabled={loading || saving}
          disabledAlpha
          showText
          format="hex"
          onChangeComplete={(color) => setCell(row.rootKode, level, normalizeHex(color))}
        />
      ),
    })),
  ]

  return (
    <div className={styles.panel}>
      <Paragraph type="secondary" style={{ marginTop: 0 }}>
        Atur warna tampilan pohon Chart of Accounts per root dan level. Perubahan berlaku untuk
        semua pengguna setelah disimpan. Warna dipakai di Master COA serta Laporan Neraca dan
        Laporan Laba Rugi (layar; export PDF/Excel tetap monokrom).
      </Paragraph>

      <Table<MatrixRow>
        size="middle"
        loading={loading}
        pagination={false}
        rowKey="key"
        columns={columns}
        dataSource={rows}
        scroll={{ x: 820 }}
        style={{ marginBottom: 16 }}
      />

      <Space>
        <Button type="primary" loading={saving} onClick={() => void onSave()}>
          Simpan
        </Button>
        <Button disabled={loading || saving} onClick={onReset}>
          Reset default
        </Button>
      </Space>
    </div>
  )
}
