<template>
  <div class="page-wrap">
    <h2 class="page-title">📢 公告管理</h2>

    <div class="notice-grid">
      <!-- 发布表单 -->
      <div class="cm-card">
        <div class="cm-card-title">✍️ 发布新公告</div>
        <el-form :model="form" :rules="rules" ref="formRef" label-width="70px">
          <el-form-item label="标题" prop="title">
            <el-input v-model="form.title" placeholder="公告标题" />
          </el-form-item>
          <el-form-item label="类型" prop="type">
            <el-select v-model="form.type" style="width: 100%">
              <el-option label="📢 通知" value="通知" />
              <el-option label="📌 公告" value="公告" />
              <el-option label="🎪 活动" value="活动" />
            </el-select>
          </el-form-item>
          <el-form-item label="内容" prop="content">
            <el-input
              v-model="form.content"
              type="textarea"
              :rows="8"
              maxlength="2000"
              show-word-limit
              placeholder="公告正文..."
            />
          </el-form-item>
          <el-button type="primary" :loading="publishing" @click="publish">
            🚀 发布公告
          </el-button>
        </el-form>
      </div>

      <!-- 公告列表 -->
      <div class="cm-card">
        <div class="cm-card-title">📋 已发布公告（{{ notices.length }}）</div>
        <div v-loading="loading">
          <template v-if="notices.length">
            <div v-for="n in notices" :key="n.id" class="notice-item">
              <div class="notice-main">
                <div class="notice-title">
                  <el-tag size="small" :type="typeTag(n.type)" effect="light" round class="tag">
                    {{ n.type }}
                  </el-tag>
                  {{ n.title }}
                </div>
                <div class="notice-content">{{ n.content }}</div>
                <div class="notice-meta">
                  {{ fmtTime(n.createdAt) }} · 发布人：{{ n.publisherName || '管理员' }}
                </div>
              </div>
              <el-button type="danger" text @click="remove(n)">🗑️ 删除</el-button>
            </div>
          </template>
          <el-empty v-else description="暂无公告" :image-size="90" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getNotices, createNotice, deleteNotice } from '../api'
import { fmtTime } from '../utils'

const formRef = ref()
const publishing = ref(false)
const form = reactive({ title: '', type: '通知', content: '' })
const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  type: [{ required: true, message: '请选择类型', trigger: 'change' }],
  content: [{ required: true, message: '请输入内容', trigger: 'blur' }]
}

const notices = ref([])
const loading = ref(true)

function typeTag(type) {
  return { 通知: 'primary', 公告: 'warning', 活动: 'success' }[type] || 'info'
}

async function publish() {
  await formRef.value.validate()
  publishing.value = true
  try {
    await createNotice({ ...form })
    ElMessage.success('公告发布成功 📢')
    form.title = ''
    form.content = ''
    load()
  } finally {
    publishing.value = false
  }
}

async function remove(n) {
  await ElMessageBox.confirm(`确定删除公告「${n.title}」吗？`, '提示', { type: 'warning' })
  try {
    await deleteNotice(n.id)
    ElMessage.success('已删除')
    load()
  } catch (e) {}
}

async function load() {
  loading.value = true
  try {
    notices.value = (await getNotices()) || []
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.notice-grid {
  display: grid;
  grid-template-columns: 1fr 1.3fr;
  gap: 16px;
  align-items: start;
}

.notice-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  border: 1px solid #f1f5f9;
  border-radius: 14px;
  padding: 14px 16px;
  margin-bottom: 12px;
  transition: box-shadow 0.2s;
}

.notice-item:hover {
  box-shadow: var(--cm-shadow);
}

.notice-main {
  flex: 1;
  min-width: 0;
}

.notice-title {
  font-weight: 700;
  display: flex;
  align-items: center;
  gap: 8px;
}

.notice-content {
  font-size: 13px;
  color: #64748b;
  margin: 8px 0 6px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.notice-meta {
  font-size: 12px;
  color: #94a3b8;
}

@media (max-width: 1000px) {
  .notice-grid {
    grid-template-columns: 1fr;
  }
}
</style>
