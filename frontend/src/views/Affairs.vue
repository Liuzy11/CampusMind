<template>
  <div class="page-wrap">
    <h2 class="page-title">🛠️ 学生事务</h2>

    <el-tabs v-model="activeTab">
      <!-- 宿舍报修 -->
      <el-tab-pane label="🏠 宿舍报修" name="repair">
        <div class="repair-grid">
          <div class="cm-card repair-form-card">
            <div class="cm-card-title">📝 提交报修</div>
            <el-form :model="repairForm" :rules="repairRules" ref="repairRef" label-width="80px">
              <el-form-item label="宿舍号" prop="dorm">
                <el-input v-model="repairForm.dorm" placeholder="如 3-512" />
              </el-form-item>
              <el-form-item label="报修类别" prop="category">
                <el-select v-model="repairForm.category" style="width: 100%">
                  <el-option v-for="c in REPAIR_CATEGORIES" :key="c" :label="c" :value="c" />
                </el-select>
              </el-form-item>
              <el-form-item label="问题描述" prop="description">
                <el-input
                  v-model="repairForm.description"
                  type="textarea"
                  :rows="4"
                  placeholder="请尽量详细描述故障情况，系统会自动分类，如：宿舍电灯不亮、水龙头漏水、网络无法连接..."
                />
              </el-form-item>
              <div class="auto-tip">
                💡 提交后系统将根据描述<b>自动分类</b>并生成工单
              </div>
              <el-button type="primary" :loading="submittingRepair" @click="submitRepair">
                🚀 提交报修
              </el-button>
            </el-form>
          </div>

          <div class="cm-card">
            <div class="cm-card-title">🧾 我的工单</div>
            <div v-loading="loadingRepairs">
              <template v-if="repairs.length">
                <div v-for="r in repairs" :key="r.id" class="order-card">
                  <div class="order-head">
                    <div>
                      <b>#{{ r.id }}</b>
                      <el-tag size="small" effect="plain" round class="ml">{{ r.category }}</el-tag>
                      <el-tag size="small" effect="light" round type="info" class="ml">
                        🤖 自动分类：{{ r.autoCategory || '-' }}
                      </el-tag>
                    </div>
                    <el-tag :type="repairStatusType(r.status)" effect="dark" round size="small">
                      {{ REPAIR_STATUS[r.status] }}
                    </el-tag>
                  </div>
                  <div class="order-desc">{{ r.description }}</div>
                  <div class="order-meta">🏠 {{ r.dorm }} · 提交于 {{ fmtTime(r.createdAt) }}</div>
                  <el-timeline v-if="r.status !== 2" class="order-timeline">
                    <el-timeline-item
                      v-for="(t, i) in repairTimeline(r)"
                      :key="i"
                      :type="t.type"
                      :timestamp="t.time"
                    >
                      {{ t.text }}
                    </el-timeline-item>
                  </el-timeline>
                  <div v-if="r.status === 2 && r.feedback" class="order-feedback">
                    ✅ 处理反馈：{{ r.feedback }}
                  </div>
                </div>
              </template>
              <el-empty v-else description="暂无报修工单" :image-size="90" />
            </div>
          </div>
        </div>
      </el-tab-pane>

      <!-- 意见反馈 -->
      <el-tab-pane label="💬 意见反馈" name="feedback">
        <div class="feedback-grid">
          <div class="cm-card">
            <div class="cm-card-title">✍️ 提交反馈</div>
            <el-input
              v-model="feedbackContent"
              type="textarea"
              :rows="6"
              maxlength="500"
              show-word-limit
              placeholder="写下你对校园生活的建议或意见，我们会认真对待每一条反馈~"
            />
            <el-button
              type="primary"
              class="feedback-submit"
              :loading="submittingFeedback"
              :disabled="!feedbackContent.trim()"
              @click="submitFeedback"
            >
              📨 提交反馈
            </el-button>
          </div>

          <div class="cm-card">
            <div class="cm-card-title">📋 我的反馈</div>
            <div v-loading="loadingFeedbacks">
              <template v-if="feedbacks.length">
                <div v-for="f in feedbacks" :key="f.id" class="feedback-item">
                  <div class="fb-head">
                    <span class="fb-time">{{ fmtTime(f.createdAt) }}</span>
                    <el-tag
                      size="small"
                      :type="f.reply ? 'success' : 'warning'"
                      effect="light"
                      round
                    >
                      {{ f.reply ? '已回复' : '待回复' }}
                    </el-tag>
                  </div>
                  <div class="fb-content">{{ f.content }}</div>
                  <div v-if="f.reply" class="fb-reply">
                    <div class="fb-reply-tag">🏛️ 官方回复</div>
                    {{ f.reply }}
                  </div>
                </div>
              </template>
              <el-empty v-else description="还没有提交过反馈" :image-size="90" />
            </div>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 自动分类成功提示 -->
    <el-dialog v-model="autoResultVisible" title="🤖 自动分类结果" width="420px">
      <div class="auto-result">
        <div class="auto-result-emoji">✅</div>
        <p>报修提交成功！工单号 <b>#{{ autoResult.id }}</b></p>
        <p>
          系统自动分类为：
          <el-tag type="primary" effect="dark" round>{{ autoResult.autoCategory }}</el-tag>
        </p>
        <p class="auto-result-tip">后勤部门将尽快处理，可在「我的工单」中查看进度</p>
      </div>
      <template #footer>
        <el-button type="primary" @click="autoResultVisible = false">知道了</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  createRepair,
  getMyRepairs,
  createFeedback,
  getMyFeedbacks
} from '../api'
import { fmtTime, REPAIR_STATUS } from '../utils'

const activeTab = ref('repair')

const REPAIR_CATEGORIES = ['水电', '门窗', '家具', '网络', '其他']

const repairRef = ref()
const submittingRepair = ref(false)
const repairForm = reactive({
  dorm: '',
  category: '水电',
  description: ''
})
const repairRules = {
  dorm: [{ required: true, message: '请输入宿舍号', trigger: 'blur' }],
  category: [{ required: true, message: '请选择报修类别', trigger: 'change' }],
  description: [{ required: true, message: '请输入问题描述', trigger: 'blur' }]
}

const repairs = ref([])
const loadingRepairs = ref(true)

const feedbackContent = ref('')
const submittingFeedback = ref(false)
const feedbacks = ref([])
const loadingFeedbacks = ref(true)

const autoResultVisible = ref(false)
const autoResult = reactive({ id: null, autoCategory: '' })

function repairStatusType(status) {
  return status === 0 ? 'warning' : status === 1 ? 'primary' : 'success'
}

function repairTimeline(r) {
  const items = [
    { text: '提交报修，等待受理', time: fmtTime(r.createdAt), type: 'primary' }
  ]
  if (r.status >= 1) {
    items.push({ text: '维修人员正在处理中', time: '-', type: 'warning' })
  }
  if (r.status >= 2) {
    items.push({ text: '维修完成', time: r.finishedAt ? fmtTime(r.finishedAt) : '-', type: 'success' })
  }
  return items
}

async function submitRepair() {
  await repairRef.value.validate()
  submittingRepair.value = true
  try {
    const res = await createRepair({ ...repairForm })
    autoResult.id = res.id
    autoResult.autoCategory = res.autoCategory || repairForm.category
    autoResultVisible.value = true
    repairForm.description = ''
    loadRepairs()
  } finally {
    submittingRepair.value = false
  }
}

async function loadRepairs() {
  loadingRepairs.value = true
  try {
    repairs.value = (await getMyRepairs()) || []
  } finally {
    loadingRepairs.value = false
  }
}

async function submitFeedback() {
  submittingFeedback.value = true
  try {
    await createFeedback(feedbackContent.value.trim())
    ElMessage.success('反馈已提交，感谢你的建议 💙')
    feedbackContent.value = ''
    loadFeedbacks()
  } finally {
    submittingFeedback.value = false
  }
}

async function loadFeedbacks() {
  loadingFeedbacks.value = true
  try {
    feedbacks.value = (await getMyFeedbacks()) || []
  } finally {
    loadingFeedbacks.value = false
  }
}

onMounted(() => {
  loadRepairs()
  loadFeedbacks()
})
</script>

<style scoped>
.repair-grid,
.feedback-grid {
  display: grid;
  grid-template-columns: 1fr 1.2fr;
  gap: 16px;
  align-items: start;
}

.auto-tip {
  background: #eff6ff;
  color: #2563eb;
  border-radius: 10px;
  padding: 8px 12px;
  font-size: 13px;
  margin-bottom: 14px;
}

.order-card {
  border: 1px solid #f1f5f9;
  border-radius: 14px;
  padding: 14px 16px;
  margin-bottom: 12px;
  transition: box-shadow 0.2s;
}

.order-card:hover {
  box-shadow: var(--cm-shadow);
}

.order-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  flex-wrap: wrap;
}

.ml {
  margin-left: 8px;
}

.order-desc {
  font-size: 13px;
  color: #64748b;
  margin: 10px 0 6px;
  line-height: 1.6;
}

.order-meta {
  font-size: 12px;
  color: #94a3b8;
}

.order-timeline {
  margin-top: 12px;
  padding-left: 4px;
}

.order-feedback {
  margin-top: 10px;
  background: #ecfdf5;
  color: #047857;
  border-radius: 10px;
  padding: 10px 12px;
  font-size: 13px;
}

.feedback-submit {
  margin-top: 14px;
}

.feedback-item {
  border: 1px solid #f1f5f9;
  border-radius: 14px;
  padding: 14px 16px;
  margin-bottom: 12px;
}

.fb-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.fb-time {
  font-size: 12px;
  color: #94a3b8;
}

.fb-content {
  margin: 10px 0;
  line-height: 1.7;
  color: #334155;
}

.fb-reply {
  background: linear-gradient(135deg, #eff6ff, #eef2ff);
  border-radius: 10px;
  padding: 10px 14px;
  font-size: 13px;
  color: #4338ca;
  line-height: 1.7;
}

.fb-reply-tag {
  font-weight: 700;
  margin-bottom: 4px;
}

.auto-result {
  text-align: center;
  padding: 10px 0;
}

.auto-result-emoji {
  font-size: 52px;
  margin-bottom: 10px;
}

.auto-result p {
  color: #475569;
  line-height: 1.8;
}

.auto-result-tip {
  font-size: 12px;
  color: #94a3b8;
}

@media (max-width: 1100px) {
  .repair-grid,
  .feedback-grid {
    grid-template-columns: 1fr;
  }
}
</style>
