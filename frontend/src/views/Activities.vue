<template>
  <div class="page-wrap">
    <div class="top-bar">
      <div>
        <h2 class="page-title">🎪 校园活动</h2>
      </div>
      <el-button
        v-if="auth.canOrganize"
        type="primary"
        size="large"
        @click="openCreate"
      >
        ➕ 发起活动
      </el-button>
    </div>

    <el-tabs v-model="mainTab" class="main-tabs">
      <!-- 活动广场 -->
      <el-tab-pane label="🎪 活动广场" name="square">
        <el-tabs v-model="category" @tab-change="loadActivities">
          <el-tab-pane
            v-for="cat in categories"
            :key="cat.value"
            :label="cat.label"
            :name="cat.value"
          />
        </el-tabs>

        <div v-loading="loading" class="activity-grid">
          <div v-for="a in activities" :key="a.id" class="cm-card activity-card hoverable">
            <div class="act-cover">
              <span class="act-emoji">{{ a.emoji || '🎪' }}</span>
              <el-tag
                class="act-status"
                :type="a.status === 0 ? 'success' : a.status === 1 ? 'info' : 'danger'"
                effect="dark"
                round
                size="small"
              >
                {{ ACTIVITY_STATUS[a.status] }}
              </el-tag>
            </div>
            <div class="act-body">
              <div class="act-title" @click="openDetail(a)">{{ a.title }}</div>
              <div class="act-meta">📍 {{ a.location || '-' }}</div>
              <div class="act-meta">🕐 {{ fmtTime(a.startTime) }}</div>
              <div class="act-meta">⏳ 截止 {{ fmtTime(a.signupDeadline) }}</div>
              <div class="act-progress">
                <el-progress
                  :percentage="signupRate(a)"
                  :stroke-width="8"
                  :color="progressColor(signupRate(a))"
                />
                <span class="act-count">已报名 {{ a.signedCount }} / {{ a.capacity }} 人</span>
              </div>
              <div class="act-footer">
                <el-button
                  size="small"
                  round
                  :type="a.signedByMe ? 'info' : 'primary'"
                  :disabled="a.status !== 0 || a.signedByMe"
                  @click="doSignup(a)"
                >
                  {{ a.signedByMe ? '已报名 ✓' : '立即报名' }}
                </el-button>
                <el-button size="small" round @click="openDetail(a)">详情</el-button>
              </div>
            </div>
          </div>
        </div>
        <el-empty v-if="!loading && !activities.length" description="暂无活动" />
      </el-tab-pane>

      <!-- 我的活动 -->
      <el-tab-pane label="📋 我的活动" name="mine">
        <div v-loading="loadingMine" class="mine-list">
          <div v-for="a in myActivities" :key="a.id" class="cm-card mine-item">
            <span class="mine-emoji">{{ a.emoji || '🎪' }}</span>
            <div class="mine-info">
              <div class="mine-title">{{ a.title }}</div>
              <div class="mine-meta">📍 {{ a.location }} · 🕐 {{ fmtTime(a.startTime) }}</div>
              <div class="mine-meta">
                报名于 {{ fmtTime(a.signedAt) }}
                <el-tag
                  size="small"
                  :type="a.checkedIn ? 'success' : 'warning'"
                  effect="light"
                  round
                >
                  {{ a.checkedIn ? '已签到 ✓' : '未签到' }}
                </el-tag>
              </div>
            </div>
            <div class="mine-actions">
              <el-button
                v-if="!a.checkedIn && a.status === 0"
                size="small"
                type="success"
                round
                @click="openCheckin(a)"
              >
                签到
              </el-button>
              <el-button size="small" round @click="openDetail(a)">详情</el-button>
            </div>
          </div>
        </div>
        <el-empty v-if="!loadingMine && !myActivities.length" description="你还没有报名任何活动" />
      </el-tab-pane>
    </el-tabs>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" :title="detail?.title || '活动详情'" width="560px">
      <template v-if="detail">
        <div class="detail-hero">
          <span class="detail-emoji">{{ detail.emoji || '🎪' }}</span>
          <div>
            <el-tag size="small" effect="dark" round>{{ detail.category }}</el-tag>
            <div class="detail-organizer">主办：{{ detail.organizerName || '-' }}</div>
          </div>
        </div>
        <div class="detail-meta">
          <p>📍 地点：{{ detail.location || '-' }}</p>
          <p>🕐 时间：{{ fmtTime(detail.startTime) }} ~ {{ fmtTime(detail.endTime) }}</p>
          <p>⏳ 报名截止：{{ fmtTime(detail.signupDeadline) }}</p>
          <p>👥 报名：{{ detail.signedCount }} / {{ detail.capacity }} 人</p>
        </div>
        <div class="detail-desc">
          <b>活动介绍</b>
          <p>{{ detail.description || '暂无介绍' }}</p>
        </div>
        <div v-if="detail.checkinCode" class="checkin-code">
          <el-tag type="warning" effect="dark">🔑 签到码：{{ detail.checkinCode }}</el-tag>
        </div>
        <div class="detail-actions">
          <template v-if="!detail.signedByMe">
            <el-button
              type="primary"
              :disabled="detail.status !== 0"
              @click="doSignup(detail)"
            >
              立即报名
            </el-button>
          </template>
          <template v-else>
            <el-button @click="doCancel(detail)">取消报名</el-button>
            <el-input
              v-model="checkinCode"
              placeholder="输入签到码签到"
              style="width: 180px"
            />
            <el-button type="success" @click="doCheckin(detail)">签到</el-button>
          </template>
        </div>
      </template>
    </el-dialog>

    <!-- 发起活动表单 -->
    <el-dialog v-model="createVisible" title="➕ 发起活动" width="620px">
      <el-form :model="createForm" :rules="createRules" ref="createRef" label-width="90px">
        <el-form-item label="活动标题" prop="title">
          <el-input v-model="createForm.title" placeholder="例如：AI 技术前沿讲座" />
        </el-form-item>
        <el-form-item label="分类" prop="category">
          <el-select v-model="createForm.category" style="width: 100%">
            <el-option v-for="c in categories.slice(1)" :key="c.value" :label="c.label" :value="c.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="封面图标">
          <el-select v-model="createForm.emoji" style="width: 100%">
            <el-option v-for="e in emojiOptions" :key="e" :label="e" :value="e" />
          </el-select>
        </el-form-item>
        <el-form-item label="地点" prop="location">
          <el-input v-model="createForm.location" placeholder="例如：图书馆报告厅" />
        </el-form-item>
        <el-form-item label="开始时间" prop="startTime">
          <el-date-picker
            v-model="createForm.startTime"
            type="datetime"
            placeholder="选择开始时间"
            value-format="YYYY-MM-DDTHH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="结束时间" prop="endTime">
          <el-date-picker
            v-model="createForm.endTime"
            type="datetime"
            placeholder="选择结束时间"
            value-format="YYYY-MM-DDTHH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="报名截止" prop="signupDeadline">
          <el-date-picker
            v-model="createForm.signupDeadline"
            type="datetime"
            placeholder="选择截止时间"
            value-format="YYYY-MM-DDTHH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="人数上限" prop="capacity">
          <el-input-number v-model="createForm.capacity" :min="1" :max="5000" />
        </el-form-item>
        <el-form-item label="签到码">
          <el-input v-model="createForm.checkinCode" placeholder="可选，参与者签到时使用" style="width: 200px" />
        </el-form-item>
        <el-form-item label="活动介绍">
          <el-input v-model="createForm.description" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="submitCreate">发布活动</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../store/auth'
import {
  getActivities,
  getActivityDetail,
  signupActivity,
  cancelActivitySignup,
  getMyActivities,
  checkinActivity,
  createActivity
} from '../api'
import { fmtTime, ACTIVITY_STATUS } from '../utils'

const auth = useAuthStore()

const categories = [
  { label: '全部', value: '' },
  { label: '📖 学术', value: '学术' },
  { label: '🏀 文体', value: '文体' },
  { label: '💚 志愿', value: '志愿' },
  { label: '🎤 讲座', value: '讲座' },
  { label: '🏆 竞赛', value: '竞赛' }
]

const emojiOptions = ['🎪', '📖', '🏀', '💚', '🎤', '🏆', '🎨', '🎵', '🧪', '💻', '🏃', '🎬']

const mainTab = ref('square')
const category = ref('')
const activities = ref([])
const myActivities = ref([])
const loading = ref(true)
const loadingMine = ref(false)

const detailVisible = ref(false)
const detail = ref(null)
const checkinCode = ref('')

const createVisible = ref(false)
const createRef = ref()
const creating = ref(false)
const createForm = reactive({
  title: '',
  category: '讲座',
  emoji: '🎪',
  location: '',
  startTime: '',
  endTime: '',
  signupDeadline: '',
  capacity: 100,
  checkinCode: '',
  description: ''
})
const createRules = {
  title: [{ required: true, message: '请输入活动标题', trigger: 'blur' }],
  category: [{ required: true, message: '请选择分类', trigger: 'change' }],
  location: [{ required: true, message: '请输入地点', trigger: 'blur' }],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  endTime: [{ required: true, message: '请选择结束时间', trigger: 'change' }],
  signupDeadline: [{ required: true, message: '请选择报名截止时间', trigger: 'change' }],
  capacity: [{ required: true, message: '请输入人数上限', trigger: 'blur' }]
}

function signupRate(a) {
  if (!a.capacity) return 0
  return Math.min(100, Math.round((a.signedCount / a.capacity) * 100))
}

function progressColor(rate) {
  if (rate >= 100) return '#ef4444'
  if (rate >= 70) return '#f59e0b'
  return '#10b981'
}

async function loadActivities() {
  loading.value = true
  try {
    activities.value =
      (await getActivities({ category: category.value || undefined })) || []
  } finally {
    loading.value = false
  }
}

async function loadMine() {
  loadingMine.value = true
  try {
    myActivities.value = (await getMyActivities()) || []
  } finally {
    loadingMine.value = false
  }
}

async function openDetail(a) {
  try {
    detail.value = await getActivityDetail(a.id)
    detailVisible.value = true
    checkinCode.value = ''
  } catch (e) {
    /* 已提示 */
  }
}

async function doSignup(a) {
  try {
    const res = await signupActivity(a.id)
    ElMessage.success('报名成功 🎉')
    a.signedByMe = true
    a.signedCount = res.signedCount ?? a.signedCount + 1
    if (detail.value?.id === a.id) detail.value.signedByMe = true
    loadMine()
  } catch (e) {
    /* 拦截器已提示（如满员） */
  }
}

async function doCancel(a) {
  try {
    await cancelActivitySignup(a.id)
    ElMessage.success('已取消报名')
    a.signedByMe = false
    a.signedCount = Math.max(0, (a.signedCount || 1) - 1)
    if (detail.value?.id === a.id) detail.value.signedByMe = false
    loadMine()
  } catch (e) {}
}

async function doCheckin(a) {
  if (!checkinCode.value.trim()) {
    ElMessage.warning('请输入签到码')
    return
  }
  try {
    await checkinActivity(a.id, checkinCode.value.trim())
    ElMessage.success('签到成功 ✅')
    detailVisible.value = false
    loadMine()
  } catch (e) {}
}

function openCheckin(a) {
  checkinCode.value = ''
  detailVisible.value = true
  detail.value = a
}

function openCreate() {
  createVisible.value = true
}

async function submitCreate() {
  await createRef.value.validate()
  creating.value = true
  try {
    await createActivity({ ...createForm })
    ElMessage.success('活动发布成功 🎉')
    createVisible.value = false
    Object.assign(createForm, {
      title: '',
      location: '',
      startTime: '',
      endTime: '',
      signupDeadline: '',
      capacity: 100,
      checkinCode: '',
      description: ''
    })
    loadActivities()
  } finally {
    creating.value = false
  }
}

onMounted(() => {
  loadActivities()
  loadMine()
})
</script>

<style scoped>
.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.main-tabs :deep(.el-tabs__item) {
  font-size: 15px;
  font-weight: 600;
}

.activity-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  min-height: 100px;
}

.activity-card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding: 0;
}

.act-cover {
  height: 110px;
  background: linear-gradient(135deg, #eef2ff, #fdf2f8);
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
}

.act-emoji {
  font-size: 52px;
}

.act-status {
  position: absolute;
  top: 10px;
  right: 10px;
}

.act-body {
  padding: 14px 16px 16px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.act-title {
  font-weight: 700;
  font-size: 15px;
  cursor: pointer;
}

.act-title:hover {
  color: #6366f1;
}

.act-meta {
  font-size: 12px;
  color: #94a3b8;
}

.act-progress {
  margin-top: 8px;
}

.act-count {
  font-size: 12px;
  color: #64748b;
}

.act-footer {
  margin-top: 10px;
  display: flex;
  gap: 8px;
}

.mine-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 100px;
}

.mine-item {
  display: flex;
  align-items: center;
  gap: 16px;
}

.mine-emoji {
  font-size: 40px;
}

.mine-info {
  flex: 1;
}

.mine-title {
  font-weight: 700;
  font-size: 15px;
}

.mine-meta {
  font-size: 12px;
  color: #94a3b8;
  margin-top: 4px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.detail-hero {
  display: flex;
  align-items: center;
  gap: 14px;
  background: linear-gradient(135deg, #eef2ff, #fdf2f8);
  border-radius: 12px;
  padding: 14px 18px;
}

.detail-emoji {
  font-size: 44px;
}

.detail-organizer {
  font-size: 12px;
  color: #94a3b8;
  margin-top: 6px;
}

.detail-meta p {
  margin: 8px 0;
  color: #475569;
  font-size: 14px;
}

.detail-desc {
  background: #f8fafc;
  border-radius: 12px;
  padding: 12px 16px;
}

.detail-desc p {
  margin: 8px 0 0;
  color: #64748b;
  line-height: 1.7;
}

.checkin-code {
  margin-top: 12px;
}

.detail-actions {
  margin-top: 16px;
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

@media (max-width: 1200px) {
  .activity-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
