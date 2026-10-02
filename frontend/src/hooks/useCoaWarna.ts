import { useCallback, useEffect, useState } from 'react'
import {
  DEFAULT_COA_WARNA,
  buildCoaWarnaMap,
  colorForCoaAccount,
  colorForCoaRoot,
  getCoaWarna,
} from '../api/coa'

function defaultMap(): Map<string, string> {
  return buildCoaWarnaMap(DEFAULT_COA_WARNA)
}

/**
 * Shared COA color palette (root × level). Falls back to DEFAULT_COA_WARNA
 * if the API is unavailable (e.g. menu gate).
 */
export function useCoaWarna() {
  const [warnaMap, setWarnaMap] = useState<Map<string, string>>(defaultMap)

  useEffect(() => {
    let cancelled = false
    void (async () => {
      try {
        const data = await getCoaWarna()
        if (cancelled) return
        const items = data.items?.length ? data.items : DEFAULT_COA_WARNA
        setWarnaMap(buildCoaWarnaMap(items))
      } catch {
        if (!cancelled) setWarnaMap(defaultMap())
      }
    })()
    return () => {
      cancelled = true
    }
  }, [])

  const colorFor = useCallback(
    (kode: string, level: number) => colorForCoaAccount(kode, level, warnaMap),
    [warnaMap],
  )

  const colorForRoot = useCallback(
    (rootKode: string, level = 1) => colorForCoaRoot(rootKode, level, warnaMap),
    [warnaMap],
  )

  return { warnaMap, colorFor, colorForRoot }
}
