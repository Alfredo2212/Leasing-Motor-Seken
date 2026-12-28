import type { StepProps } from '../scoringUi'
import { AspekPekerjaanStep } from './IndikatorTabel'

export function CapitalStep(props: StepProps) {
  return <AspekPekerjaanStep aspek="CAPITAL" props={props} />
}
