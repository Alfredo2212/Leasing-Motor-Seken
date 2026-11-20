import * as faceapi from 'face-api.js'

let modelsReady: Promise<void> | null = null

/** Muat model dari /models (self-host). Lihat scripts/download-face-models.mjs */
export function ensureFaceModels(): Promise<void> {
  if (!modelsReady) {
    modelsReady = Promise.all([
      faceapi.nets.tinyFaceDetector.loadFromUri('/models'),
      faceapi.nets.faceLandmark68Net.loadFromUri('/models'),
      faceapi.nets.faceRecognitionNet.loadFromUri('/models'),
    ]).then(() => undefined)
  }
  return modelsReady
}

export async function captureDescriptor(video: HTMLVideoElement): Promise<number[]> {
  await ensureFaceModels()
  const detection = await faceapi
    .detectSingleFace(video, new faceapi.TinyFaceDetectorOptions({ inputSize: 224, scoreThreshold: 0.4 }))
    .withFaceLandmarks()
    .withFaceDescriptor()
  if (!detection) {
    throw new Error('Wajah tidak terdeteksi. Pastikan wajah jelas di kamera.')
  }
  return Array.from(detection.descriptor)
}

export async function openCamera(video: HTMLVideoElement): Promise<MediaStream> {
  if (!window.isSecureContext && location.hostname !== 'localhost' && location.hostname !== '127.0.0.1') {
    throw new Error(
      'Kamera membutuhkan HTTPS (atau localhost). Deploy Edge di HTTPS / Cloudflare.',
    )
  }
  const stream = await navigator.mediaDevices.getUserMedia({
    video: { facingMode: 'user', width: { ideal: 640 }, height: { ideal: 480 } },
    audio: false,
  })
  video.srcObject = stream
  await video.play()
  return stream
}

export function stopCamera(stream: MediaStream | null) {
  stream?.getTracks().forEach((t) => t.stop())
}
