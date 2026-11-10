import { Alert, Typography } from 'antd'

const { Title } = Typography

/** Lightweight placeholder for menus that are not implemented (or trial-locked). */
export function MenuPlaceholderPage({
  title,
  message,
}: {
  title: string
  message: string
}) {
  return (
    <div>
      <Title level={4} style={{ marginTop: 0 }}>
        {title}
      </Title>
      <Alert type="info" showIcon message={message} />
    </div>
  )
}
