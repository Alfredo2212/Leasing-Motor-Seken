import { Space } from 'antd'
import type { StepProps } from '../scoringUi'
import { IndikatorTabel, indeksBerbobot, KeteranganSkala, SkorAspek } from './IndikatorTabel'

export function CharacterStep(props: StepProps) {
  return (
    <Space direction="vertical" size="middle" style={{ width: '100%' }}>
      <IndikatorTabel
        aspek="CHARACTER"
        kolom="TUNGGAL"
        indeks={indeksBerbobot(props.param.character, 'TUNGGAL')}
        props={props}
      />
      <KeteranganSkala />
      <SkorAspek aspek="CHARACTER" skor={props.hasil?.character.skor} />
    </Space>
  )
}
