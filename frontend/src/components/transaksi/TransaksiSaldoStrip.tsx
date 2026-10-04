import { Flex, Spin, Typography, theme } from 'antd'

const { Text } = Typography

export type TransaksiSaldoStripItem = {
  key: string
  label: string
  saldo: number | null
  loading?: boolean
  tone?: 'default' | 'danger'
}

export type TransaksiSaldoStripProps = {
  items: TransaksiSaldoStripItem[]
}

function formatRp(n: number | null | undefined) {
  if (n == null) return '-'
  return `Rp ${n.toLocaleString('id-ID')}`
}

/**
 * Compact top-right saldo strip for transaksi pages (1–2 items).
 * Muted label above, strong Rp amount; subtle divider between items.
 */
export function TransaksiSaldoStrip({ items }: TransaksiSaldoStripProps) {
  const { token } = theme.useToken()

  if (items.length === 0) return null

  return (
    <Flex
      align="stretch"
      gap={0}
      wrap="wrap"
      justify="flex-end"
      style={{ textAlign: 'right', maxWidth: '100%' }}
    >
      {items.map((item, index) => {
        const isDanger = item.tone === 'danger'
        const amountColor = isDanger ? token.colorError : token.colorText
        return (
          <div
            key={item.key}
            style={{
              paddingInline: 14,
              paddingBlock: 2,
              borderLeft:
                index > 0 ? `1px solid ${token.colorBorderSecondary ?? token.colorBorder}` : undefined,
              minWidth: 0,
            }}
          >
            <Text
              type="secondary"
              style={{
                display: 'block',
                fontSize: 11,
                lineHeight: 1.3,
                letterSpacing: '0.02em',
                textTransform: 'uppercase',
                marginBottom: 2,
              }}
            >
              {item.label}
            </Text>
            {item.loading ? (
              <Spin size="small" />
            ) : (
              <Text
                strong
                style={{
                  display: 'block',
                  fontSize: 15,
                  lineHeight: 1.25,
                  color: amountColor,
                  fontVariantNumeric: 'tabular-nums',
                  whiteSpace: 'nowrap',
                }}
              >
                {formatRp(item.saldo)}
              </Text>
            )}
          </div>
        )
      })}
    </Flex>
  )
}
