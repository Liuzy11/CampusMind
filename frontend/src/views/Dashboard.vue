<template>
  <div class="page-wrap dashboard">
    <!-- 欢迎横幅 -->
    <div class="welcome-banner">
      <div class="welcome-left">
        <div class="welcome-greeting">{{ greeting() }}，{{ auth.name }} 👋</div>
        <div class="welcome-date">{{ todayText() }}</div>
        <div class="welcome-tag-row">
          <el-tag effect="dark" round class="role-tag">{{ roleName(auth.role) }}</el-tag>
          <span v-if="auth.user?.major" class="welcome-major">🎯 {{ auth.user.major }}</span>
          <span v-if="auth.user?.class_name" class="welcome-major">🏫 {{ auth.user.class_name }}</span>
        </div>
      </div>
      <div class="welcome-right">
        <div class="welcome-emoji">🏫</div>
      </div>
    </div>

    <!-- 统计小卡 -->
    <div class="stat-row">
      <div v-for="s in statCards" :key="s.label" class="cm-card stat-card hoverable">
        <div class="stat-icon" :style="{ background: s.bg }">{{ s.icon }}</div>
        <div class="stat-info">
          <div class="stat-num">{{ s.value }}</div>
          <div class="stat-label">{{ s.label }}</div>
        </div>
      </div>
    </div>

    <div class="grid-main">
      <!-- 左列 -->
      <div class="col-left">
        <!-- 今日课程 -->
        <div class="cm-card">
          <div class="cm-card-title">📅 今日课程</div>
          <div v-loading="loadingCourses">
            <template v-if="todayCourses.length">
              <div v-for="c in todayCourses" :key="c.id" class="course-item">
                <div class="course-color" :style="{ background: c.color || '#3B82F6' }"></div>
                <div class="course-info">
                  <div class="course-name">{{ c.name }}</div>
                  <div class="course-meta">
                    👨‍🏫 {{ c.teacherName || '-' }} · 📍 {{ c.classroomName || '-' }}
                  </div>
                </div>
                <el-tag size="small" effect="plain">第{{ c.startSection }}-{{ c.endSection }}节</el-tag>
              </div>
            </template>
            <el-empty v-else description="今天没有课程，好好休息吧~" :image-size="90" />
          </div>
        </div>

        <!-- 公告列表 -->
        <div class="cm-card">
          <div class="cm-card-title">📢 校园公告</div>
          <div v-loading="loadingNotices">
            <template v-if="notices.length">
              <div v-for="n in notices.slice(0, 5)" :key="n.id" class="notice-item">
                <el-tag size="small" :type="noticeTagType(n.type)">{{ n.type }}</el-tag>
                <div class="notice-body">
                  <div class="notice-title">{{ n.title }}</div>
                  <div class="notice-meta">{{ fmtTime(n.createdAt) }} · {{ n.publisherName || '管理员' }}</div>
                </div>
              </div>
            </template>
            <el-empty v-else description="暂无公告" :image-size="90" />
          </div>
        </div>

        <!-- 推荐活动轮播 -->
        <div class="cm-card">
          <div class="cm-card-title">✨ 热门活动推荐</div>
          <div v-loading="loadingActivities">
            <el-carousel v-if="hotActivities.length" height="132px" :interval="4000" indicator-position="outside">
              <el-carousel-item v-for="a in hotActivities" :key="a.id">
                <div class="hot-slide" @click="$router.push('/activities')">
                  <div class="hot-emoji">{{ a.emoji || '🎪' }}</div>
                  <div class="hot-info">
                    <div class="hot-title">{{ a.title }}</div>
                    <div class="hot-meta">📍 {{ a.location }} · 🕐 {{ fmtTime(a.startTime) }}</div>
                    <div class="hot-meta">🔥 已报名 {{ a.signedCount }} / {{ a.capacity }} 人</div>
                  </div>
                </div>
              </el-carousel-item>
            </el-carousel>
            <el-empty v-else description="暂无活动" :image-size="90" />
          </div>
        </div>
      </div>

      <!-- 右列 -->
      <div class="col-right">
        <!-- 食堂拥挤速览 -->
        <div class="cm-card">
          <div class="cm-card-title">🍽️ 食堂实时拥挤</div>
          <div v-loading="loadingCanteens">
            <template v-if="canteens.length">
              <div v-for="c in canteens" :key="c.id" class="canteen-item">
                <span class="canteen-emoji">{{ c.emoji || '🍽️' }}</span>
                <div class="canteen-info">
                  <div class="canteen-name">{{ c.name }}</div>
                  <div class="canteen-meta" v-if="c.crowdingSlot">{{ c.crowdingSlot }} · 约{{ c.crowdingPeople ?? 0 }}人</div>
                </div>
                <el-tag :type="crowdingTagType(c.crowdingLevel)" effect="dark" round size="small">
                  {{ crowdingText(c.crowdingLevel) }}
                </el-tag>
              </div>
            </template>
            <el-empty v-else description="暂无食堂数据" :image-size="90" />
          </div>
          <el-button text class="more-btn" @click="$router.push('/canteen')">去智慧食堂看看 →</el-button>
        </div>

        <!-- 快捷入口宫格 -->
        <div class="cm-card">
          <div class="cm-card-title">⚡ 快捷入口</div>
          <div class="quick-grid">
            <div
              v-for="q in quickEntries"
              :key="q.path"
              class="quick-item"
              @click="$router.push(q.path)"
            >
              <div class="quick-icon">{{ q.icon }}</div>
              <div class="quick-label">{{ q.label }}</div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../store/auth'
import {
  getMyCourses,
  getCanteens,
  getNotices,
  getActivities,
  getMyActivities,
  getMyBookings
} from '../api'
import {
  greeting,
  todayText,
  roleName,
  crowdingText,
  crowdingTagType,
  fmtTime
} from '../utils'

const router = useRouter()
const auth = useAuthStore()

const courses = ref([])
const canteens = ref([])
const notices = ref([])
const activities = ref([])
const myActivities = ref([])
const myBookings = ref([])

const loadingCourses = ref(true)
const loadingCanteens = ref(true)
const loadingNotices = ref(true)
const loadingActivities = ref(true)

const todayDow = new Date().getDay() === 0 ? 7 : new Date().getDay()
const todayStr = new Date().toISOString().slice(0, 10)

const todayCourses = computed(() =>
  courses.value
    .filter((c) => Number(c.dayOfWeek) === todayDow)
    .sort((a, b) => a.startSection - b.startSection)
)

const hotActivities = computed(() =>
  activities.value
    .filter((a) => a.status === 0)
    .sort((a, b) => b.signedCount - a.signedCount)
    .slice(0, 3)
)

const todoCount = computed(() => {
  const pendingSignups = myActivities.value.filter((a) => !a.checkedIn).length
  const todayBookings = myBookings.value.filter(
    (b) => String(b.date).slice(0, 10) === todayStr && b.status === 0
  ).length
  return pendingSignups + todayBookings
})

const busiestCanteen = computed(() =>
  canteens.value.reduce(
    (max, c) => ((c.crowdingLevel || 0) > (max?.crowdingLevel || 0) ? c : max),
    null
  )
)

const statCards = computed(() => [
  { label: '今日课程', icon: '📖', value: todayCourses.value.length, bg: '#eff6ff' },
  { label: '待办事项', icon: '✅', value: todoCount.value, bg: '#ecfdf5' },
  {
    label: '食堂当前',
    icon: '🍜',
    value: busiestCanteen.value ? crowdingText(busiestCanteen.value.crowdingLevel) : '-',
    bg: '#fffbeb'
  },
  { label: '我的活动', icon: '🎪', value: myActivities.value.length, bg: '#fdf2f8' }
])

const quickEntries = computed(() => {
  const base = [
    { path: '/schedule', icon: '📅', label: '智能课表' },
    { path: '/canteen', icon: '🍜', label: '智慧食堂' },
    { path: '/activities', icon: '🎪', label: '校园活动' },
    { path: '/study', icon: '📚', label: '自习管理' },
    { path: '/help', icon: '🤝', label: '校园互助' },
    { path: '/affairs', icon: '🛠️', label: '学生事务' },
    { path: '/assistant', icon: '🤖', label: 'AI助手' }
  ]
  base.push(
    auth.canManage
      ? { path: '/admin-dashboard', icon: '📊', label: '管理驾驶舱' }
      : { path: '/profile', icon: '👤', label: '个人中心' }
  )
  return base
})

function noticeTagType(type) {
  return { 通知: 'primary', 公告: 'warning', 活动: 'success' }[type] || 'info'
}

onMounted(async () => {
  const safe = (p) => p.catch(() => null)
  await Promise.all([
    safe(getMyCourses()).then((d) => {
      courses.value = d || []
      loadingCourses.value = false
    }),
    safe(getCanteens()).then((d) => {
      canteens.value = d || []
      loadingCanteens.value = false
    }),
    safe(getNotices()).then((d) => {
      notices.value = d || []
      loadingNotices.value = false
    }),
    safe(getActivities({})).then((d) => {
      activities.value = d || []
      loadingActivities.value = false
    }),
    safe(getMyActivities()).then((d) => {
      myActivities.value = d || []
    }),
    safe(getMyBookings()).then((d) => {
      myBookings.value = d || []
    })
  ])
})
</script>

<style scoped>
.welcome-banner {
  background: var(--cm-gradient);
  border-radius: 18px;
  padding: 26px 30px;
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 12px 30px rgba(59, 130, 246, 0.3);
  position: relative;
  overflow: hidden;
}

.welcome-banner::after {
  content: '';
  position: absolute;
  width: 260px;
  height: 260px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.08);
  right: -60px;
  top: -110px;
}

.welcome-greeting {
  font-size: 24px;
  font-weight: 800;
}

.welcome-date {
  margin-top: 8px;
  opacity: 0.9;
  font-size: 14px;
}

.welcome-tag-row {
  margin-top: 12px;
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.role-tag {
  background: rgba(255, 255, 255, 0.25);
  border: 1px solid rgba(255, 255, 255, 0.4);
}

.welcome-major {
  font-size: 13px;
  opacity: 0.95;
}

.welcome-emoji {
  font-size: 64px;
  filter: drop-shadow(0 6px 12px rgba(0, 0, 0, 0.2));
  animation: float 3s ease-in-out infinite;
}

@keyframes float {
  0%,
  100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-10px);
  }
}

.stat-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin: 18px 0;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
}

.stat-icon {
  width: 52px;
  height: 52px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 26px;
}

.stat-num {
  font-size: 22px;
  font-weight: 800;
  color: #1e293b;
  line-height: 1.2;
}

.stat-label {
  font-size: 13px;
  color: #94a3b8;
  margin-top: 2px;
}

.grid-main {
  display: grid;
  grid-template-columns: 1.6fr 1fr;
  gap: 16px;
}

.col-left,
.col-right {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.course-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border-radius: 12px;
  background: #f8fafc;
  margin-bottom: 10px;
  transition: all 0.2s;
}

.course-item:hover {
  background: #f1f5f9;
  transform: translateX(4px);
}

.course-color {
  width: 6px;
  height: 36px;
  border-radius: 4px;
  flex-shrink: 0;
}

.course-name {
  font-weight: 600;
}

.course-meta {
  font-size: 12px;
  color: #94a3b8;
  margin-top: 2px;
}

.notice-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 10px 4px;
  border-bottom: 1px dashed #f1f5f9;
}

.notice-item:last-child {
  border-bottom: none;
}

.notice-title {
  font-weight: 600;
  font-size: 14px;
}

.notice-meta {
  font-size: 12px;
  color: #94a3b8;
  margin-top: 2px;
}

.hot-slide {
  height: 100%;
  background: linear-gradient(135deg, #f0f9ff, #eef2ff);
  border-radius: 12px;
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 0 20px;
  cursor: pointer;
  transition: transform 0.2s;
}

.hot-slide:hover {
  transform: scale(1.01);
}

.hot-emoji {
  font-size: 44px;
}

.hot-title {
  font-weight: 700;
  font-size: 15px;
}

.hot-meta {
  font-size: 12px;
  color: #64748b;
  margin-top: 4px;
}

.canteen-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 4px;
  border-bottom: 1px dashed #f1f5f9;
}

.canteen-item:last-child {
  border-bottom: none;
}

.canteen-emoji {
  font-size: 26px;
}

.canteen-name {
  font-weight: 600;
}

.canteen-meta {
  font-size: 12px;
  color: #94a3b8;
}

.more-btn {
  width: 100%;
  color: #6366f1;
  font-weight: 600;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
}

.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 14px 4px;
  border-radius: 14px;
  background: #f8fafc;
  cursor: pointer;
  transition: all 0.2s;
}

.quick-item:hover {
  background: #eef2ff;
  transform: translateY(-4px);
  box-shadow: 0 8px 18px rgba(99, 102, 241, 0.18);
}

.quick-icon {
  font-size: 28px;
}

.quick-label {
  font-size: 12px;
  color: #475569;
  font-weight: 600;
}

@media (max-width: 1100px) {
  .grid-main {
    grid-template-columns: 1fr;
  }
  .stat-row {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
