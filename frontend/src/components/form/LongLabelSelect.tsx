import { Select, Tooltip } from 'antd'
import type { SelectProps } from 'antd'
import type { BaseOptionType, DefaultOptionType } from 'antd/es/select'
import type { ReactNode } from 'react'
import styles from './LongLabelSelect.module.css'

const TOOLTIP_MAX_WIDTH = 440
const POPUP_MIN_WIDTH = 280
const POPUP_MAX_WIDTH = 480

function asPlainText(label: ReactNode): string | undefined {
  if (typeof label === 'string' || typeof label === 'number') return String(label)
  return undefined
}

function joinClass(...parts: Array<string | undefined | false | null>) {
  return parts.filter(Boolean).join(' ')
}

export type LongLabelSelectProps<
  ValueType = unknown,
  OptionType extends BaseOptionType | DefaultOptionType = DefaultOptionType,
> = SelectProps<ValueType, OptionType>

/**
 * Ant Design Select tuned for long option labels (COA kode+nama, assignee, dll):
 * - closed: single-line ellipsis + Tooltip full text
 * - open: wrapping options; popup may be wider than the trigger
 * - denser option/selected text (~80% of default Ant Design size)
 */
export function LongLabelSelect<
  ValueType = unknown,
  OptionType extends BaseOptionType | DefaultOptionType = DefaultOptionType,
>({
  className,
  popupClassName,
  classNames,
  styles: stylesProp,
  popupMatchSelectWidth = false,
  labelRender,
  optionRender,
  ...rest
}: LongLabelSelectProps<ValueType, OptionType>) {
  const popupRootStyle =
    stylesProp?.popup && typeof stylesProp.popup === 'object' && 'root' in stylesProp.popup
      ? stylesProp.popup.root
      : undefined

  return (
    <Select<ValueType, OptionType>
      {...rest}
      className={joinClass(styles.select, className)}
      popupClassName={joinClass(styles.popup, popupClassName)}
      classNames={{
        ...classNames,
        popup: {
          ...classNames?.popup,
          root: joinClass(styles.popup, classNames?.popup?.root),
        },
      }}
      styles={{
        ...stylesProp,
        popup: {
          ...stylesProp?.popup,
          root: {
            minWidth: POPUP_MIN_WIDTH,
            maxWidth: POPUP_MAX_WIDTH,
            ...(typeof popupRootStyle === 'object' && popupRootStyle != null
              ? popupRootStyle
              : {}),
          },
        },
      }}
      popupMatchSelectWidth={popupMatchSelectWidth}
      labelRender={
        labelRender ??
        ((props) => {
          const text = asPlainText(props.label)
          if (!text) return <>{props.label}</>
          return (
            <Tooltip
              title={<span style={{ whiteSpace: 'pre-wrap' }}>{text}</span>}
              styles={{ root: { maxWidth: TOOLTIP_MAX_WIDTH } }}
            >
              <span className={styles.selectedLabel}>{text}</span>
            </Tooltip>
          )
        })
      }
      optionRender={
        optionRender ??
        ((oriOption) => {
          const text = asPlainText(oriOption.label)
          return <span className={styles.optionLabel}>{text ?? oriOption.label}</span>
        })
      }
    />
  )
}
