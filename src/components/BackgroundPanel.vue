<template>
  <div class="wallpaper" aria-hidden="true" :style="wallpaperStyle"></div>
  <Teleport to="body">
    <dialog ref="panel" class="background-panel" aria-labelledby="background-title"
      @close="cancel" @click.self="dismiss" @cancel="busy && $event.preventDefault()">
      <div class="settings">
        <header>
          <h2 id="background-title">更换背景</h2>
          <button class="close" :disabled="busy" aria-label="关闭背景设置" @click="panel.close()">×</button>
        </header>
        <div class="preview" :style="wallpaperStyle">
          <button :disabled="busy" @click="picker.click()">选择图片</button>
          <input ref="picker" type="file" hidden accept="image/jpeg,image/png,image/webp,image/avif" @change="choose">
        </div>
        <p>更换内页背景，保留首页封面与页头插画。</p>
        <label>模糊<input v-model.number="draft.blur" :disabled="busy" type="range" min="0" max="20"><output>{{ draft.blur }} px</output></label>
        <label>亮度<input v-model.number="draft.brightness" :disabled="busy" type="range" min="50" max="145"><output>{{ draft.brightness }}%</output></label>
        <div class="row">
          <button class="text-link" :disabled="busy" @click="reset">{{ site.image ? '跟随全站' : '恢复默认' }}</button>
          <button class="button" :disabled="busy" @click="saveLocal">保存到本机</button>
        </div>
        <details v-if="!staticMirror" ref="authorPanel">
          <summary>博主 · 全站背景</summary>
          <p v-if="!secure">请使用 HTTPS 访问后再设置全站背景。</p>
          <form v-else-if="!unlocked" @submit.prevent="login">
            <input v-model="token" type="password" required autocomplete="current-password" aria-label="作者密钥" placeholder="输入作者密钥">
            <button class="button" :disabled="busy">解锁</button>
          </form>
          <template v-else>
            <p>全站背景对所有访客公开。已有本机设置的访客仍使用自己的图片。</p>
            <div class="row">
              <button class="text-link" :disabled="busy" @click="publish(true)">恢复全站默认</button>
              <button class="button" :disabled="busy" @click="publish(false)">设为全站背景</button>
            </div>
            <button class="text-link" :disabled="busy" @click="lock">退出作者模式</button>
          </template>
        </details>
        <p v-if="error" class="notice" role="alert">{{ error }}</p>
      </div>
    </dialog>
  </Teleport>
</template>

<script setup>
import { computed, inject, onMounted, ref, shallowRef, watch } from 'vue'
import { api, staticMirror, unlock, unlocked, lock } from '../composables/useJournal.js'
import { deviceBackground, prepareBackground } from '../utils/background.js'

const defaults = { image: null, blur: 2, brightness: 100 }
const builtin = import.meta.env.BASE_URL + 'images/sea-glass.webp'
const site = shallowRef(defaults)
const personal = shallowRef(null)
const draft = ref({ ...defaults })
const editing = ref(false)
const choice = computed(() => editing.value ? draft.value : personal.value || site.value)
const source = ref(builtin)
const panel = ref(null)
const picker = ref(null)
const authorPanel = ref(null)
const token = ref('')
const secure = window.isSecureContext
const busy = ref(false)
const error = ref('')
const toast = inject('showToast')
const wallpaperStyle = computed(() => ({
  '--wallpaper': 'url("' + source.value + '")',
  '--softness': choice.value.blur + 'px',
  '--brightness': choice.value.brightness + '%'
}))

watch(() => choice.value.image, (image, _, cleanup) => {
  const url = image ? URL.createObjectURL(image) : builtin
  source.value = url
  if (image) cleanup(() => URL.revokeObjectURL(url))
})

onMounted(async () => {
  // A local preference remains usable when the site service is unavailable.
  personal.value = await deviceBackground().catch(() => null)
  if (staticMirror) return
  try {
    const res = await api('/background')
    if (res) site.value = {
      image: await res.blob(),
      blur: Number(res.headers.get('X-Background-Blur')),
      brightness: Number(res.headers.get('X-Background-Brightness'))
    }
  } catch { /* Retain the built-in illustration. */ }
})

function open() {
  draft.value = { ...choice.value }
  editing.value = true
  error.value = ''
  if (authorPanel.value) authorPanel.value.open = false
  panel.value.showModal()
}
defineExpose({ open })
function cancel() {
  editing.value = false
  draft.value = { ...defaults }
  token.value = ''
}
function dismiss() {
  if (!busy.value) panel.value.close()
}
function reset() {
  draft.value = { ...site.value }
  error.value = ''
}
async function run(action) {
  if (busy.value) return
  busy.value = true
  error.value = ''
  try { await action() } catch (e) { error.value = e.message }
  finally { busy.value = false }
}
function choose(event) {
  const file = event.target.files[0]
  event.target.value = ''
  if (file) run(async () => { draft.value.image = await prepareBackground(file) })
}
function saveLocal() {
  run(async () => {
    const value = { ...draft.value }
    const followsSite = Object.keys(defaults).every(k => value[k] === site.value[k])
    const next = followsSite ? null : value
    try { await deviceBackground(next) }
    catch { throw new Error('浏览器无法保存背景，请检查本机存储权限和剩余空间。') }
    personal.value = next
    panel.value.close()
    toast(followsSite ? '已跟随全站背景' : '背景已保存到本机')
  })
}
function login() {
  run(async () => {
    await unlock(token.value.trim())
    token.value = ''
  })
}
function publish(restore) {
  if (!confirm(restore ? '确定为所有访客恢复默认海岸背景吗？' : '确定公开这张图片并设为全站背景吗？')) return
  run(async () => {
    if (restore) {
      await api('/admin/background', 'DELETE')
      site.value = defaults
    } else {
      const { blur, brightness } = draft.value
      const image = draft.value.image || await prepareBackground(await (await fetch(builtin)).blob())
      await api('/admin/background?blur=' + blur + '&brightness=' + brightness, 'PUT', image)
      site.value = { image, blur, brightness }
    }
    await deviceBackground(null).catch(() => {})
    personal.value = null
    panel.value.close()
    toast(restore ? '已恢复全站默认背景' : '全站背景已更新')
  })
}
</script>

<style scoped>
.wallpaper {
  position: fixed;
  inset: 0;
  z-index: -1;
  pointer-events: none;
  overflow: hidden;
}
.wallpaper::before, .preview::before {
  content: '';
  position: absolute;
  inset: calc(-1.5 * var(--softness));
  background: var(--wallpaper) center / cover;
  filter: blur(var(--softness)) brightness(var(--brightness));
}
.wallpaper::after { position: absolute; content: ''; inset: 0; background: var(--wallpaper-veil); }
.background-panel {
  position: fixed;
  inset: var(--nav-height) max(12px, 2.2vw) auto auto;
  margin: 0;
  padding: 0;
  width: min(364px, calc(100vw - 24px));
  max-height: calc(100dvh - var(--nav-height) - 14px);
  overscroll-behavior: contain;
  border: 1px solid var(--glass-edge);
  border-radius: 24px;
  background: color-mix(in srgb, var(--paper) 88%, transparent);
  color: var(--color-text);
  box-shadow: 0 12px 60px #101c3736;
  backdrop-filter: blur(24px);
}
.background-panel::backdrop { background: #091a331a; }
.settings { padding: 14px 22px 20px; font-size: 14px; }
header, .row, label, form { display: flex; align-items: center; justify-content: space-between; gap: 14px; }
h2 { font: bold 21px var(--font-display); letter-spacing: .08em; }
.close { width: 36px; height: 36px; font-size: 24px; margin-right: -7px; }
.preview { position: relative; overflow: hidden; border-radius: 15px; height: 136px; margin: 12px 0; }
.preview button { position: absolute; bottom: 10px; right: 10px; border: 1px solid #ffffff90; background: #0a1a32a8; color: white; border-radius: 15px; font-size: 13px; padding: 5px 15px; backdrop-filter: blur(10px); }
p { color: var(--color-text-secondary); font-size: 12px; }
label, .row, details { margin-top: 16px; }
input { min-width: 0; flex: 1; accent-color: var(--sea); }
output { font: 13px Georgia, serif; width: 44px; text-align: right; }
.button { border-radius: 16px; padding: 8px 16px; min-height: 40px; }
details { border-top: 1px solid var(--rule); padding-top: 12px; }
summary { cursor: pointer; color: var(--sea); font-size: 13px; }
details[open] summary, details .row { margin-bottom: 12px; }
input[type=password] { padding: 8px; background: transparent; color: inherit; border: 0; border-bottom: 1px solid var(--rule); }
.notice { color: var(--color-primary); }
@media print { .wallpaper { display: none; } }
</style>
