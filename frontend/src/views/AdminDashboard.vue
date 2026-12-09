<template>
  <div class="page-wrap">
    <h2 class="page-title">📊 管理驾驶舱</h2>

    <!-- 统计卡 -->
    <div class="stat-row">
      <div v-for="s in statCards" :key="s.label" class="cm-card stat-card hoverable">
        <div class="stat-icon" :style="{ background: s.bg, color: s.color }">{{ s.icon }}</div>
        <div>
          <div class="stat-num">{{ s.value }}</div>
          <div class="stat-label">{{ s.label }}</div>
        </div>
      </div>
    </div>

    <div class="chart-grid">
      <!-- 近7日人流趋势 -->
      <div class="cm-card">
        <div class="cm-card-title">👥 近 7 日食堂人流趋势</div>
        <div ref="crowdRef" class="chart"></div>
      </div>

      <!-- 活动报名 -->
      <div class="cm-card">
        <div class="cm-card-title">🎪 活动报名情况</div>
        <div ref="actRef" class="chart"></div>
      </div>

      <!-- 工单分类饼图 -->
      <div class="cm-card">
        <div class="cm-card-title">🔧 报修工单分类</div>
        <div ref="repairCatRef" class="chart"></div>
      </div>

      <!-- 工单状态环图 -->
      <div class="cm-card">
        <div class="cm-card-title">⏳ 工单状态分布</div>
        <div ref="repairStatusRef" class="chart"></div>
      </div>

      <!-- 自习使用率 -->
      <div class="cm-card">
        <div class="cm-card-title">📚 今日自习室使用率</div>
        <div ref="seatRef" class="chart"></div>
      </div>

      <!-- 菜品热度 -->
      <div class="cm-card">
        <div class="cm-card-title">🍱 菜品热度 TOP10</div>
        <div ref="dishRef" class="chart"></div>
      </div>

      <!-- 实时动态 -->
      <div class="cm-card recent-card">
        <div class="cm-card-title">⚡ 实时动态</div>
        <div v-loading="loadingRecent">
          <el-timeline v-if="recent.length">
            <el-timeline-item
              v-for="(r, i) in recent"
              :key="i"
              :timestamp="fmtTime(r.createdAt)"
              :type="recentType(r.type)"
            >
              <b>{{ recentIcon(r.type) }} {{ r.type }}</b> {{ r.text }}
            </el-timeline-item>
          </el-timeline>
          <el-empty v-else description="暂无动态" :image-size="80" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import {
  getDashboardSummary,
  getCrowdingTrend,
  getActivityStats,
  getRepairStats,
  getSeatUsage,
  getDishTop,
  getDashboardRecent
} from '../api'
import { initChart } from '../utils/chart'
import { fmtTime, REPAIR_STATUS } from '../utils'

const summary = ref({})
const recent = ref([])
const loadingRecent = ref(true)

const crowdRef = ref()
const actRef = ref()
const repairCatRef = ref()
const repairStatusRef = ref()
const seatRef = ref()
const dishRef = ref()

const charts = []

const statCards = computed(() => [
  { label: '用户总数', icon: '👥', value: summary.value.userCount ?? '-', bg: '#eff6ff', color: '#2563eb' },
  { label: '活动总数', icon: '🎪', value: summary.value.activityCount ?? '-', bg: '#fdf2f8', color: '#db2777' },
  { label: '活动报名数', icon: '📝', value: summary.value.signupCount ?? '-', bg: '#ecfdf5', color: '#059669' },
  { label: '待处理报修', icon: '🔧', value: summary.value.repairPending ?? '-', bg: '#fffbeb', color: '#d97706' },
  { label: '待回复反馈', icon: '💬', value: summary.value.feedbackPending ?? '-', bg: '#fef2f2', color: '#dc2626' },
  { label: '今日预约', icon: '🪑', value: summary.value.seatToday ?? '-', bg: '#eef2ff', color: '#4f46e5' }
])

function recentIcon(type) {
  return { 报名: '🎪', 报修: '🔧', 反馈: '💬', 预约: '🪑', 互助: '🤝' }[type] || '📌'
}

function recentType(type) {
  return { 报名: 'success', 报修: 'warning', 反馈: 'info', 预约: 'primary', 互助: 'danger' }[type] || 'info'
}

function renderCrowdTrend(data) {
  const dates = [...new Set((data || []).map((d) => d.date))].sort()
  const slots = [...new Set((data || []).map((d) => d.slot))]
  const series = slots.map((slot) => ({
    name: slot,
    type: 'line',
    smooth: true,
    symbolSize: 6,
    data: dates.map((date) => {
      const hit = (data || []).find((d) => d.date === date && d.slot === slot)
      return hit ? Number(hit.avgLevel) : null
    })
  }))
  charts.push(
    initChart(crowdRef.value, {
      tooltip: { trigger: 'axis' },
      legend: { top: 0, textStyle: { fontSize: 11 } },
      grid: { left: 40, right: 14, top: 34, bottom: 28 },
      xAxis: { type: 'category', data: dates.map((d) => d.slice(5)), axisLabel: { fontSize: 11 } },
      yAxis: { type: 'value', name: '拥挤度', min: 0, max: 5, interval: 1 },
      series
    })
  )
}

function renderActivityStats(data) {
  const list = (data || []).slice(0, 8)
  charts.push(
    initChart(actRef.value, {
      tooltip: {
        trigger: 'axis',
        formatter: (ps) => {
          const p = ps[0]
          const item = list[p.dataIndex]
          return `${item.title}<br/>已报名：<b>${p.value}</b> / ${item.capacity}（${item.rate}%）`
        }
      },
      grid: { left: 40, right: 14, top: 20, bottom: 70 },
      xAxis: {
        type: 'category',
        data: list.map((a) => a.title),
        axisLabel: { interval: 0, rotate: 30, fontSize: 10 }
      },
      yAxis: { type: 'value' },
      series: [
        {
          type: 'bar',
          data: list.map((a) => a.signedCount),
          barWidth: 22,
          itemStyle: {
            borderRadius: [6, 6, 0, 0],
            color: {
              type: 'linear',
              x: 0, y: 0, x2: 0, y2: 1,
              colorStops: [
                { offset: 0, color: '#6366f1' },
                { offset: 1, color: '#3b82f6' }
              ]
            }
          }
        }
      ]
    })
  )
}

function renderRepairStats(data) {
  const byCategory = data?.byCategory || []
  charts.push(
    initChart(repairCatRef.value, {
      tooltip: { trigger: 'item', formatter: '{b}：{c} 单（{d}%）' },
      legend: { bottom: 0, textStyle: { fontSize: 11 } },
      series: [
        {
          type: 'pie',
          radius: ['30%', '62%'],
          center: ['50%', '44%'],
          itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
          label: { fontSize: 11 },
          data: byCategory.map((c) => ({ name: c.category, value: c.count }))
        }
      ]
    })
  )

  const byStatus = data?.byStatus || []
  charts.push(
    initChart(repairStatusRef.value, {
      tooltip: { trigger: 'item', formatter: '{b}：{c} 单（{d}%）' },
      legend: { bottom: 0, textStyle: { fontSize: 11 } },
      color: ['#f59e0b', '#3b82f6', '#10b981'],
      series: [
        {
          type: 'pie',
          radius: '62%',
          center: ['50%', '44%'],
          itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
          label: { fontSize: 11 },
          data: byStatus.map((s) => ({
            name: REPAIR_STATUS[s.status] || `状态${s.status}`,
            value: s.count
          }))
        }
      ]
    })
  )
}

function renderSeatUsage(data) {
  const list = (data || []).sort((a, b) => a.usageRate - b.usageRate)
  charts.push(
    initChart(seatRef.value, {
      tooltip: { trigger: 'axis', formatter: '{b}<br/>使用率：<b>{c}%</b>' },
      grid: { left: 90, right: 30, top: 10, bottom: 24 },
      xAxis: { type: 'value', max: 100, axisLabel: { formatter: '{value}%', fontSize: 10 } },
      yAxis: { type: 'category', data: list.map((s) => s.name), axisLabel: { fontSize: 11 } },
      series: [
        {
          type: 'bar',
          data: list.map((s) => s.usageRate),
          barWidth: 14,
          label: { show: true, position: 'right', formatter: '{c}%', fontSize: 10 },
          itemStyle: {
            borderRadius: [0, 8, 8, 0],
            color: {
              type: 'linear',
              x: 0, y: 0, x2: 1, y2: 0,
              colorStops: [
                { offset: 0, color: '#3b82f6' },
                { offset: 1, color: '#8b5cf6' }
              ]
            }
          }
        }
      ]
    })
  )
}

function renderDishTop(data) {
  const list = (data || []).sort((a, b) => b.likes - a.likes).slice(0, 10)
  charts.push(
    initChart(dishRef.value, {
      tooltip: { trigger: 'axis', formatter: '{b}<br/>点赞：<b>{c}</b> · 销量：{d}' },
      grid: { left: 130, right: 40, top: 10, bottom: 24 },
      xAxis: { type: 'value', axisLabel: { fontSize: 10 } },
      yAxis: {
        type: 'category',
        inverse: true,
        data: list.map((d) => `${d.emoji || '🍽️'} ${d.name}`),
        axisLabel: { fontSize: 11 }
      },
      series: [
        {
          type: 'bar',
          data: list.map((d) => ({
            value: d.likes,
            extra: d.sales
          })),
          barWidth: 14,
          label: { show: true, position: 'right', fontSize: 10 },
          itemStyle: {
            borderRadius: [0, 8, 8, 0],
            color: {
              type: 'linear',
              x: 0, y: 0, x2: 1, y2: 0,
              colorStops: [
                { offset: 0, color: '#f59e0b' },
                { offset: 1, color: '#ef4444' }
              ]
            }
          }
        }
      ]
    })
  )
}

onMounted(async () => {
  const safe = (p) => p.catch(() => null)
  const [sum, crowd, act, repair, seat, dish, rec] = await Promise.all([
    safe(getDashboardSummary()),
    safe(getCrowdingTrend()),
    safe(getActivityStats()),
    safe(getRepairStats()),
    safe(getSeatUsage()),
    safe(getDishTop()),
    safe(getDashboardRecent())
  ])
  summary.value = sum || {}
  recent.value = rec || []
  loadingRecent.value = false
  renderCrowdTrend(crowd)
  renderActivityStats(act)
  renderRepairStats(repair)
  renderSeatUsage(seat)
  renderDishTop(dish)
})

onBeforeUnmount(() => {
  charts.forEach((c) => c.dispose())
})
</script>

<style scoped>
.stat-row {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 14px;
  margin-bottom: 16px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 12px;
}

.stat-icon {
  width: 46px;
  height: 46px;
  border-radius: 13px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  flex-shrink: 0;
}

.stat-num {
  font-size: 22px;
  font-weight: 800;
  line-height: 1.2;
}

.stat-label {
  font-size: 12px;
  color: #94a3b8;
}

.chart-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}

.chart {
  height: 300px;
}

.recent-card {
  grid-column: span 2;
}

@media (max-width: 1200px) {
  .stat-row {
    grid-template-columns: repeat(3, 1fr);
  }
  .chart-grid {
    grid-template-columns: 1fr;
  }
  .recent-card {
    grid-column: span 1;
  }
}
</style>
