<template>
  <div class="desk">
    <div class="desk__screen">
      <img :src="photo" width="960" height="540" loading="lazy" alt="空白流汀的电脑桌面，壁纸两侧排列着游戏和创作软件">
      <button v-for="spot in spots" :key="spot.name" class="desk__pin" :style="{ left: spot.x + '%', top: spot.y + '%' }"
        :aria-label="spot.name" :aria-pressed="spot === selected" @click="select(spot)"><span aria-hidden="true">＋</span></button>
    </div>
    <div class="desk__notes">
      <h3>桌面寻物</h3>
      <p>2026 年 10 月 13 日的桌面截图。点亮三个图标，看看它们藏在哪里。</p>
      <div class="desk__choices">
        <button v-for="spot in spots" :key="spot.name" :aria-pressed="spot === selected" @click="select(spot)">
          <span v-if="found.has(spot.name)" aria-hidden="true">✓ </span>{{ spot.name }}
        </button>
      </div>
      <p role="status"><strong>{{ found.size }} / {{ spots.length }}</strong>　{{ selected?.note || '选一个图标开始。' }}</p>
    </div>
  </div>
</template>
<script setup>
import { ref } from 'vue'
const photo = import.meta.env.BASE_URL + 'images/desk.webp'
const spots = [
  { name: 'Steam', x: 20.1, y: 72.5, note: '在左下角，蓝底白色连杆就藏在一排游戏图标中。' },
  { name: 'VS Code', x: 87.4, y: 60.6, note: '在右侧靠下，那枚蓝色的折带就是代码编辑器。' },
  { name: 'Photoshop', x: 96.5, y: 38, note: '在右边缘。沿着这枚蓝色 Ps 往下看，还能找到紫色的 Pr。' }
]
const selected = ref(null)
const found = ref(new Set())
function select(spot) {
  selected.value = spot
  found.value.add(spot.name)
}
</script>
<style scoped>
.desk { background: var(--color-surface); border: 1px solid var(--color-border); border-radius: 10px; overflow: hidden; }
.desk__screen { position: relative; background: #202027; }
.desk__screen img { width: 100%; height: auto; }
.desk__pin { position: absolute; transform: translate(-50%, -50%); width: 36px; height: 36px; display: grid; place-items: center; padding: 0; border: 2px solid white; border-radius: 50%; background: #35232dc9; color: white; font-size: 20px; box-shadow: 0 0 0 3px #0006; }
.desk__pin[aria-pressed=true] { background: #943957; }
.desk__notes { padding: 20px; }
.desk__notes h3 { font: 500 25px var(--font-display); }
.desk__notes p { margin-top: 8px; font-size: 14px; color: var(--color-text-secondary); }
.desk__choices { display: flex; flex-wrap: wrap; gap: 8px; margin: 12px 0; }
.desk__choices button { padding: 7px 12px; border-radius: 5px; border: 1px solid var(--color-border); }
.desk__choices button[aria-pressed=true] { color: var(--color-primary); background: var(--color-soft); }
@media (max-width: 680px) { .desk__pin { width: 26px; height: 26px; font-size: 15px; } }
</style>
