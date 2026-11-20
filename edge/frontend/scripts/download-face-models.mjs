/**
 * Unduh model face-api.js ke public/models (self-host).
 * Jalankan: node scripts/download-face-models.mjs
 */
import { createWriteStream, existsSync, mkdirSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { pipeline } from 'node:stream/promises'

const __dirname = dirname(fileURLToPath(import.meta.url))
const outDir = join(__dirname, '..', 'public', 'models')
const base =
  'https://cdn.jsdelivr.net/gh/justadudewhohacks/face-api.js@0.22.2/weights'

const files = [
  'tiny_face_detector_model-weights_manifest.json',
  'tiny_face_detector_model-shard1',
  'face_landmark_68_model-weights_manifest.json',
  'face_landmark_68_model-shard1',
  'face_recognition_model-weights_manifest.json',
  'face_recognition_model-shard1',
  'face_recognition_model-shard2',
]

mkdirSync(outDir, { recursive: true })

for (const name of files) {
  const dest = join(outDir, name)
  if (existsSync(dest)) {
    console.log('skip', name)
    continue
  }
  const url = `${base}/${name}`
  console.log('download', name)
  const res = await fetch(url)
  if (!res.ok || !res.body) {
    throw new Error(`Gagal unduh ${name}: HTTP ${res.status}`)
  }
  await pipeline(res.body, createWriteStream(dest))
}

console.log('Model face-api siap di public/models')
