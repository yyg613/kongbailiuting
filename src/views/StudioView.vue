<template>
  <section class="reading editor studio">
    <div class="reading__tools">
      <router-link class="text-link" to="/moments">← 生活碎片</router-link>
      <router-link class="text-link" to="/essays/write">写随笔 ↗</router-link>
      <button v-if="unlocked" class="text-link" :disabled="busy" @click="lock">退出作者模式</button>
    </div>
    <header class="reading__head">
      <p class="kicker">STUDIO　/　空白流汀</p>
      <h1>{{ editing ? '编辑碎片' : '创作中心' }}</h1>
    </header>
    <p v-if="!secure">请使用 HTTPS 打开创作中心。</p>
    <form v-else-if="!unlocked" class="stationery unlock" @submit.prevent="run(login)">
      <label>作者密钥<input v-model="token" type="password" required autocomplete="current-password" placeholder="仅博主可发布和管理内容"></label>
      <button class="button" :disabled="busy">进入创作中心</button>
    </form>
    <template v-else>
      <form class="stationery" @submit.prevent="run(save)">
        <fieldset :disabled="busy">
          <textarea v-model="draft.content" class="ruled" rows="4" maxlength="3000" placeholder="这一刻，想记录什么？" aria-label="碎片正文"></textarea>
          <div class="photos">
            <div v-for="(photo,i) in photos" :key="photo.src">
              <img :src="photo.src" :alt="'照片 '+(i+1)">
              <button type="button" :aria-label="'移除照片 '+(i+1)" @click="remove(i)">×</button>
            </div>
            <button v-if="photos.length < 9" type="button" class="pick" @click="picker.click()">＋ 选图<br>{{ photos.length }} / 9</button>
          </div>
          <input ref="picker" hidden type="file" multiple accept="image/jpeg,image/png,image/webp,image/avif" @change="select">
          <div class="letter__fields">
            <label>日期<input v-model="draft.date" type="date" required min="1000-01-01" max="9999-12-31"></label>
            <label>地点<input v-model.trim="draft.location" maxlength="120" placeholder="可选"></label>
          </div>
          <label>标签<input v-model.trim="draft.tags" maxlength="120" placeholder="#日常  #旅行"></label>
          <div class="letter__bottom">
            <label><input type="checkbox" v-model="draft.pinned"> 置顶这条碎片</label>
            <button v-if="editing" type="button" class="text-link" @click="reset">取消编辑</button>
            <button class="button" :disabled="!draft.content.trim() && !photos.length">{{ progress || (editing ? '保存修改' : '发布碎片') }}</button>
          </div>
        </fieldset>
      </form>
      <div class="thread__heading"><h2>已发布 · {{ posts.length }}</h2><button class="text-link" @click="refresh">刷新</button></div>
      <p v-if="loadError">{{ loadError }}</p>
      <div v-for="post in posts" :key="post.id" class="row">
        <img v-if="post.images.length" :src="post.images[0]" loading="lazy" alt="">
        <div><small>{{ post.pinned ? '置顶 · ' : '' }}{{ post.date }}</small><p>{{ post.content || post.images.length + ' 张照片' }}</p></div>
        <button :disabled="busy" @click="edit(post)">编辑</button>
        <button :disabled="busy" @click="run(() => erase(post))">删除</button>
      </div>
    </template>
    <p v-if="error" class="notice" role="alert">{{ error }}</p>
  </section>
</template>
<script setup>
import { ref, inject, onUnmounted } from 'vue'
import { api, dateOf, unlocked, lock, unlock } from '../composables/useJournal.js'
import { posts, refresh, loadError } from '../composables/useMoments.js'
import { prepareBackground as compress } from '../utils/background.js'
const secure = window.isSecureContext
const toast = inject('showToast')
const token = ref('')
const editing = ref(null)
const picker = ref(null)
const photos = ref([])
const draft = ref({})
const busy = ref(false)
const progress = ref('')
const error = ref('')
reset()
refresh()

async function run(fn) {
  if (busy.value) return
  busy.value = true
  error.value = ''
  try { await fn() }
  catch (e) { error.value = e.message; toast(e.message) }
  finally { busy.value = false; progress.value = '' }
}
async function login() {
  await unlock(token.value.trim())
  token.value = ''
}
function remove(index) {
  const [item] = photos.value.splice(index,1)
  if (item.file) URL.revokeObjectURL(item.src)
}
function reset() {
  while (photos.value.length) remove(0)
  editing.value = null
  draft.value = { content: '', date: dateOf(Date.now()).replaceAll('.', '-'), location: '', tags: '', pinned: false }
}
onUnmounted(reset)
function select(event) {
  const files = Array.from(event.target.files)
  event.target.value = ''
  run(async () => {
    if (files.length + photos.value.length > 9) throw new Error('每条最多 9 张照片。')
    for (const original of files) {
      progress.value = '压缩中…'
      const file = await compress(original)
      photos.value.push({ file, src: URL.createObjectURL(file) })
    }
  })
}
async function save() {
  const images = []
  for (const item of photos.value) {
    progress.value = '上传照片 ' + (images.length + 1) + '/' + photos.value.length
    if (!item.url) item.url = (await api('/admin/photos','POST',item.file)).url
    images.push(item.url)
  }
  progress.value = '保存中…'
  const id = editing.value
  await api('/admin/moments' + (id ? '/' + id : ''), id ? 'PUT' : 'POST', { ...draft.value, images })
  reset()
  toast(id ? '修改已保存' : '碎片已发布')
  await refresh()
}
function edit(post) {
  if ((editing.value || draft.value.content || photos.value.length) && !confirm('放弃当前编辑内容吗？')) return
  reset()
  editing.value = post.postId
  const {content, date, location, tags, pinned} = post
  draft.value = {content,date,location,tags,pinned}
  photos.value = post.images.map(url => ({ url, src: url }))
  window.scrollTo(0,0)
}
async function erase(post) {
  if (!confirm('确定删除这条碎片和所有评论？原图仍保留在存储桶中。')) return
  await api('/admin/moments/'+post.postId,'DELETE')
  if (editing.value === post.postId) reset()
  await refresh()
}
</script>
<style scoped>
fieldset { min-width: 0; border: none; padding: 0; }
input[hidden] { display:none }
input[type=checkbox] { display:inline; width:auto; accent-color:var(--sea) }
.photos { display:grid; grid-template-columns:repeat(3,1fr); gap:8px; max-width:420px; margin-top:22px }
.photos div,.pick { position:relative; aspect-ratio:1; border-radius:14px; overflow:hidden }
.pick { border:1px dashed var(--sea); color:var(--sea); background:var(--glass-panel) }
.photos div button { position:absolute; top:4px; right:4px; background:#152739bf; color:white; border-radius:50%; width:30px; height:30px }
.photos img,.row img { width:100%; height:100%; object-fit:cover }
.row { display:flex; align-items:center; gap:12px; padding:16px; margin:14px 0; background:var(--glass-panel); border-radius:18px; backdrop-filter:var(--card-blur) }
.row img { width:52px; height:52px; border-radius:10px }
.row div { flex:1; min-width:0 }
.row p { overflow:hidden; white-space:nowrap; text-overflow:ellipsis }
.row button { font-size:13px; padding:6px 0 }
</style>
