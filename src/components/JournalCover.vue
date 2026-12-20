<template>
  <header id="hero" class="cover" ref="cover" :style="sky"
    :class="{ 'is-dragging': drag, 'is-night': progress >= .63 }"
    aria-label="空白流汀，城市摄影封面" @pointermove="movePointer" @pointerleave="resetPointer"
    @touchstart.passive="startSwipe" @touchend.passive="swipe" @touchcancel="swipeStart = null">
    <div class="sky" aria-hidden="true"></div>
    <div class="stars" aria-hidden="true"></div>
    <button class="sun" type="button" aria-label="切换封面昼夜，可上下拖动太阳"
      :aria-pressed="progress >= .5" @pointerdown="grab" @pointerup="release"
      @pointercancel="cancelDrag" @lostpointercapture="cancelDrag"
      @click="toggleSun" @keydown.up.prevent="setTime(0)" @keydown.down.prevent="setTime(1)">
      <span class="sun__orb"></span>
      <span class="sun__cue" aria-hidden="true">
        <svg viewBox="0 0 10 28"><path d="M1 6 5 1l4 5M5 1v26m-4-5 4 5 4-5"/></svg>
        {{ drag ? (progress >= .5 ? '入夜' : '白昼') : '拖动' }}
      </span>
    </button>
    <div class="cover__copy">
      <p>KONGBAI　LIUTING</p>
      <h1 aria-label="空白流汀">
        <span v-for="(letter,i) in '空白流汀'" :key="letter" aria-hidden="true"
          :style="{ animationDelay: i * 90 + 'ms' }">{{ letter }}</span>
      </h1>
    </div>
    <div class="birds" aria-hidden="true">
      <svg v-for="(bird,i) in flock" :key="i" viewBox="0 0 48 32"
        :style="{left: bird[0]+'%', top: bird[1]+'%', width: bird[2]+'%', rotate: bird[3]+'deg', animationDelay: -i*1.8+'s'}">
        <path d="M1 3Q18 4 25 16Q32 6 47 9Q31 13 27 20L25 25L22 20Q16 10 1 3Z" fill="currentColor" />
      </svg>
    </div>
    <div ref="landscape" class="landscape">
      <Transition name="print">
        <div class="print" :key="scene.id" aria-hidden="true">
          <svg class="city" :class="'city--' + scene.id" :viewBox="scene.view" preserveAspectRatio="none">
            <defs>
              <clipPath :id="'roof-' + scene.id"><path :d="scene.roof" /></clipPath>
            </defs>
            <g :id="'photo-' + scene.id" :clip-path="'url(#roof-' + scene.id + ')'">
              <image :href="scene.src" width="100%" height="100%" preserveAspectRatio="none"/>
            </g>
          </svg>
          <div class="lens">
            <svg class="city" :class="'city--' + scene.id" :viewBox="scene.view" preserveAspectRatio="none">
              <use :href="'#photo-' + scene.id" />
            </svg>
          </div>
        </div>
      </Transition>
    </div>
    <div class="grain"></div>
    <div class="cover__caption" aria-live="polite">
      <span :key="scene.id">{{ scene.name }}</span>
      <time>{{ scene.date }}</time>
    </div>
    <router-link class="cover__scroll" to="/#moments" aria-label="向下浏览生活碎片">
      SCROLL
      <svg viewBox="0 0 20 24"><path d="M10 0v23m-7-8 7 8 7-8"/></svg>
    </router-link>
    <div class="cover__controls" role="group" aria-label="切换摄影封面">
      <span class="cover__index">0{{ index + 1 }} <span></span> <small>0{{ scenes.length }}</small></span>
      <button aria-label="上一幅封面" @click="move(-1)">
        <svg viewBox="0 0 24 24"><path d="M22 12H2m8-8-8 8 8 8"/></svg>
      </button>
      <button aria-label="下一幅封面" @click="move(1)">
        <svg viewBox="0 0 24 24"><path d="M2 12h20m-8-8 8 8-8 8"/></svg>
      </button>
    </div>
  </header>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { useTheme } from '../composables/useTheme.js'
import scenes from '../data/skyline.js'

const index = ref(0)
const scene = computed(() => scenes[index.value])
const cover = ref(null)
const landscape = ref(null)
const flock = [[6,46,12,18],[32,66,17,-8],[50,20,10,-22],[73,42,8,12],[92,4,6,-14]]
const { currentTheme } = useTheme()
const progress = ref(currentTheme.value === 'default' ? 0 : 1)
const drag = ref(null)
watch(progress, t => {
  document.documentElement.style.setProperty('--cover-ink', t >= .5 ? '#fff8e9' : '#181814')
}, { immediate: true })
onUnmounted(() => document.documentElement.style.removeProperty('--cover-ink'))
const sky = computed(() => ({ '--time': progress.value }))
watch(currentTheme, theme => setTime(theme === 'default' ? 0 : 1))

const swipeStart = ref(null)
function startSwipe(e) {
  swipeStart.value = e.target.closest('button, a') ? null : e.touches[0]
}
function swipe(e) {
  if (!swipeStart.value) return
  const dx = e.changedTouches[0].clientX - swipeStart.value.clientX
  const dy = e.changedTouches[0].clientY - swipeStart.value.clientY
  if (Math.abs(dx) > Math.max(55, Math.abs(dy) * 1.4)) move(dx > 0 ? -1 : 1)
  swipeStart.value = null
}
function move(step) {
  index.value = (index.value + step + scenes.length) % scenes.length
}
let moved = false
function grab(e) {
  if (!e.isPrimary || e.button !== 0) return
  moved = false
  drag.value = { y: e.clientY, time: progress.value, distance: cover.value.clientHeight * .24 }
  e.currentTarget.setPointerCapture(e.pointerId)
}
function movePointer(e) {
  if (!e.isPrimary) return
  if (drag.value) {
    const delta = e.clientY - drag.value.y
    if (Math.abs(delta) > 4) moved = true
    if (moved) progress.value = Math.max(0, Math.min(1, drag.value.time + delta / drag.value.distance))
  } else if (e.pointerType === 'mouse' && !reduced.matches) {
    const el = cover.value
    const rect = landscape.value.getBoundingClientRect()
    landscape.value.style.setProperty('--mx', (e.clientX - rect.left) + 'px')
    landscape.value.style.setProperty('--my', (e.clientY - rect.top) + 'px')
    el.style.setProperty('--dx', (e.clientX / el.clientWidth - .5).toFixed(3))
    el.style.setProperty('--dy', ((e.clientY + scrollY) / el.clientHeight - .5).toFixed(3))
  }
}
function resetPointer() {
  cover.value.style.setProperty('--dx', 0)
  cover.value.style.setProperty('--dy', 0)
}
function setTime(t) {
  drag.value = null
  progress.value = t
}
function release() {
  if (drag.value) setTime(Math.round(progress.value))
}
function cancelDrag() {
  if (drag.value) setTime(drag.value.time)
}
function toggleSun(e) {
  if (!moved || !e.detail) setTime(1 - progress.value)
  moved = false
}
const reduced = matchMedia('(prefers-reduced-motion: reduce)')
function onScroll() {
  if (!reduced.matches && scrollY <= innerHeight * 1.2) {
    cover.value.style.setProperty('--scroll', Math.max(0, scrollY) + 'px')
  }
}
onMounted(() => window.addEventListener('scroll', onScroll, { passive: true }))
onUnmounted(() => window.removeEventListener('scroll', onScroll))
</script>

<style scoped>
@font-face {
  font-family: Journal;
  src: url('/type/Journal.otf') format('opentype');
  font-weight: 900;
  font-display: swap;
}
.cover {
  --dx: 0;
  --dy: 0;
  --scroll: 0px;
  --motion: .85s cubic-bezier(.2,.65,.22,1);
  --disk: min(15vw, 25svh);
  --height: 88svh;
  --width: max(103vw, 146svh);
  position: relative;
  isolation: isolate;
  overflow: hidden;
  height: 100vh;
  height: 100svh;
  min-height: 420px;
  touch-action: pan-y pinch-zoom;
  color: #1a1916;
  background: #f4f1e7;
  user-select: none;
}
.cover.is-dragging { --motion: 0s; cursor: grabbing; }
.sky, .stars, .grain, .cover::after {
  position: absolute; inset: 0; pointer-events: none;
}
.sky {
  background: linear-gradient(#101722 5%, #524353 43%, #db7953 63%);
  opacity: var(--time);
  transition: opacity var(--motion);
}
.stars {
  background-image: radial-gradient(1.2px 1.2px at 20% 70%, #fff, transparent),
                    radial-gradient(1px 1px at 15% 30%, #fff, transparent),
                    radial-gradient(1px 1px at 75% 23%, #fff, transparent);
  background-size: 203px 189px, 123px 89px, 161px 197px;
  opacity: var(--time);
  transition: opacity var(--motion);
  animation: drift 18s linear infinite alternate;
}
.grain {
  background: url("data:image/svg+xml,%3Csvg viewBox='0 0 180 180' xmlns='http://www.w3.org/2000/svg' width='180' height='180'%3E%3Cfilter id='grain'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='.87' numOctaves='3' stitchTiles='stitch'/%3E%3C/filter%3E%3Cpath d='M0 0H180V180H0Z' filter='url(%23grain)' opacity='.8'/%3E%3C/svg%3E");
  opacity: .38;
  mix-blend-mode: multiply;
}
.sun {
  position: absolute;
  left: 76%;
  top: calc(26% + var(--time) * 24%);
  width: var(--disk);
  height: var(--disk);
  padding: 0;
  transform: translate(-50%, -50%);
  transition: top var(--motion);
  border-radius: 50%;
  touch-action: none;
  cursor: grab;
}
.sun:focus-visible { outline: 2px solid currentColor; outline-offset: 6px; }
.sun:active { cursor: grabbing; }
.sun__orb {
  display: block;
  height: 100%;
  border-radius: 50%;
  background: #ec4025;
  box-shadow: inset 0 -20px 60px #fbb4513d;
  animation: rise 1.25s cubic-bezier(.18,.77,.2,1) both;
  transition: scale .5s, box-shadow .5s;
}
.sun:hover .sun__orb, .sun:active .sun__orb {
  scale: 1.06;
  box-shadow: 0 0 45px #f2533459, inset 0 -28px 55px #ffb13f99;
}
.sun__cue {
  position: absolute; left: calc(100% + 15px); top: 50%;
  transform: translateY(-50%);
  display: flex; align-items: center; gap: 7px; font-size: 12px; letter-spacing: .18em;
  white-space: nowrap;
}
.sun__cue svg { width: 10px; fill: none; stroke: currentColor; animation: nudge 2.5s ease-in-out infinite; }
.cover__copy {
  pointer-events: none;
  position: absolute;
  top: 36%;
  width: 100%;
  transform: translate(calc(var(--dx) * -17px), calc(-50% + var(--dy) * -10px + var(--scroll) * .32));
  transition: transform .45s ease-out;
}
.cover__copy p {
  position: absolute; bottom: calc(100% + 2.6svh); width: 100%; text-align: center;
  font: 500 clamp(11px, .9vw, 18px)/1 Arial, sans-serif; letter-spacing: .5em; padding-left: .5em;
}
.cover h1 {
  display: flex;
  justify-content: center;
  gap: .045em;
  font: 900 min(15.5vw, 27.5svh)/1 Journal, var(--font-display);
}
.cover h1 span { animation: typeset 1.05s cubic-bezier(.16,.82,.23,1) backwards; }
.cover__copy, .birds, .sun__cue {
  color: #181814;
  transition-property: color, transform;
  transition-duration: .55s, .45s;
}
.is-night :is(.cover__copy, .birds, .sun__cue) { color: #fff8e9; }
.is-dragging :is(.cover__copy, .birds, .sun__cue) { transition: none; }
.birds {
  pointer-events: none;
  position: absolute;
  left: 7%; top: 14%; width: 17%; height: 12%;
  transform: translate(calc(var(--dx) * 47px), calc(var(--dy) * 21px + var(--scroll) * .17));
}
.birds svg { position: absolute; animation: drift 8s ease-in-out infinite alternate; }
.birds path { animation: flap 2.9s ease-in-out infinite; transform-origin: center 62%; }
.birds svg:nth-child(even) path { animation-delay: -1.3s; animation-duration: 3.7s; }
.landscape {
  pointer-events: none;
  position: absolute;
  bottom: -1.5%; left: 50%;
  width: var(--width); height: var(--height);
  transform: translate(calc(-50% + var(--dx) * 26px), calc(var(--dy) * 12px));
  transition: transform .65s ease-out;
  animation: settle 1.2s cubic-bezier(.2,.7,.2,1);
}
.print, .lens { position: absolute; inset: 0; }
.lens { display: none; }
@media (hover: hover) and (pointer: fine) and (prefers-reduced-motion: no-preference) {
  .lens {
    display: block;
    opacity: 0;
    mask-image: radial-gradient(circle min(16vw, 260px) at var(--mx, -400px) var(--my, -400px), black 10%, transparent 95%);
    transition: opacity .55s;
  }
  .lens .city { filter: none; }
  .cover:hover:not(.is-dragging, .is-night) .lens { opacity: 1; }
}
.city {
  width: 100%; height: 100%;
  position: absolute;
  bottom: 0;
  filter: grayscale(calc(1 - var(--time))) contrast(1.25) brightness(calc(1.18 - .18 * var(--time)));
  transition: filter var(--motion);
}
.city--panjin { height: 103%; bottom: -40%; }
.city--porcelain { height: 153%; width: 164%; bottom: -55%; }
.city--panjin, .city--porcelain { filter: grayscale(calc(1 - var(--time))) contrast(1.28) brightness(calc(.94 - .21 * var(--time))); }
.print-enter-active { animation: uncover .95s cubic-bezier(.77,0,.18,1) both; z-index: 1; }
.print-leave-active { animation: hold .95s linear; }
.cover::after {
  content: ''; top: 57%; z-index: 1;
  background: linear-gradient(transparent 15%, #09090726 40%, #090907a8 75%, #090907eb);
}
.cover__caption {
  position: absolute; z-index: 2; right: var(--edge); bottom: calc(var(--dock) + 65px);
  display: flex; align-items: center; gap: 14px; font: 14px var(--font-display);
  letter-spacing: .12em; color: white;
}
.cover__caption span { animation: typeset .6s ease both; }
.cover__caption time { font: 12px Georgia, serif; letter-spacing: .08em; }
.cover__controls, .cover__scroll {
  position: absolute; z-index: 2; bottom: var(--dock); display: flex; align-items: center; color: white;
}
.cover__controls { right: var(--edge); gap: 14px; height: 54px; }
.cover__index { display: flex; align-items: center; gap: 14px; font: 21px Georgia, serif; margin-right: 10px; }
.cover__index small { font-size: 15px; }
.cover__index span { width: clamp(40px,4vw,80px); height: 1px; background: #fff9; }
.cover__controls button {
  display: grid; place-items: center; border: 1px solid #fff9; border-radius: 50%;
  width: 44px; height: 44px;
}
.cover__controls button:hover { background: white; color: #141312; }
.cover__controls svg { width: 21px; stroke: currentColor; fill: none; stroke-width: 1.3; }
.cover__scroll {
  left: 50%; transform: translateX(-50%); flex-direction: column;
  gap: 9px; font: 11px Arial, sans-serif; letter-spacing: .25em; padding: 8px;
}
.cover__scroll svg { width: 20px; stroke: currentColor; fill: none; animation: nudge 2.5s ease-in-out infinite; }
.cover__scroll:hover { color: white; }
@keyframes typeset { from { opacity: 0; transform: translateY(60%) rotate(5deg); } }
@keyframes rise { from { transform: translateY(135%) scale(.65); } }
@keyframes settle { from { translate: 0 8%; } }
@keyframes uncover { from { clip-path: inset(0 100% 0 0); } to { clip-path: inset(0); } }
@keyframes hold { from, to { opacity: 1; } }
@keyframes drift { from { translate: -12px 5px; } to { translate: 18px -10px; } }
@keyframes flap { 0%, 62%, 100% { transform: scaleY(1); } 72%, 91% { transform: scaleY(-.6); } 82% { transform: scaleY(.9); } }
@keyframes nudge { 50% { translate: 0 4px; } }
@media (max-aspect-ratio: 6/5) {
  .cover { --height: 82svh; --width: 126svh; }
  .cover__copy { top: 39%; }
  .sun { --disk: 20vw; top: calc(30% + var(--time)*22%); left: 74%; }
  .birds { top: 23%; }
}
@media (max-aspect-ratio: 4/5) {
  .cover { --height: 70svh; --width: 106svh; }
  .cover__copy { top: 37%; }
  .cover h1 { display: grid; grid-template-columns: repeat(2,1em); gap: .09em .13em; font-size: min(27vw,14.8svh); }
  .cover__copy p { font-size: 10px; letter-spacing: .35em; bottom: calc(100% + 3svh); }
  .sun { --disk: 31vw; left: 71%; top: calc(25% + var(--time)*24%); }
  .sun__cue { left: calc(100% + 8px); flex-direction: column; writing-mode: vertical-rl; gap: 3px; }
  .birds { top: 15%; left: 3%; width: 21%; height: 7%; }
  .landscape { left: min(94%, calc(var(--width) * .48)); }
  .city--panjin { left: -15%; }
  .city--porcelain { left: -20%; }
}
@media (max-width: 680px) {
  .cover__caption { bottom: calc(var(--dock) + 55px); font-size: 12px; }
  .cover__caption time, .cover__index { display: none; }
  .cover__controls { gap: 9px; height: 44px; }
  .cover__controls button { width: 38px; height: 38px; }
  .cover__scroll { font-size: 9px; gap: 4px; padding: 4px; }
}
@media (max-width: 380px) { .cover__scroll { font-size: 0; } }
@media (max-height: 580px) and (orientation: landscape) {
  .cover { min-height: 350px; }
  .cover__copy p, .birds { display: none; }
  .cover__copy { top: 40%; }
  .sun { top: calc(32% + var(--time)*20%); }
  .cover__caption { display: none; }
}
</style>
