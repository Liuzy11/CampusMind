<template>
  <div class="page-wrap">
    <div class="top-bar">
      <h2 class="page-title">🤝 校园互助</h2>
      <el-button type="primary" size="large" @click="openCreate">➕ 发布信息</el-button>
    </div>

    <el-tabs v-model="activeTab" @tab-change="onTabChange">
      <el-tab-pane label="🌐 全部" name="all" />
      <el-tab-pane label="🎒 失物招领" name="lost" />
      <el-tab-pane label="🛍️ 二手交易" name="used" />
      <el-tab-pane label="📖 学习互助" name="study" />
      <el-tab-pane label="📋 我的发布" name="mine" />
    </el-tabs>

    <div class="search-row" v-if="activeTab !== 'mine'">
      <el-input
        v-model="keyword"
        placeholder="搜索标题 / 内容 / 地点..."
        clearable
        style="width: 320px"
        @keyup.enter="loadPosts"
        @clear="loadPosts"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-button type="primary" @click="loadPosts">搜索</el-button>
    </div>

    <div v-loading="loading" class="post-grid">
      <div v-for="p in posts" :key="p.id" class="cm-card post-card hoverable">
        <div class="post-head">
          <span class="post-emoji">{{ p.emoji || defaultEmoji(p.type) }}</span>
          <el-tag size="small" effect="plain" round>{{ typeName(p.type) }}</el-tag>
          <el-tag
            size="small"
            :type="p.status === 1 ? 'success' : 'warning'"
            effect="light"
            round
          >
            {{ POST_STATUS[p.status] }}
          </el-tag>
        </div>
        <div class="post-title">{{ p.title }}</div>
        <div class="post-content">{{ p.content }}</div>
        <div class="post-meta">
          <span>📍 {{ p.location || '-' }}</span>
          <span>📞 {{ p.contact || '-' }}</span>
        </div>
        <div class="post-footer">
          <span class="post-author">👤 {{ p.authorName || '匿名' }}</span>
          <span class="post-time">{{ fmtTime(p.createdAt) }}</span>
          <span class="post-views">👀 {{ p.views ?? 0 }}</span>
          <span
            class="post-fav"
            :class="{ faved: p.favoritedByMe }"
            @click="toggleFav(p)"
          >
            ⭐
          </span>
          <template v-if="activeTab === 'mine'">
            <el-button
              v-if="p.status === 0"
              size="small"
              type="success"
              round
              @click="markSolved(p)"
            >
              标记已解决
            </el-button>
            <el-button size="small" type="danger" round text @click="removePost(p)">
              删除
            </el-button>
          </template>
        </div>
      </div>
    </div>
    <el-empty v-if="!loading && !posts.length" description="暂无相关信息，来发布第一条吧~" />

    <!-- 发布表单 -->
    <el-dialog v-model="createVisible" title="➕ 发布互助信息" width="560px">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="80px">
        <el-form-item label="类型" prop="type">
          <el-select v-model="form.type" style="width: 100%">
            <el-option label="🎒 失物招领 · 寻物" value="lost" />
            <el-option label="🎒 失物招领 · 招领" value="found" />
            <el-option label="🛍️ 二手交易" value="used" />
            <el-option label="📖 学习互助" value="study" />
          </el-select>
        </el-form-item>
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="一句话说清楚" />
        </el-form-item>
        <el-form-item label="图标">
          <el-select v-model="form.emoji" style="width: 100%">
            <el-option v-for="e in emojiOptions" :key="e" :label="e" :value="e" />
          </el-select>
        </el-form-item>
        <el-form-item label="详细描述" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="4" placeholder="描述物品特征 / 交易信息 / 求助内容..." />
        </el-form-item>
        <el-form-item label="地点">
          <el-input v-model="form.location" placeholder="如：图书馆门口" />
        </el-form-item>
        <el-form-item label="联系方式">
          <el-input v-model="form.contact" placeholder="手机号 / 微信号 / QQ" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="submitCreate">发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getHelpPosts,
  favoriteHelpPost,
  getMyHelpPosts,
  createHelpPost,
  updateHelpPostStatus,
  deleteHelpPost
} from '../api'
import { fmtTime, POST_STATUS } from '../utils'

const activeTab = ref('all')
const keyword = ref('')
const posts = ref([])
const loading = ref(true)

const createVisible = ref(false)
const formRef = ref()
const creating = ref(false)
const form = reactive({
  type: 'lost',
  title: '',
  content: '',
  emoji: '🎒',
  location: '',
  contact: ''
})

const rules = {
  type: [{ required: true, message: '请选择类型', trigger: 'change' }],
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入详细描述', trigger: 'blur' }]
}

const emojiOptions = ['🎒', '📱', '🪪', '⌚', '🎧', '🔑', '💻', '📚', '🚲', '🧸', '👟', '🖊️']

const TYPE_NAMES = { lost: '寻物启事', found: '失物招领', used: '二手交易', study: '学习互助' }

function typeName(t) {
  return TYPE_NAMES[t] || t
}

function defaultEmoji(t) {
  return { lost: '🔍', found: '🎒', used: '🛍️', study: '📖' }[t] || '🤝'
}

async function loadPosts() {
  loading.value = true
  try {
    if (activeTab.value === 'mine') {
      posts.value = (await getMyHelpPosts()) || []
    } else {
      let type
      if (activeTab.value === 'lost') type = 'lost,found'
      else if (activeTab.value === 'used') type = 'used'
      else if (activeTab.value === 'study') type = 'study'
      posts.value =
        (await getHelpPosts({
          type,
          keyword: keyword.value || undefined
        })) || []
    }
  } finally {
    loading.value = false
  }
}

function onTabChange() {
  keyword.value = ''
  loadPosts()
}

async function toggleFav(p) {
  try {
    await favoriteHelpPost(p.id)
    p.favoritedByMe = !p.favoritedByMe
    ElMessage.success(p.favoritedByMe ? '已收藏 ⭐' : '已取消收藏')
  } catch (e) {}
}

async function markSolved(p) {
  try {
    await updateHelpPostStatus(p.id, 1)
    ElMessage.success('已标记为「已解决」✅')
    loadPosts()
  } catch (e) {}
}

async function removePost(p) {
  await ElMessageBox.confirm('确定删除这条信息吗？', '提示', { type: 'warning' })
  try {
    await deleteHelpPost(p.id)
    ElMessage.success('已删除')
    loadPosts()
  } catch (e) {}
}

function openCreate() {
  createVisible.value = true
}

async function submitCreate() {
  await formRef.value.validate()
  creating.value = true
  try {
    await createHelpPost({ ...form })
    ElMessage.success('发布成功 🎉')
    createVisible.value = false
    Object.assign(form, { title: '', content: '', location: '', contact: '' })
    loadPosts()
  } finally {
    creating.value = false
  }
}

onMounted(loadPosts)
</script>

<style scoped>
.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.search-row {
  display: flex;
  gap: 10px;
  margin-bottom: 16px;
}

.post-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  min-height: 100px;
}

.post-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.post-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.post-emoji {
  font-size: 32px;
}

.post-title {
  font-weight: 700;
  font-size: 15px;
}

.post-content {
  font-size: 13px;
  color: #64748b;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.post-meta {
  display: flex;
  gap: 14px;
  font-size: 12px;
  color: #94a3b8;
}

.post-footer {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 12px;
  color: #94a3b8;
  border-top: 1px dashed #f1f5f9;
  padding-top: 10px;
}

.post-author {
  color: #475569;
}

.post-views {
  margin-left: auto;
}

.post-fav {
  cursor: pointer;
  font-size: 16px;
  filter: grayscale(1);
  opacity: 0.5;
  transition: all 0.2s;
}

.post-fav:hover {
  transform: scale(1.2);
}

.post-fav.faved {
  filter: none;
  opacity: 1;
}

@media (max-width: 1200px) {
  .post-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
