import { useEffect, useRef, useState } from 'react'
import { captureDescriptor, openCamera, stopCamera, ensureFaceModels } from './faceApi'

type FaceStatus = {
  enrolled: boolean
  verifiedToday: boolean
  message?: string
}

type Props = {
  enrolled: boolean
  onSuccess: (status: FaceStatus) => void
}

async function readJson<T>(res: Response): Promise<T> {
  const body = (await res.json()) as T & { message?: string }
  if (!res.ok) {
    throw new Error(body.message ?? 'Permintaan gagal.')
  }
  return body
}

export function FaceGate({ enrolled, onSuccess }: Props) {
  const videoRef = useRef<HTMLVideoElement>(null)
  const streamRef = useRef<MediaStream | null>(null)
  const [ready, setReady] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const mode = enrolled ? 'verify' : 'enroll'

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        await ensureFaceModels()
        if (cancelled || !videoRef.current) return
        streamRef.current = await openCamera(videoRef.current)
        if (!cancelled) setReady(true)
      } catch (err) {
        if (!cancelled) {
          setError(err instanceof Error ? err.message : 'Gagal membuka kamera.')
        }
      }
    })()
    return () => {
      cancelled = true
      stopCamera(streamRef.current)
      streamRef.current = null
    }
  }, [])

  const submit = async () => {
    if (!videoRef.current) return
    setBusy(true)
    setError(null)
    try {
      const descriptor = await captureDescriptor(videoRef.current)
      const path = mode === 'enroll' ? '/api/face/enroll' : '/api/face/verify'
      const status = await readJson<FaceStatus>(
        await fetch(path, {
          method: 'POST',
          credentials: 'include',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ descriptor }),
        }),
      )
      onSuccess(status)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Verifikasi gagal. Coba lagi.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="faceGate">
      <h2>{mode === 'enroll' ? 'Daftarkan wajah' : 'Verifikasi wajah'}</h2>
      <p className="faceHint">
        {mode === 'enroll'
          ? 'Belum ada wajah terdaftar. Ambil foto wajah sekali untuk enroll.'
          : 'Verifikasi sekali per hari (WIB) untuk membuka tab dan aksi Absensi.'}
      </p>
      <div className="videoWrap">
        <video ref={videoRef} playsInline muted autoPlay className="faceVideo" />
      </div>
      {error ? <p className="formError">{error}</p> : null}
      <button type="button" disabled={!ready || busy} onClick={() => void submit()}>
        {busy ? 'Memproses…' : mode === 'enroll' ? 'Simpan wajah' : 'Verifikasi'}
      </button>
    </section>
  )
}
