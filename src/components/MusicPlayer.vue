<template>
  <div ref="player" class="radio" :class="{ 'radio--cover': onCover }" @keydown.esc="closePanel">
    <button v-if="onCover && currentTrack" class="disc" :aria-label="isPlaying ? '暂停' : '播放'" @click="togglePlay">
      <img v-if="currentTrack.cover" :src="currentTrack.cover" :class="{ spinning: isPlaying }" alt="">
      <svg viewBox="0 0 24 24" fill="white"><path :d="isPlaying ? 'M6 4h4v16H6zM14 4h4v16h-4z' : 'M6 3v18l15-9z'"/></svg>
    </button>
    <button ref="trigger" class="radio__open" :aria-expanded="open" aria-controls="music-panel"
      :aria-label="(open ? '收起' : '展开') + '播放器 ' + (currentTrack?.title || '')" @click="open = !open">
      <span v-if="onCover" class="radio__meta">
        <strong>{{ currentTrack?.title || '添加音乐' }}</strong>
        <span>{{ currentTrack?.artist }}</span>
      </span>
      <span class="wave" :class="{ playing: isPlaying }" aria-hidden="true">
        <i v-for="(height, i) in [7, 16, 25, 12, 20, 10, 5]" :key="i" :style="{ height: height + 'px', animationDelay: -i * .21 + 's' }"></i>
      </span>
    </button>
    <div id="music-panel" v-show="open" class="music-player">
      <!-- 进度条 -->
      <input class="music-player__seek" type="range" min="0" max="100" step="0.1" :value="progress" :disabled="!duration" aria-label="播放进度" :aria-valuetext="formatTime(currentTime) + ' / ' + formatTime(duration)" @input="seekTo(Number($event.target.value))">
      <p v-if="playbackError" class="music-player__error" role="status">{{ playbackError }}</p>

      <!-- 主控制区 -->
      <div class="music-player__main">
        <!-- 歌曲信息 -->
        <div class="music-player__info">
          <button class="music-player__cover" @click="toggleExpanded" aria-label="展开或收起播放列表" :aria-expanded="isExpanded">
            <span v-if="!currentTrack?.cover">♫</span>
            <img v-else :src="currentTrack.cover" :alt="currentTrack.title">
          </button>
          <div class="music-player__meta">
            <button class="music-player__title" @click="toggleExpanded">{{ currentTrack?.title || '打开播放列表' }}</button>
            <div class="music-player__artist">{{ currentTrack?.artist }} <button v-if="currentTrack?.note" class="track-note-link" :aria-expanded="isExpanded" @click="toggleExpanded">听歌纸条</button></div>
          </div>
        </div>

        <!-- 播放控制 -->
        <div class="music-player__controls">
          <button class="music-player__btn" @click="prevTrack" aria-label="上一首" :disabled="!playlist.length">
            <svg viewBox="0 0 24 24" fill="currentColor" width="20" height="20">
              <path d="M6 6h2v12H6zm3.5 6l8.5 6V6z"/>
            </svg>
          </button>
          <button class="music-player__btn music-player__btn--play" @click="togglePlay" :disabled="!playlist.length" :aria-label="isPlaying ? '暂停' : '播放'">
            <svg v-if="!isPlaying" viewBox="0 0 24 24" fill="currentColor" width="24" height="24">
              <path d="M8 5v14l11-7z"/>
            </svg>
            <svg v-else viewBox="0 0 24 24" fill="currentColor" width="24" height="24">
              <path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/>
            </svg>
          </button>
          <button class="music-player__btn" @click="nextTrack()" aria-label="下一首" :disabled="!playlist.length">
            <svg viewBox="0 0 24 24" fill="currentColor" width="20" height="20">
              <path d="M6 18l8.5-6L6 6v12zM16 6v12h2V6h-2z"/>
            </svg>
          </button>
        </div>

        <!-- 右侧控制 -->
        <div class="music-player__right">
          <span class="music-player__time">{{ formatTime(currentTime) }} / {{ formatTime(duration) }}</span>
          <button class="music-player__btn" @click="toggleMute" :aria-label="isMuted ? '取消静音' : '静音'">
            <svg v-if="isMuted || volume === 0" viewBox="0 0 24 24" fill="currentColor" width="18" height="18">
              <path d="M16.5 12c0-1.77-1.02-3.29-2.5-4.03v2.21l2.45 2.45c.03-.2.05-.41.05-.63zm2.5 0c0 .94-.2 1.82-.54 2.64l1.51 1.51C20.63 14.91 21 13.5 21 12c0-4.28-2.99-7.86-7-8.77v2.06c2.89.86 5 3.54 5 6.71zM4.27 3L3 4.27 7.73 9H3v6h4l5 5v-6.73l4.25 4.25c-.67.52-1.42.93-2.25 1.18v2.06c1.38-.31 2.63-.95 3.69-1.81L19.73 21 21 19.73l-9-9L4.27 3zM12 4L9.91 6.09 12 8.18V4z"/>
            </svg>
            <svg v-else-if="volume < 0.5" viewBox="0 0 24 24" fill="currentColor" width="18" height="18">
              <path d="M18.5 12c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-.73 2.5-2.25 2.5-4.02zM5 9v6h4l5 5V4L9 9H5z"/>
            </svg>
            <svg v-else viewBox="0 0 24 24" fill="currentColor" width="18" height="18">
              <path d="M3 9v6h4l5 5V4L7 9H3zm13.5 3c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-.73 2.5-2.25 2.5-4.02zM14 3.23v2.06c2.89.86 5 3.54 5 6.71s-2.11 5.85-5 6.71v2.06c4.01-.91 7-4.49 7-8.77s-2.99-7.86-7-8.77z"/>
            </svg>
          </button>
          <div class="music-player__volume-wrap">
            <input
              type="range"
              class="music-player__volume"
              min="0"
              max="1"
              step="0.01"
              :value="isMuted ? 0 : volume"
              @input="handleVolumeChange"
              aria-label="音量"
            >
          </div>
          <button class="music-player__btn music-player__btn--list" @click="toggleExpanded" aria-label="播放列表" :aria-expanded="isExpanded" aria-controls="music-playlist">
            <svg viewBox="0 0 24 24" fill="currentColor" width="18" height="18">
              <path d="M15 6H3v2h12V6zm0 4H3v2h12v-2zM3 16h8v-2H3v2zM17 6v8.18c-.31-.11-.65-.18-1-.18-1.66 0-3 1.34-3 3s1.34 3 3 3 3-1.34 3-3V8h3V6h-5z"/>
            </svg>
          </button>
        </div>
      </div>

      <!-- 播放列表面板 -->
      <div v-if="isExpanded" id="music-playlist" class="music-player__playlist">
        <aside v-if="currentTrack?.note" class="track-note">
          <strong>《{{ currentTrack.title }}》的听歌纸条</strong>
          <p>{{ currentTrack.note }}</p>
          <p v-if="currentTrack.licenseVersion" class="track-credit">
            <a :href="currentTrack.source" target="_blank" rel="noopener noreferrer">{{ currentTrack.copyright || currentTrack.artist }} · 作品来源</a>
            · <a :href="'https://creativecommons.org/licenses/by/' + currentTrack.licenseVersion + '/'" target="_blank" rel="noopener noreferrer">CC BY {{ currentTrack.licenseVersion }}</a>
            · 原版录音
          </p>
        </aside>
        <div class="music-player__playlist-header">
          <h3>播放列表</h3>
          <label class="music-player__add-btn">
            <svg viewBox="0 0 24 24" fill="currentColor" width="18" height="18">
              <path d="M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z"/>
            </svg>
            添加音乐
            <input type="file" accept="audio/*" @change="handleFileAdd" class="music-player__file-input">
          </label>
        </div>
        <ul class="music-player__list">
          <li
            v-for="(track, index) in playlist"
            :key="track.id"
            class="music-player__item"
            :class="{ 'music-player__item--active': index === currentTrackIndex }"
          >
            <span class="music-player__item-index">{{ index + 1 }}</span>
            <button class="music-player__item-title" @click="playTrack(index)" :aria-label="'播放 ' + track.title">{{ track.title }}</button>
            <span class="music-player__item-artist">{{ track.artist }}</span>
            <button class="music-player__item-remove" @click.stop="removeTrack(track.id)" :aria-label="'移除 ' + track.title">
              <svg viewBox="0 0 24 24" fill="currentColor" width="14" height="14">
                <path d="M19 6.41L17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z"/>
              </svg>
            </button>
          </li>
        </ul>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, ref, watch } from 'vue'
import { useMusic } from '../composables/useMusic.js'

defineProps({ onCover: Boolean })
const player = ref(null)
const trigger = ref(null)
const open = ref(false)
function closePanel() {
  open.value = false
  trigger.value?.focus()
}
function dismiss(event) {
  if (!player.value?.contains(event.target)) open.value = false
}
onMounted(() => document.addEventListener('pointerdown', dismiss))
onUnmounted(() => document.removeEventListener('pointerdown', dismiss))

const {
  playlist,
  playbackError,
  isPlaying,
  currentTrack,
  currentTrackIndex,
  currentTime,
  duration,
  volume,
  isMuted,
  isExpanded,
  progress,
  formatTime,
  togglePlay,
  play,
  nextTrack,
  prevTrack,
  seekTo,
  setVolume,
  toggleMute,
  toggleExpanded,
  addTrackFromFile,
  removeTrack,
  loadTrack
} = useMusic()

watch(playbackError, error => { if (error) open.value = true })

function handleVolumeChange(e) {
  setVolume(parseFloat(e.target.value))
}

function playTrack(index) {
  loadTrack(index)
  play()
}

function handleFileAdd(e) {
  const file = e.target.files[0]
  if (file) {
    addTrackFromFile(file)
  }
  // 重置 input
  e.target.value = ''
}
</script>

<style scoped>
.track-note-link { padding: 0; font-size: inherit; color: var(--color-primary); text-decoration: underline; }
.track-note { padding: 14px 20px; background: var(--color-soft); color: var(--color-text); font-size: 13px; }
.track-note p { margin-top: 4px; }
.track-credit a { text-decoration: underline; text-underline-offset: 2px; }
.radio {
  position: fixed;
  z-index: 95;
  bottom: 24px;
  left: 24px;
  display: flex;
  align-items: center;
  gap: 15px;
  color: var(--color-primary);
}
.radio--cover { bottom: var(--dock); left: var(--edge); color: white; }
.disc {
  position: relative;
  display: grid;
  place-items: center;
  width: 54px;
  height: 54px;
  padding: 0;
  border-radius: 50%;
  background: repeating-radial-gradient(#121a24 0 1.5px, #252c36 2px 3px);
  box-shadow: 0 2px 12px #0c192657;
}
.disc img { position: absolute; border-radius: 50%; width: 68%; aspect-ratio: 1; object-fit: cover; opacity: .75; }
.disc svg { position: relative; width: 21px; filter: drop-shadow(0 1px 4px #0008); }
.spinning { animation: spin 12s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }
.radio__open {
  display: flex; align-items: center; gap: 20px; padding: 0;
  text-align: left;
}
.radio:not(.radio--cover) .radio__open {
  width: 46px; height: 46px; border-radius: 50%; justify-content: center;
  background: var(--glass-dock); border: 1px solid var(--glass-edge);
  box-shadow: var(--glass-shadow);
  backdrop-filter: var(--dock-blur);
}
.radio__meta { display: grid; line-height: 1.7; letter-spacing: .08em; font-size: 12px; text-shadow: 0 1px 5px #001127ab; }
.radio__meta > * { max-width: min(180px, 18vw); white-space: nowrap; text-overflow: ellipsis; overflow: hidden; }
.radio__meta strong { font-size: 14px; font-weight: 500; }
.wave { display: flex; align-items: center; gap: 3px; }
.wave i { width: 2px; background: currentColor; border-radius: 3px; }
.playing i { animation: beat .55s ease-in-out infinite alternate; }
@keyframes beat { to { transform: scaleY(.32); } }
.radio:not(.radio--cover) .wave { transform: scale(.75); }
.music-player {
  position: absolute;
  bottom: calc(100% + 15px);
  left: 0;
  width: min(450px, 88vw);
  max-height: calc(100dvh - 160px);
  overflow: auto;
  color: var(--color-text);
  background: color-mix(in srgb, var(--paper) 82%, transparent);
  backdrop-filter: var(--dock-blur);
  box-shadow: 0 8px 60px #06193240;
  border: 1px solid var(--color-border);
  border-radius: 8px;
}
.music-player__main {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px; flex-wrap: wrap;
  max-width: 1200px;
  margin: auto;
  gap: 12px;
}

.music-player__info {
  display: flex;
  align-items: center;
  gap: 12px;
  flex: 1;
  min-width: 0;
  cursor: pointer;
}

.music-player__cover {
  padding: 0;
  width: 44px;
  height: 44px;
  border-radius: 4px;
  background: linear-gradient(135deg, var(--color-sage-light), var(--color-teal-light));
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  flex-shrink: 0;
  overflow: hidden;
}

.music-player__cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.music-player__meta {
  min-width: 0;
}

.music-player__title {
  max-width: 100%; padding: 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--color-ink);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.music-player__artist {
  font-size: 12px;
  color: var(--color-ink-light);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.music-player__controls {
  display: flex;
  align-items: center;
  gap: 8px;
}

.music-player__btn {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: transparent;
  color: var(--color-ink);
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all var(--transition-fast);
}

.music-player__btn:hover {
  background: var(--color-border);
  color: var(--color-sage);
}

.music-player__btn--play {
  width: 44px;
  height: 44px;
  background: var(--color-sage);
  color: var(--color-bg);
}

.music-player__btn--play:hover {
  background: var(--color-sage-dark);
  color: var(--color-bg);
  transform: scale(1.05);
}

.music-player__right {
  width: 100%; justify-content: space-between;
  display: flex;
  align-items: center;
  gap: 12px;
}

.music-player__time {
  font-size: 12px;
  color: var(--color-ink-light);
  font-variant-numeric: tabular-nums;
}

.music-player__volume-wrap {
  flex: 1;
}

.music-player__volume {
  width: 100%;
  height: 4px;
  -webkit-appearance: none;
  appearance: none;
  background: var(--color-border);
  border-radius: 2px;

}

.music-player__volume::-webkit-slider-thumb {
  -webkit-appearance: none;
  width: 12px;
  height: 12px;
  background: var(--color-sage);
  border-radius: 50%;
  cursor: pointer;
}

.music-player__volume::-moz-range-thumb {
  width: 12px;
  height: 12px;
  background: var(--color-sage);
  border-radius: 50%;
  cursor: pointer;
  border: none;
}

.music-player__playlist {
  border-top: 1px solid var(--color-border);
}
.music-player__playlist-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid var(--color-border);
}

.music-player__playlist-header h3 {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-ink);
}

.music-player__add-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  background: var(--color-sage);
  color: var(--color-bg);
  border-radius: 6px;
  font-size: 12px;
  cursor: pointer;
  transition: all var(--transition-fast);
}

.music-player__add-btn:hover {
  background: var(--color-sage-dark);
}

.music-player__file-input {
  position: absolute;
  width: 1px;
  height: 1px;
  opacity: 0;
}
.music-player__add-btn:focus-within { outline: 3px solid var(--color-primary); outline-offset: 3px; }
.music-player__seek { display: block; width: 100%; height: 6px; margin: 4px 0 0; appearance: none; background: var(--color-border); accent-color: var(--color-primary); cursor: pointer; }
.music-player__seek::-webkit-slider-thumb { appearance: none; width: 10px; height: 10px; border-radius: 50%; background: var(--color-primary); }
.music-player__seek::-moz-range-thumb { width: 10px; height: 10px; border: 0; border-radius: 50%; background: var(--color-primary); }
.music-player__seek:disabled { opacity: .5; }
.music-player__error { font-size: 12px; padding: 4px 24px; color: var(--color-primary); }

.music-player__list {
  list-style: none;
  padding: 8px 0;
}

.music-player__item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 20px;
  cursor: pointer;
  transition: all var(--transition-fast);
}

.music-player__item:hover {
  background: var(--color-border);
}

.music-player__item--active {
  background: var(--color-soft);
}

.music-player__item-index {
  font-size: 12px;
  color: var(--color-ink-light);
  width: 24px;
  text-align: center;
}

.music-player__item--active .music-player__item-index {
  color: var(--color-sage);
}

.music-player__item-title {
  text-align: left;
  flex: 1;
  font-size: 13px;
  color: var(--color-ink);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.music-player__item--active .music-player__item-title {
  color: var(--color-sage);
  font-weight: 600;
}

.music-player__item-artist {
  font-size: 12px;
  color: var(--color-ink-light);
  width: 100px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.music-player__item-remove {
  width: 24px;
  height: 24px;
  border-radius: 4px;
  background: transparent;
  color: var(--color-ink-light);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 1;
  transition: all var(--transition-fast);
}

.music-player__item:hover .music-player__item-remove {
  opacity: 1;
}

.music-player__item-remove:hover {
  background: rgba(255, 0, 0, 0.1);
  color: #ff4444;
}

@media (max-width: 1070px) {
  .radio:not(.radio--cover) {
    inset: calc(var(--nav-height) / 2 - 22px) calc(var(--edge) + 149px) auto auto;
    z-index: 101;
    color: var(--color-text);
  }
  .radio:not(.radio--cover) .radio__open {
    width: 40px;
    height: 44px;
    background: transparent;
    backdrop-filter: none;
    box-shadow: none;
    border: none;
  }
  .radio:not(.radio--cover) .music-player {
    position: fixed;
    top: var(--nav-height);
    right: var(--edge);
    bottom: auto;
    left: auto;
  }
}
@media (max-width: 980px) {
  .radio:not(.radio--cover) { right: calc(var(--edge) + 117px); }
}
@media (max-width: 680px) {
  .radio { gap: 9px; }
  .disc { width: 44px; height: 44px; }
  .radio--cover .wave { display: none; }
  .radio__meta > * { max-width: 21vw; font-size: 11px; }
  .radio__meta strong { font-size: 12px; }
  .music-player__main { padding: 10px; gap: 6px; }
  .music-player__cover, .music-player__item-index { display: none; }
  .music-player__item-artist { width: 70px; }
  .music-player__controls { gap: 0; }
  .music-player__right { gap: 7px; }
}
</style>
