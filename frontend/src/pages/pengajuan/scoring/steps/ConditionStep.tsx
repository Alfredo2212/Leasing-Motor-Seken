import type { StepProps } from '../scoringUi'
import { AspekPekerjaanStep } from './IndikatorTabel'

export function ConditionStep(props: StepProps) {
  return <AspekPekerjaanStep aspek="CONDITION" props={props} />
}
