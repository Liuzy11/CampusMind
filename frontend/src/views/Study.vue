<template>
  <div class="page-wrap">
    <!-- 筛选栏 -->
    <div class="cm-card filter-bar">
      <div class="filter-item">
        <span class="filter-label">🏢 教学楼</span>
        <el-select v-model="buildingId" placeholder="全部教学楼" clearable style="width: 170px" @change="loadClassrooms">
          <el-option v-for="b in buildings" :key="b.id" :label="b.name" :value="b.id" />
        </el-select>
      </div>
      <div class="filter-item">
        <span class="filter-label">📆 日期</span>
        <el-date-picker
          v-model="date"
          type="date"
          value-format="YYYY-MM-DD"
          :clearable="false"
          style="width: 160px"
          @change="loadClassrooms"
        />
      </div>
      <div class="filter-item">
        <span class="filter-label">🕐 时段</span>
        <el-radio-group v-model="timeSlot" @change="loadClassrooms">
          <el-radio-button v-for="(name, s) in SLOT_NAMES" :key="s" :value="Number(s)">
            {{ name }}
          </el-radio-button>
        </el-radio-group>
      </div>
    </div>

    <div class="grid-main">
      <!-- 教室卡片 -->
      <div class="col-left">
        <h3 class="section-title">🏫 空闲教室</h3>
        <div v-loading="loading" class="classroom-grid">
          <div v-for="c in classrooms" :key="c.id" class="cm-card room-card hoverable">
            <div class="room-head">
              <span class="room-emoji">🏫</span>
              <div class="room-name">
                <b>{{ c.buildingName }}</b>
                <span>{{ c.name }}</span>
              </div>
              <el-tag
                size="small"
                :type="c.status === 1 ? 'danger' : 'success'"
                effect="light"
                round
              >
                {{ c.status === 1 ? '维护中' : '可预约' }}
              </el-tag>
            </div>
            <div class="room-meta">
              <span>👥 容量 {{ c.capacity }}</span>
              <span v-if="c.hasAc">❄️ 有空调</span>
            </div>
            <div class="room-progress">
              <el-progress
                :percentage="occupancy(c)"
                :stroke-width="10"
                :color="progressColor(occupancy(c))"
              />
              <div class="room-count">
                <span class="occupied">已占 {{ c.occupied }}</span>
                <span class="free">空闲 {{ c.free }}</span>
              </div>
            </div>
            <el-button
              type="primary"
              round
              class="seat-btn"
              :disabled="c.status === 1 || c.free <= 0"
              @click="openSeats(c)"
            >
              🪑 选座预约
            </el-button>
          </div>
        </div>
        <el-empty v-if="!loading && !classrooms.length" description="当前筛选条件下暂无教室" />
      </div>

      <!-- 右列：我的预约 + 热门时段预测 -->
      <div class="col-right">
        <div class="cm-card">
          <div class="cm-card-title">📋 我的预约</div>
          <div v-loading="loadingMine">
            <template v-if="myBookings.length">
              <div v-for="b in myBookings" :key="b.id" class="booking-item">
                <div class="booking-info">
                  <div class="booking-title">
                    {{ b.buildingName }} · {{ b.classroomName }}
                    <el-tag
                      size="small"
                      :type="bookingTagType(b.status)"
                      effect="light"
                      round
                    >
                      {{ BOOKING_STATUS[b.status] }}
                    </el-tag>
                  </div>
                  <div class="booking-meta">
                    🕐 {{ b.date }} {{ slotName(b.timeSlot) }} · 🪑 {{ b.seatNo }}号座
                  </div>
                </div>
                <div class="booking-actions" v-if="b.status === 0">
                  <el-button size="small" type="success" round @click="doCheckin(b)">签到</el-button>
                  <el-button size="small" round @click="doCancel(b)">取消</el-button>
                </div>
              </div>
            </template>
            <el-empty v-else description="暂无预约记录" :image-size="80" />
          </div>
        </div>

        <div class="cm-card">
          <div class="cm-card-title">
            🔥 热门时段预测
            <span class="heat-legend-bar">
              <span class="heat-legend-label">空闲</span>
              <span class="heat-legend-gradient"></span>
              <span class="heat-legend-label">高峰</span>
            </span>
          </div>
          <div ref="heatRef" class="heat-chart"></div>
        </div>
      </div>
    </div>

    <!-- 选座弹窗 -->
    <el-dialog
      v-model="seatVisible"
      :title="`🪑 选座 · ${seatRoom?.buildingName || ''} ${seatRoom?.name || ''}（${date} ${slotName(timeSlot)}）`"
      width="560px"
    >
      <div v-loading="loadingSeats">
        <div class="seat-legend">
          <span><i class="dot free"></i>可选</span>
          <span><i class="dot booked"></i>已占</span>
          <span><i class="dot mine"></i>我的</span>
          <span><i class="dot picked"></i>已选</span>
        </div>
        <div class="seat-grid">
          <div
            v-for="n in seatTotal"
            :key="n"
            class="seat"
            :class="seatClass(n)"
            @click="pickSeat(n)"
          >
            {{ n }}
          </div>
        </div>
        <div class="picked-info" v-if="pickedSeat">
          已选座位：<b>{{ pickedSeat }} 号</b>
        </div>
      </div>
      <template #footer>
        <el-button @click="seatVisible = false">取消</el-button>
        <el-button type="primary" :disabled="!pickedSeat" :loading="booking" @click="submitBooking">
          确认预约
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getBuildings,
  getStudyClassrooms,
  getClassroomSeats,
  createBooking,
  getMyBookings,
  cancelBooking,
  checkinBooking,
  getSeatPrediction
} from '../api'
import { initChart } from '../utils/chart'
import { SLOT_NAMES, slotName, BOOKING_STATUS, WEEK_NAMES } from '../utils'

const buildings = ref([])
const classrooms = ref([])
const myBookings = ref([])
const buildingId = ref(null)
const date = ref(new Date().toISOString().slice(0, 10))
const timeSlot = ref(1)

const loading = ref(true)
const loadingMine = ref(false)

const seatVisible = ref(false)
const seatRoom = ref(null)
const seatTotal = ref(0)
const bookedSeats = ref([])
const mySeat = ref(null)
const pickedSeat = ref(null)
const loadingSeats = ref(false)
const booking = ref(false)

const heatRef = ref()
let heatChart = null

function occupancy(c) {
  if (!c.capacity) return 0
  return Math.round((c.occupied / c.capacity) * 100)
}

function progressColor(rate) {
  if (rate >= 80) return '#ef4444'
  if (rate >= 50) return '#f59e0b'
  return '#10b981'
}

function bookingTagType(status) {
  return status === 0 ? 'warning' : status === 1 ? 'success' : 'info'
}

async function loadClassrooms() {
  loading.value = true
  try {
    classrooms.value =
      (await getStudyClassrooms({
        date: date.value,
        timeSlot: timeSlot.value,
        buildingId: buildingId.value || undefined
      })) || []
  } finally {
    loading.value = false
  }
}

async function loadMine() {
  loadingMine.value = true
  try {
    myBookings.value = (await getMyBookings()) || []
  } finally {
    loadingMine.value = false
  }
}

async function openSeats(c) {
  seatRoom.value = c
  pickedSeat.value = null
  seatVisible.value = true
  loadingSeats.value = true
  try {
    const data = await getClassroomSeats(c.id, {
      date: date.value,
      timeSlot: timeSlot.value
    })
    seatTotal.value = data.seatTotal || c.capacity || 0
    bookedSeats.value = data.bookedSeats || []
    mySeat.value = data.mySeat
    if (mySeat.value) pickedSeat.value = mySeat.value
  } finally {
    loadingSeats.value = false
  }
}

function seatClass(n) {
  if (n === mySeat.value) return 'mine'
  if (bookedSeats.value.includes(n)) return 'booked'
  if (n === pickedSeat.value) return 'picked'
  return 'free'
}

function pickSeat(n) {
  if (bookedSeats.value.includes(n) || n === mySeat.value) return
  pickedSeat.value = n
}

async function submitBooking() {
  if (!pickedSeat.value) return
  booking.value = true
  try {
    await createBooking({
      classroomId: seatRoom.value.id,
      date: date.value,
      timeSlot: timeSlot.value,
      seatNo: pickedSeat.value
    })
    ElMessage.success('预约成功 🎉 记得按时签到哦')
    seatVisible.value = false
    loadClassrooms()
    loadMine()
  } finally {
    booking.value = false
  }
}

async function doCheckin(b) {
  try {
    await checkinBooking(b.id)
    ElMessage.success('签到成功 ✅')
    loadMine()
  } catch (e) {}
}

async function doCancel(b) {
  try {
    await cancelBooking(b.id)
    ElMessage.success('已取消预约')
    loadMine()
    loadClassrooms()
  } catch (e) {}
}

const HEAT_COLORS = ['#dbeafe', '#93c5fd', '#3b82f6', '#6366f1', '#4f46e5']

/** 按热度占比在渐变色谱中插值取色 */
function heatColor(v, max) {
  const ratio = max > 0 ? Math.max(0, Math.min(1, v / max)) : 0
  const pos = ratio * (HEAT_COLORS.length - 1)
  const i = Math.min(HEAT_COLORS.length - 2, Math.floor(pos))
  const t = pos - i
  const hex = (c) => [1, 3, 5].map((k) => parseInt(c.slice(k, k + 2), 16))
  const [a, b] = [hex(HEAT_COLORS[i]), hex(HEAT_COLORS[i + 1])]
  const mix = a.map((x, k) => Math.round(x + (b[k] - x) * t))
  return `rgb(${mix[0]},${mix[1]},${mix[2]})`
}

function renderHeat(data) {
  if (!heatRef.value) return
  const points = (data || []).map((p) => [Number(p.dayOfWeek) - 1, Number(p.timeSlot) - 1, Number(p.heat)])
  const max = Math.max(1, ...points.map((p) => p[2]))
  // 演示/截图模式（?shot=1）下关闭 tooltip，避免遮挡热力图
  const shotMode = new URLSearchParams(location.search).has('shot')
  heatChart = initChart(heatRef.value, {
    tooltip: shotMode ? { show: false } : {
      position: 'top',
      formatter: (params) => {
        const [d, s, v] = params.value
        return `${WEEK_NAMES[d]} · ${SLOT_NAMES[s + 1] || '时段' + (s + 1)}<br/>热度指数：<b>${v}</b>`
      }
    },
    grid: { left: 96, right: 24, top: 20, bottom: 40 },
    xAxis: {
      type: 'category',
      data: WEEK_NAMES,
      splitArea: { show: true },
      axisLabel: { fontSize: 11 },
      axisTick: { show: false }
    },
    yAxis: {
      type: 'category',
      data: [1, 2, 3, 4].map((s) => slotName(s)),
      splitArea: { show: true },
      axisLabel: { fontSize: 11, margin: 12 },
      axisTick: { show: false }
    },
    series: [
      {
        type: 'heatmap',
        data: points.map((p) => ({
          value: p,
          itemStyle: { color: heatColor(p[2], max) }
        })),
        label: { show: true, fontSize: 10 },
        emphasis: { itemStyle: { shadowBlur: 8, shadowColor: 'rgba(0,0,0,0.3)' } }
      }
    ]
  })
}

onMounted(async () => {
  const safe = (p) => p.catch(() => null)
  const [bs, pred] = await Promise.all([safe(getBuildings()), safe(getSeatPrediction())])
  buildings.value = bs || []
  loadClassrooms()
  loadMine()
  renderHeat(pred)
})

onBeforeUnmount(() => {
  if (heatChart) heatChart.dispose()
})
</script>

<style scoped>
.filter-bar {
  display: flex;
  align-items: center;
  gap: 28px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}

.filter-item {
  display: flex;
  align-items: center;
  gap: 10px;
}

.filter-label {
  font-weight: 600;
  color: #475569;
  white-space: nowrap;
}

.grid-main {
  display: grid;
  grid-template-columns: 1.6fr 1fr;
  gap: 16px;
  align-items: start;
}

.col-left,
.col-right {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.section-title {
  margin: 0;
  font-size: 15px;
  color: #475569;
}

.classroom-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14px;
  min-height: 100px;
}

.room-card {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.room-head {
  display: flex;
  align-items: center;
  gap: 10px;
}

.room-emoji {
  font-size: 30px;
}

.room-name {
  flex: 1;
  line-height: 1.4;
}

.room-name b {
  display: block;
  font-size: 15px;
}

.room-name span {
  font-size: 12px;
  color: #94a3b8;
}

.room-meta {
  display: flex;
  gap: 14px;
  font-size: 12px;
  color: #64748b;
}

.room-count {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  margin-top: 6px;
}

.occupied {
  color: #f59e0b;
}

.free {
  color: #10b981;
}

.seat-btn {
  width: 100%;
}

.booking-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 10px 4px;
  border-bottom: 1px dashed #f1f5f9;
}

.booking-item:last-child {
  border-bottom: none;
}

.booking-title {
  font-weight: 600;
  font-size: 14px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.booking-meta {
  font-size: 12px;
  color: #94a3b8;
  margin-top: 4px;
}

.heat-chart {
  height: 280px;
}

.heat-legend-bar {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-left: auto;
  font-size: 11px;
  font-weight: 400;
  color: #94a3b8;
}

.heat-legend-gradient {
  display: inline-block;
  width: 92px;
  height: 8px;
  border-radius: 4px;
  background: linear-gradient(90deg, #dbeafe, #93c5fd, #3b82f6, #6366f1, #4f46e5);
}

.cm-card-title {
  display: flex;
  align-items: center;
}

.seat-legend {
  display: flex;
  gap: 18px;
  margin-bottom: 14px;
  font-size: 13px;
  color: #475569;
}

.dot {
  width: 14px;
  height: 14px;
  border-radius: 4px;
  display: inline-block;
  margin-right: 6px;
  vertical-align: -2px;
}

.dot.free {
  background: #10b981;
}
.dot.booked {
  background: #cbd5e1;
}
.dot.mine {
  background: #3b82f6;
}
.dot.picked {
  background: #6366f1;
  outline: 2px solid #c7d2fe;
}

.seat-grid {
  display: grid;
  grid-template-columns: repeat(8, 1fr);
  gap: 10px;
  padding: 18px;
  background: #f8fafc;
  border-radius: 12px;
  min-height: 80px;
}

.seat {
  aspect-ratio: 1;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.15s;
  user-select: none;
}

.seat.free {
  background: #d1fae5;
  color: #047857;
}

.seat.free:hover {
  transform: scale(1.1);
  box-shadow: 0 4px 10px rgba(16, 185, 129, 0.4);
}

.seat.booked {
  background: #e2e8f0;
  color: #94a3b8;
  cursor: not-allowed;
}

.seat.mine {
  background: #bfdbfe;
  color: #1d4ed8;
  cursor: default;
}

.seat.picked {
  background: #6366f1;
  color: #fff;
  box-shadow: 0 4px 12px rgba(99, 102, 241, 0.5);
}

.picked-info {
  margin-top: 14px;
  text-align: center;
  color: #475569;
}

@media (max-width: 1100px) {
  .grid-main {
    grid-template-columns: 1fr;
  }
}
</style>
