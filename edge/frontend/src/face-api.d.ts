declare module 'face-api.js' {
  export const nets: {
    tinyFaceDetector: { loadFromUri: (uri: string) => Promise<void> }
    faceLandmark68Net: { loadFromUri: (uri: string) => Promise<void> }
    faceRecognitionNet: { loadFromUri: (uri: string) => Promise<void> }
  }
  export class TinyFaceDetectorOptions {
    constructor(options?: { inputSize?: number; scoreThreshold?: number })
  }
  export function detectSingleFace(
    input: HTMLVideoElement,
    options?: TinyFaceDetectorOptions,
  ): {
    withFaceLandmarks: () => {
      withFaceDescriptor: () => Promise<{ descriptor: Float32Array } | undefined>
    }
  }
}
