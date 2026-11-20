import { useEffect, useMemo, useRef, useState } from 'react'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'

type Point = {
  kodeCabang: string
  lat: number
  lng: number
  radiusM: number
  jamMasuk: string
  jamPulang: string
}

type TodayResponse = {
  tanggal: string
  state: string
  masukAt?: string | null
  pulangAt?: string | null
  kodeCabangMasuk?: string | null
  kodeCabangPulang?: string | null
  points: Point[]
}

type MutationResponse = {
  message: string
  data: TodayResponse
}

async function readJson<T>(res: Response): Promise<T> {
  const body = (await res.json()) as T & { message?: string }
  if (!res.ok) {
    throw new Error(body.message ?? 'Permintaan gagal.')
  }
  return body
}

function stateLabel(state: string): string {
  if (state === 'SUDAH_PULANG') return 'Sudah pulang'
  if (state === 'SUDAH_MASUK') return 'Sudah masuk, belum pulang'
  return 'Belum masuk'
}

function formatWib(iso: string | null | undefined): string {
  if (!iso) return '—'
  try {
    return new Intl.DateTimeFormat('id-ID', {
      timeZone: 'Asia/Jakarta',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
      hour12: false,
    }).format(new Date(iso))
  } catch {
    return iso
  }
}

function getPosition(): Promise<GeolocationPosition> {
  return new Promise((resolve, reject) => {
    if (!navigator.geolocation) {
      reject(new Error('Perangkat tidak mendukung GPS.'))
      return
    }
    navigator.geolocation.getCurrentPosition(resolve, (err) => {
      if (err.code === err.PERMISSION_DENIED) {
        reject(new Error('Izin lokasi ditolak. Aktifkan GPS untuk absen.'))
      } else if (err.code === err.POSITION_UNAVAILABLE) {
        reject(new Error('GPS tidak tersedia atau mati.'))
      } else {
        reject(new Error('Gagal membaca lokasi GPS.'))
      }
    }, { enableHighAccuracy: true, timeout: 15000, maximumAge: 0 })
  })
}

export function AbsensiPanel() {
  const [today, setToday] = useState<TodayResponse | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const [userPos, setUserPos] = useState<{ lat: number; lng: number } | null>(null)
  const [matchKode, setMatchKode] = useState<string | null>(null)
  const mapRef = useRef<HTMLDivElement | null>(null)
  const mapInstance = useRef<L.Map | null>(null)
  const layerRef = useRef<L.LayerGroup | null>(null)

  const load = async () => {
    const body = await readJson<TodayResponse>(
      await fetch('/api/absensi/today', { credentials: 'include' }),
    )
    setToday(body)
  }

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        await load()
        setError(null)
      } catch (err) {
        if (!cancelled) setError(err instanceof Error ? err.message : 'Gagal memuat absensi.')
      }
    })()
    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    if (!mapRef.current || mapInstance.current) return
    const map = L.map(mapRef.current, { zoomControl: true }).setView([-6.2, 106.8], 14)
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap',
      maxZoom: 19,
    }).addTo(map)
    layerRef.current = L.layerGroup().addTo(map)
    mapInstance.current = map
    return () => {
      map.remove()
      mapInstance.current = null
      layerRef.current = null
    }
  }, [])

  useEffect(() => {
    const map = mapInstance.current
    const layers = layerRef.current
    if (!map || !layers || !today) return
    layers.clearLayers()
    const bounds: L.LatLngExpression[] = []
    for (const p of today.points) {
      const isMatch = matchKode === p.kodeCabang
      const circle = L.circle([p.lat, p.lng], {
        radius: p.radiusM,
        color: isMatch ? '#0b7a3b' : '#1d4f91',
        weight: isMatch ? 3 : 1,
        fillOpacity: isMatch ? 0.25 : 0.12,
      }).bindPopup(`Cabang ${p.kodeCabang} · radius ${p.radiusM} m`)
      const marker = L.circleMarker([p.lat, p.lng], {
        radius: 7,
        color: isMatch ? '#0b7a3b' : '#1d4f91',
        fillColor: isMatch ? '#19a85a' : '#3a7bd5',
        fillOpacity: 1,
      })
      layers.addLayer(circle)
      layers.addLayer(marker)
      bounds.push([p.lat, p.lng])
    }
    if (userPos) {
      const um = L.circleMarker([userPos.lat, userPos.lng], {
        radius: 8,
        color: '#b45309',
        fillColor: '#f59e0b',
        fillOpacity: 1,
      }).bindPopup('Posisi Anda')
      layers.addLayer(um)
      bounds.push([userPos.lat, userPos.lng])
    }
    if (bounds.length > 0) {
      map.fitBounds(L.latLngBounds(bounds), { padding: [24, 24], maxZoom: 16 })
    }
  }, [today, userPos, matchKode])

  const canMasuk = today?.state === 'BELUM_MASUK'
  const canPulang = today?.state === 'SUDAH_MASUK' || today?.state === 'SUDAH_PULANG'

  const onAction = async (kind: 'masuk' | 'pulang') => {
    setBusy(true)
    setError(null)
    try {
      const pos = await getPosition()
      const lat = pos.coords.latitude
      const lng = pos.coords.longitude
      setUserPos({ lat, lng })
      const body = await readJson<MutationResponse>(
        await fetch(`/api/absensi/${kind}`, {
          method: 'POST',
          credentials: 'include',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ lat, lng }),
        }),
      )
      setToday(body.data)
      setMatchKode(
        kind === 'masuk' ? body.data.kodeCabangMasuk ?? null : body.data.kodeCabangPulang ?? null,
      )
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Absen gagal.')
    } finally {
      setBusy(false)
    }
  }

  const hint = useMemo(() => {
    if (!today) return 'Memuat…'
    if (today.points.length === 0) {
      return 'Belum ada titik kehadiran di Edge. Simpan koordinat di CORE lalu jalankan push.'
    }
    return `Tanggal ${today.tanggal} (WIB) · ${stateLabel(today.state)}`
  }, [today])

  return (
    <div className="absensiPanel">
      <strong>Absensi</strong>
      <p className="lead" style={{ marginBottom: 8 }}>
        {hint}
      </p>
      {today ? (
        <p className="hint">
          Masuk: {formatWib(today.masukAt)}
          {today.kodeCabangMasuk ? ` (${today.kodeCabangMasuk})` : ''} · Pulang:{' '}
          {formatWib(today.pulangAt)}
          {today.kodeCabangPulang ? ` (${today.kodeCabangPulang})` : ''}
        </p>
      ) : null}
      <div ref={mapRef} className="absensiMap" />
      <div className="absensiActions">
        <button type="button" disabled={!canMasuk || busy} onClick={() => void onAction('masuk')}>
          {busy && canMasuk ? 'Memproses…' : 'Absen masuk'}
        </button>
        <button type="button" disabled={!canPulang || busy} onClick={() => void onAction('pulang')}>
          {busy && canPulang ? 'Memproses…' : 'Absen pulang'}
        </button>
      </div>
      {error ? <p className="formError">{error}</p> : null}
    </div>
  )
}
