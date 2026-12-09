<template>
  <div class="page-wrap">
    <!-- 食堂卡片横排 -->
    <div class="canteen-row">
      <div v-for="c in canteens" :key="c.id" class="cm-card canteen-card hoverable">
        <div class="canteen-top">
          <span class="canteen-emoji">{{ c.emoji || '🍽️' }}</span>
          <el-tag :type="crowdingTagType(c.crowdingLevel)" effect="dark" round size="small">
            {{ crowdingText(c.crowdingLevel) }}
          </el-tag>
        </div>
        <div class="canteen-name">{{ c.name }}</div>
        <div class="canteen-meta">📍 {{ c.location || '-' }}</div>
        <div class="canteen-meta">🕐 {{ c.openTime || '-' }}</div>
        <div class="canteen-people" v-if="c.crowdingPeople != null">
          当前约 <b>{{ c.crowdingPeople }}</b> 人（{{ c.crowdingSlot || '-' }}）
        </div>
      </div>
    </div>

    <div class="grid-main">
      <!-- 左列：菜品浏览 -->
      <div class="col-left">
        <div class="cm-card">
          <div class="cm-card-title">🍱 菜品浏览</div>
          <div class="filter-bar">
            <el-select v-model="activeCanteenId" placeholder="选择食堂" style="width: 150px" @change="loadDishes">
              <el-option v-for="c in canteens" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
            <el-select v-model="activeWindow" placeholder="全部窗口" clearable style="width: 140px" @change="applyFilter">
              <el-option v-for="w in windows" :key="w.windowId" :label="w.windowName" :value="w.windowId" />
            </el-select>
            <el-select v-model="spicyFilter" placeholder="全部口味" clearable style="width: 130px">
              <el-option label="🌶 不辣" value="0" />
              <el-option label="🌶 微辣" value="1" />
              <el-option label="🌶🌶 中辣" value="2" />
              <el-option label="🌶🌶🌶 特辣" value="3" />
            </el-select>
          </div>

          <div v-loading="loadingDishes" class="dish-grid">
            <div v-for="d in filteredDishes" :key="d.id" class="dish-card">
              <div class="dish-emoji">{{ d.emoji || '🍲' }}</div>
              <div class="dish-info">
                <div class="dish-name">{{ d.name }}</div>
                <div class="dish-desc">{{ d.description || d.windowName }}</div>
                <div class="dish-tags">
                  <el-tag v-for="t in dishTags(d)" :key="t" size="small" effect="plain">{{ t }}</el-tag>
                  <span class="dish-spicy">{{ spicyText(d.spicy) }}</span>
                </div>
                <div class="dish-bottom">
                  <span class="dish-price">¥{{ Number(d.price).toFixed(1) }}</span>
                  <span class="dish-rating">⭐ {{ d.rating ?? '-' }}</span>
                  <span class="dish-sales">已售 {{ d.sales ?? 0 }}</span>
                  <span class="dish-like" :class="{ liked: d.likedByMe }" @click="toggleLike(d)">
                    ❤️ {{ d.likes ?? 0 }}
                  </span>
                </div>
              </div>
            </div>
          </div>
          <el-empty v-if="!loadingDishes && !filteredDishes.length" description="该条件下暂无菜品" />
        </div>

        <!-- 为你推荐 -->
        <div class="cm-card">
          <div class="cm-card-title">🤖 为你推荐</div>
          <div v-loading="loadingRecommend" class="recommend-grid">
            <div v-for="r in recommends" :key="r.id" class="recommend-card">
              <span class="rec-emoji">{{ r.emoji || '🍽️' }}</span>
              <div class="rec-info">
                <div class="rec-name">
                  {{ r.name }}
                  <span class="rec-price">¥{{ Number(r.price).toFixed(1) }}</span>
                </div>
                <div class="rec-meta">
                  {{ r.canteenName }} · {{ r.windowName }} · ⭐{{ r.rating ?? '-' }} · ❤️{{ r.likes ?? 0 }}
                </div>
              </div>
              <el-tag v-if="r.reason" size="small" type="warning" effect="light" round>
                {{ r.reason }}
              </el-tag>
            </div>
            <el-empty v-if="!loadingRecommend && !recommends.length" description="暂无推荐" :image-size="80" />
          </div>
        </div>
      </div>

      <!-- 右列：拥挤度热力表 -->
      <div class="col-right">
        <div class="cm-card">
          <div class="cm-card-title">🔥 今日拥挤度热力表</div>
          <div v-loading="loadingHeat">
            <table class="heat-table">
              <thead>
                <tr>
                  <th>时段</th>
                  <th v-for="c in canteens" :key="c.id">{{ c.name }}</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="slot in allSlots" :key="slot">
                  <td class="slot-cell">{{ slot }}</td>
                  <td v-for="c in canteens" :key="c.id">
                    <div
                      v-if="heatCell(c.id, slot)"
                      class="heat-cell"
                      :style="{ background: crowdingColor(heatCell(c.id, slot).level) }"
                    >
                      <b>{{ heatCell(c.id, slot).people }}</b>
                      <span>{{ crowdingText(heatCell(c.id, slot).level) }}</span>
                    </div>
                    <div v-else class="heat-cell empty">-</div>
                  </td>
                </tr>
              </tbody>
            </table>
            <div class="heat-legend">
              <span v-for="l in 5" :key="l" class="heat-dot" :style="{ background: crowdingColor(l) }"></span>
              <span class="heat-legend-text">舒适 → 爆满</span>
            </div>
          </div>
        </div>

        <!-- 用餐小贴士 -->
        <div class="cm-card tip-card">
          <div class="cm-card-title">💡 错峰小贴士</div>
          <ul class="tip-list">
            <li>🕐 11:30 前、12:40 后食堂人流量明显减少</li>
            <li>🍱 二食堂二楼窗口排队通常更快</li>
            <li>📱 可先在「菜品浏览」收藏心仪菜品</li>
          </ul>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getCanteens,
  getCrowdingToday,
  getCanteenDishes,
  getRecommendDishes,
  likeDish
} from '../api'
import { crowdingText, crowdingTagType, crowdingColor, spicyText } from '../utils'

const canteens = ref([])
const heatData = ref([])
const recommends = ref([])
const windows = ref([])
const dishes = ref([])

const activeCanteenId = ref(null)
const activeWindow = ref(null)
const spicyFilter = ref('')

const loadingHeat = ref(true)
const loadingDishes = ref(false)
const loadingRecommend = ref(true)

const allSlots = computed(() => {
  const set = new Set()
  heatData.value.forEach((c) => c.slots?.forEach((s) => set.add(s.timeSlot)))
  return [...set].sort()
})

function heatCell(canteenId, slot) {
  const c = heatData.value.find((x) => x.canteenId === canteenId)
  return c?.slots?.find((s) => s.timeSlot === slot)
}

const filteredDishes = computed(() => {
  let list = dishes.value
  if (activeWindow.value != null) {
    list = list.filter((d) => d.windowId === activeWindow.value)
  }
  if (spicyFilter.value !== '' && spicyFilter.value != null) {
    list = list.filter((d) => Number(d.spicy) === Number(spicyFilter.value))
  }
  return list
})

function dishTags(d) {
  return (d.tags || '').split(',').filter(Boolean).slice(0, 3)
}

async function toggleLike(d) {
  try {
    const res = await likeDish(d.id)
    d.likes = res.likes
    d.likedByMe = res.likedByMe
    ElMessage.success(d.likedByMe ? '点赞成功 ❤️' : '已取消点赞')
  } catch (e) {
    /* 拦截器已提示 */
  }
}

async function loadDishes() {
  if (!activeCanteenId.value) return
  loadingDishes.value = true
  try {
    const data = (await getCanteenDishes(activeCanteenId.value)) || []
    windows.value = data.map((w) => ({ windowId: w.windowId, windowName: w.windowName }))
    dishes.value = data.flatMap((w) =>
      (w.dishes || []).map((d) => ({ ...d, windowId: w.windowId, windowName: w.windowName }))
    )
    activeWindow.value = null
  } finally {
    loadingDishes.value = false
  }
}

function applyFilter() {}

onMounted(async () => {
  const safe = (p) => p.catch(() => null)
  const [cs, heat, rec] = await Promise.all([
    safe(getCanteens()),
    safe(getCrowdingToday()),
    safe(getRecommendDishes())
  ])
  canteens.value = cs || []
  heatData.value = heat || []
  recommends.value = rec || []
  loadingHeat.value = false
  loadingRecommend.value = false
  if (canteens.value.length) {
    activeCanteenId.value = canteens.value[0].id
    loadDishes()
  }
})
</script>

<style scoped>
.canteen-row {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  margin-bottom: 16px;
}

.canteen-card {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.canteen-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.canteen-emoji {
  font-size: 34px;
}

.canteen-name {
  font-size: 17px;
  font-weight: 700;
}

.canteen-meta {
  font-size: 12px;
  color: #94a3b8;
}

.canteen-people {
  font-size: 12px;
  color: #475569;
  background: #f8fafc;
  border-radius: 8px;
  padding: 6px 8px;
}

.grid-main {
  display: grid;
  grid-template-columns: 1.7fr 1fr;
  gap: 16px;
  align-items: start;
}

.col-left,
.col-right {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.filter-bar {
  display: flex;
  gap: 10px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.dish-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14px;
  min-height: 80px;
}

.dish-card {
  display: flex;
  gap: 12px;
  background: #f8fafc;
  border-radius: 14px;
  padding: 12px;
  transition: all 0.2s;
}

.dish-card:hover {
  background: #eef2ff;
  transform: translateY(-3px);
  box-shadow: 0 8px 18px rgba(99, 102, 241, 0.15);
}

.dish-emoji {
  font-size: 40px;
  width: 60px;
  height: 60px;
  border-radius: 12px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.08);
  flex-shrink: 0;
}

.dish-info {
  flex: 1;
  min-width: 0;
}

.dish-name {
  font-weight: 700;
}

.dish-desc {
  font-size: 12px;
  color: #94a3b8;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  margin-top: 2px;
}

.dish-tags {
  margin: 6px 0;
  display: flex;
  gap: 4px;
  align-items: center;
  flex-wrap: wrap;
}

.dish-spicy {
  font-size: 12px;
}

.dish-bottom {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
}

.dish-price {
  color: #f97316;
  font-weight: 800;
  font-size: 15px;
}

.dish-rating,
.dish-sales {
  color: #94a3b8;
}

.dish-like {
  margin-left: auto;
  cursor: pointer;
  color: #94a3b8;
  transition: transform 0.15s;
  user-select: none;
}

.dish-like:hover {
  transform: scale(1.2);
}

.dish-like.liked {
  color: #ef4444;
}

.recommend-grid {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.recommend-card {
  display: flex;
  align-items: center;
  gap: 12px;
  background: #f8fafc;
  border-radius: 12px;
  padding: 10px 14px;
  transition: background 0.2s;
}

.recommend-card:hover {
  background: #eef2ff;
}

.rec-emoji {
  font-size: 26px;
}

.rec-info {
  flex: 1;
}

.rec-name {
  font-weight: 700;
}

.rec-price {
  color: #f97316;
  margin-left: 6px;
}

.rec-meta {
  font-size: 12px;
  color: #94a3b8;
  margin-top: 2px;
}

.heat-table {
  width: 100%;
  border-collapse: separate;
  border-spacing: 4px;
}

.heat-table th {
  font-size: 13px;
  color: #475569;
  padding: 6px;
}

.slot-cell {
  font-size: 12px;
  color: #64748b;
  text-align: center;
  white-space: nowrap;
}

.heat-cell {
  border-radius: 8px;
  text-align: center;
  padding: 8px 2px;
  color: #fff;
  font-size: 12px;
  line-height: 1.4;
}

.heat-cell b {
  font-size: 14px;
}

.heat-cell span {
  display: block;
  font-size: 11px;
  opacity: 0.92;
}

.heat-cell.empty {
  background: #f1f5f9;
  color: #cbd5e1;
}

.heat-legend {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 12px;
}

.heat-dot {
  width: 14px;
  height: 14px;
  border-radius: 4px;
  display: inline-block;
}

.heat-legend-text {
  font-size: 12px;
  color: #94a3b8;
  margin-left: 4px;
}

.tip-card {
  background: linear-gradient(135deg, #fffbeb, #fef3c7);
}

.tip-list {
  margin: 0;
  padding-left: 4px;
  list-style: none;
  color: #92400e;
  font-size: 13px;
  line-height: 2;
}

@media (max-width: 1100px) {
  .grid-main {
    grid-template-columns: 1fr;
  }
  .canteen-row {
    grid-template-columns: 1fr;
  }
}
</style>
