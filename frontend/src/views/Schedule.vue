<template>
  <div class="page-wrap">
    <!-- 顶部信息栏 -->
    <div class="head-bar cm-card">
      <div class="head-left">
        <div class="head-date">{{ dateText }}</div>
        <div class="head-week">📆 第 {{ weekNo }} 周</div>
      </div>
      <div class="head-right">
        <el-select
          v-if="auth.isAdmin && classes.length"
          v-model="selectedClass"
          placeholder="选择班级"
          style="width: 200px"
          @change="loadCourses"
        >
          <el-option v-for="c in classes" :key="c" :label="c" :value="c" />
        </el-select>
        <el-tag v-else-if="auth.user?.class_name" effect="plain">
          🏫 {{ selectedClass }}
        </el-tag>
      </div>
    </div>

    <!-- 周课表网格 -->
    <div class="cm-card schedule-card" v-loading="loading">
      <div class="schedule-grid">
        <!-- 表头 -->
        <div class="grid-corner">节次</div>
        <div
          v-for="(d, i) in weekDays"
          :key="d.name"
          class="grid-head"
          :class="{ today: i === todayCol }"
        >
          <div class="head-name">{{ d.name }}</div>
          <div class="head-date">{{ d.date }}</div>
        </div>

        <!-- 时间列 -->
        <div v-for="s in 8" :key="'t' + s" class="grid-time">
          第{{ s }}节<br /><span>{{ sectionTime(s) }}</span>
        </div>

        <!-- 课程单元格 -->
        <div v-for="d in 7" :key="'day' + d" class="day-col">
          <div
            v-for="c in coursesOfDay(d)"
            :key="c.id"
            class="course-block"
            :style="blockStyle(c)"
          >
            <div class="cb-name">{{ c.name }}</div>
            <div class="cb-room">📍 {{ c.classroomName || '-' }}</div>
            <div class="cb-teacher">👨‍🏫 {{ c.teacherName || '-' }}</div>
          </div>
        </div>
      </div>

      <!-- 图例 -->
      <div class="legend">
        <span class="legend-label">图例：</span>
        <span v-for="c in legendCourses" :key="c.id" class="legend-item">
          <span class="legend-dot" :style="{ background: c.color || '#3B82F6' }"></span>
          {{ c.name }}
        </span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useAuthStore } from '../store/auth'
import { getMyCourses, getAllCourses } from '../api'
import { WEEK_NAMES, currentWeekNo } from '../utils'

const auth = useAuthStore()
const courses = ref([])
const classes = ref([])
const selectedClass = ref(auth.user?.class_name || '')
const loading = ref(true)

const weekNo = currentWeekNo()
const today = new Date()
const todayCol = today.getDay() === 0 ? 6 : today.getDay() - 1 // 0=周一

const SECTION_TIMES = [
  '08:00-08:45',
  '08:55-09:40',
  '10:00-10:45',
  '10:55-11:40',
  '14:00-14:45',
  '14:55-15:40',
  '16:00-16:45',
  '16:55-17:40'
]

function sectionTime(s) {
  return SECTION_TIMES[s - 1] || ''
}

// 本周 7 天 (周一 ~ 周日)
const weekDays = computed(() => {
  const monday = new Date(today)
  const diff = (today.getDay() || 7) - 1
  monday.setDate(today.getDate() - diff)
  return Array.from({ length: 7 }, (_, i) => {
    const d = new Date(monday)
    d.setDate(monday.getDate() + i)
    return {
      name: WEEK_NAMES[i],
      date: `${d.getMonth() + 1}/${d.getDate()}`
    }
  })
})

const dateText = computed(() => {
  const wd = ['日', '一', '二', '三', '四', '五', '六'][today.getDay()]
  return `${today.getFullYear()}年${today.getMonth() + 1}月${today.getDate()}日 星期${wd}`
})

function coursesOfDay(day) {
  return courses.value
    .filter((c) => Number(c.dayOfWeek) === day)
    .sort((a, b) => a.startSection - b.startSection)
}

const legendCourses = computed(() => {
  const seen = new Set()
  return courses.value.filter((c) => {
    if (seen.has(c.name)) return false
    seen.add(c.name)
    return true
  })
})

// 课程色块定位：每节 56px，块高 = 节数 * 56 + 间距
const SECTION_H = 58
const GAP = 4

function blockStyle(c) {
  const top = (Number(c.startSection) - 1) * SECTION_H + GAP / 2
  const height = (Number(c.endSection) - Number(c.startSection) + 1) * SECTION_H - GAP
  return {
    top: top + 'px',
    height: height + 'px',
    background: c.color || '#3B82F6'
  }
}

async function loadCourses() {
  loading.value = true
  try {
    if (auth.isAdmin && selectedClass.value) {
      const all = (await getAllCourses()) || []
      classes.value = [...new Set(all.map((c) => c.className).filter(Boolean))]
      courses.value = all.filter((c) => c.className === selectedClass.value)
    } else {
      courses.value = (await getMyCourses()) || []
    }
  } finally {
    loading.value = false
  }
}

onMounted(loadCourses)
</script>

<style scoped>
.head-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.head-date {
  font-size: 20px;
  font-weight: 800;
}

.head-week {
  margin-top: 4px;
  color: #6366f1;
  font-weight: 600;
}

.schedule-card {
  overflow-x: auto;
}

.schedule-grid {
  display: grid;
  grid-template-columns: 64px repeat(7, 1fr);
  grid-template-rows: 52px repeat(8, 58px);
  min-width: 900px;
  border: 1px solid #eef1f6;
  border-radius: 12px;
  overflow: hidden;
}

.grid-corner,
.grid-head,
.grid-time {
  border-right: 1px solid #eef1f6;
  border-bottom: 1px solid #eef1f6;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.grid-corner {
  background: #f8fafc;
  font-size: 12px;
  color: #94a3b8;
  font-weight: 600;
}

.grid-head {
  background: #f8fafc;
}

.grid-head.today {
  background: #eef2ff;
}

.grid-head.today .head-name {
  color: #4f46e5;
}

.head-name {
  font-weight: 700;
  font-size: 14px;
}

.head-date {
  font-size: 12px;
  color: #94a3b8;
}

.grid-time {
  background: #f8fafc;
  font-size: 12px;
  color: #64748b;
  line-height: 1.5;
}

.grid-time span {
  color: #94a3b8;
  font-size: 11px;
}

.day-col {
  position: relative;
  border-right: 1px solid #eef1f6;
  border-bottom: 1px solid #eef1f6;
}

.day-col:nth-child(8n + 8) {
  border-right: none;
}

.course-block {
  position: absolute;
  left: 4px;
  right: 4px;
  border-radius: 10px;
  color: #fff;
  padding: 6px 8px;
  overflow: hidden;
  cursor: pointer;
  box-shadow: 0 4px 10px rgba(15, 23, 42, 0.15);
  transition: transform 0.2s, box-shadow 0.2s;
  z-index: 1;
}

.course-block:hover {
  transform: scale(1.03);
  box-shadow: 0 8px 18px rgba(15, 23, 42, 0.25);
  z-index: 2;
}

.cb-name {
  font-weight: 700;
  font-size: 13px;
  line-height: 1.3;
}

.cb-room,
.cb-teacher {
  font-size: 11px;
  opacity: 0.9;
  margin-top: 2px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.legend {
  margin-top: 16px;
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
}

.legend-label {
  color: #64748b;
  font-size: 13px;
}

.legend-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #475569;
}

.legend-dot {
  width: 10px;
  height: 10px;
  border-radius: 3px;
  display: inline-block;
}
</style>
