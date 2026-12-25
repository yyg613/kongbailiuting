// Store blobs outside localStorage so a photograph cannot crowd out writing drafts.
export function deviceBackground(value) {
  const read = value === undefined
  return new Promise((resolve, reject) => {
    const request = indexedDB.open('liuting-appearance', 1)
    request.onupgradeneeded = () => request.result.createObjectStore('preferences')
    request.onerror = () => reject(request.error)
    request.onsuccess = () => {
      const db = request.result
      const tx = db.transaction('preferences', read ? 'readonly' : 'readwrite')
      const store = tx.objectStore('preferences')
      const op = read ? store.get('background') : value ? store.put(value, 'background') : store.delete('background')
      tx.oncomplete = () => resolve(op.result)
      tx.onabort = () => reject(tx.error)
      db.close()
    }
  })
}

// Downscale and re-encode before saving or uploading. Do not send the original file or its EXIF.
export async function prepareBackground(file) {
  if (file.size > 20 * 1024 * 1024) throw new Error('请选择不超过 20 MB 的图片。')
  if (!['image/jpeg', 'image/webp', 'image/png', 'image/avif'].includes(file.type)) {
    throw new Error('请选择 JPG、PNG、WebP 或 AVIF 图片。')
  }
  const photo = await createImageBitmap(file).catch(() => null)
  if (!photo) throw new Error('无法读取这张图片，请换一张试试。')
  const canvas = document.createElement('canvas')
  const scale = Math.min(1, 2048 / Math.max(photo.width, photo.height))
  canvas.width = Math.max(1, Math.round(photo.width * scale))
  canvas.height = Math.max(1, Math.round(photo.height * scale))
  const ctx = canvas.getContext('2d')
  ctx.fillStyle = '#f7f5ee'
  ctx.fillRect(0, 0, canvas.width, canvas.height)
  ctx.drawImage(photo, 0, 0, canvas.width, canvas.height)
  photo.close()
  for (const quality of [.88, .75, .6, .45]) {
    const jpeg = await new Promise(resolve => canvas.toBlob(resolve, 'image/jpeg', quality))
    if (jpeg && jpeg.size <= 1024 * 1024) return jpeg
  }
  throw new Error('压缩后图片仍过大，请换一张分辨率更低的图片。')
}
