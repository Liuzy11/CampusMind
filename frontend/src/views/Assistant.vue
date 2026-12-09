<template>
  <div class="page-wrap assistant-page">
    <div class="chat-layout">
      <!-- 左侧：快捷问题 -->
      <div class="cm-card quick-panel">
        <div class="cm-card-title">⚡ 快捷问题</div>
        <div class="quick-list">
          <div
            v-for="q in quickQuestions"
            :key="q"
            class="quick-chip"
            @click="send(q)"
          >
            {{ q }}
          </div>
        </div>
        <div class="kb-tip">
          💡 助手支持校园知识问答<br />（食堂 / 报修 / 自习 / 活动 / 图书馆等）
        </div>
      </div>

      <!-- 右侧：聊天区 -->
      <div class="cm-card chat-panel">
        <div class="chat-header">
          <span class="chat-avatar">🤖</span>
          <div>
            <div class="chat-title">AI 校园助手</div>
            <div class="chat-status"><i class="online-dot"></i>在线 · 随时为你服务</div>
          </div>
          <el-button size="small" round text @click="clearSession">🧹 清空会话</el-button>
        </div>

        <div ref="chatBody" class="chat-body">
          <div v-if="historyLoaded && hasHistory" class="history-divider">
            —— 历史记录 ——
          </div>

          <template v-for="(m, i) in messages" :key="i">
            <div class="msg-row" :class="m.role">
              <div v-if="m.role === 'ai'" class="msg-avatar">🤖</div>
              <div class="msg-bubble">
                <div class="msg-text" v-html="renderText(m.content)"></div>
                <div class="msg-time" v-if="m.time">{{ fmtTime(m.time) }}</div>
              </div>
            </div>
          </template>

          <div v-if="waiting" class="msg-row ai">
            <div class="msg-avatar">🤖</div>
            <div class="msg-bubble">
              <div class="typing">
                <span></span><span></span><span></span>
              </div>
            </div>
          </div>
        </div>

        <div class="chat-input">
          <el-input
            v-model="input"
            placeholder="输入你的问题，如：食堂几点开门？"
            :disabled="waiting"
            @keyup.enter="send()"
          >
            <template #append>
              <el-button type="primary" :disabled="waiting || !input.trim()" @click="send()">
                发送 ➤
              </el-button>
            </template>
          </el-input>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onMounted, ref } from 'vue'
import { chatAssistant, getAssistantHistory } from '../api'
import { fmtTime } from '../utils'

const quickQuestions = [
  '🍜 食堂几点开门？',
  '🔥 现在哪个食堂不挤？',
  '🏠 宿舍怎么报修？',
  '📚 图书馆自习室怎么预约？',
  '🎪 最近有什么校园活动？',
  '🪪 校园卡丢了怎么办？',
  '🏫 教务系统怎么登录？',
  '🚌 校车时刻表是什么？'
]

const messages = ref([])
const input = ref('')
const waiting = ref(false)
const chatBody = ref()
const historyLoaded = ref(false)
const hasHistory = ref(false)

let typewriterTimer = null

function scrollBottom() {
  nextTick(() => {
    if (chatBody.value) chatBody.value.scrollTop = chatBody.value.scrollHeight
  })
}

// 简单的文本渲染：转义 + 换行
function renderText(text) {
  const safe = String(text || '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
  return safe.replace(/\n/g, '<br/>')
}

// 打字机效果
function typewriter(id, fullText) {
  const target = messages.value.find((m) => m._id === id)
  if (!target) return
  let i = 0
  clearInterval(typewriterTimer)
  typewriterTimer = setInterval(() => {
    i += 2
    target.content = fullText.slice(0, i)
    scrollBottom()
    if (i >= fullText.length) {
      clearInterval(typewriterTimer)
    }
  }, 30)
}

async function send(question) {
  const q = (question || input.value).trim()
  if (!q || waiting.value) return
  input.value = ''
  messages.value.push({ role: 'user', content: q })
  waiting.value = true
  scrollBottom()
  try {
    const res = await chatAssistant(q)
    const answer = res.answer || '抱歉，我还没学会回答这个问题，请换个问法试试~'
    const id = Date.now()
    messages.value.push({ role: 'ai', content: '', _id: id, matched: res.matched, hit: res.hit })
    waiting.value = false
    typewriter(id, answer)
    scrollBottom()
  } catch (e) {
    waiting.value = false
    messages.value.push({
      role: 'ai',
      content: '⚠️ 网络异常，请稍后再试'
    })
    scrollBottom()
  }
}

function clearSession() {
  clearInterval(typewriterTimer)
  messages.value = []
  historyLoaded.value = true
  hasHistory.value = false
}

async function loadHistory() {
  try {
    const list = (await getAssistantHistory()) || []
    if (list.length) {
      const hist = []
      list.forEach((h) => {
        hist.push({ role: 'user', content: h.question, time: h.createdAt })
        hist.push({ role: 'ai', content: h.answer, time: h.createdAt })
      })
      messages.value = [...hist, ...messages.value]
      hasHistory.value = true
    }
  } catch (e) {
    /* 历史加载失败不阻塞聊天 */
  } finally {
    historyLoaded.value = true
    scrollBottom()
  }
}

onMounted(loadHistory)
</script>

<style scoped>
.assistant-page {
  height: calc(100vh - 60px);
  display: flex;
  padding-bottom: 16px;
}

.chat-layout {
  display: grid;
  grid-template-columns: 280px 1fr;
  gap: 16px;
  width: 100%;
  min-height: 0;
}

.quick-panel {
  display: flex;
  flex-direction: column;
  overflow-y: auto;
}

.quick-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.quick-chip {
  background: #f8fafc;
  border: 1px solid #eef1f6;
  border-radius: 12px;
  padding: 10px 14px;
  cursor: pointer;
  font-size: 13px;
  transition: all 0.2s;
}

.quick-chip:hover {
  background: #eef2ff;
  border-color: #c7d2fe;
  color: #4f46e5;
  transform: translateX(4px);
}

.kb-tip {
  margin-top: auto;
  background: linear-gradient(135deg, #eff6ff, #eef2ff);
  border-radius: 12px;
  padding: 12px 14px;
  font-size: 12px;
  color: #6366f1;
  line-height: 1.7;
}

.chat-panel {
  display: flex;
  flex-direction: column;
  min-height: 0;
  padding: 0;
  overflow: hidden;
}

.chat-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 20px;
  border-bottom: 1px solid #f1f5f9;
}

.chat-avatar {
  font-size: 34px;
}

.chat-title {
  font-weight: 700;
  font-size: 16px;
}

.chat-status {
  font-size: 12px;
  color: #94a3b8;
  display: flex;
  align-items: center;
  gap: 6px;
}

.online-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #10b981;
  display: inline-block;
  animation: pulse 1.6s infinite;
}

@keyframes pulse {
  0%,
  100% {
    box-shadow: 0 0 0 0 rgba(16, 185, 129, 0.5);
  }
  50% {
    box-shadow: 0 0 0 6px rgba(16, 185, 129, 0);
  }
}

.chat-body {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background: #fafbfd;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.history-divider {
  text-align: center;
  color: #cbd5e1;
  font-size: 12px;
  margin: 4px 0;
}

.msg-row {
  display: flex;
  gap: 10px;
  max-width: 78%;
}

.msg-row.user {
  align-self: flex-end;
  flex-direction: row-reverse;
}

.msg-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: #fff;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  flex-shrink: 0;
}

.msg-bubble {
  background: #fff;
  border-radius: 4px 14px 14px 14px;
  padding: 12px 16px;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.06);
  line-height: 1.7;
  font-size: 14px;
  color: #334155;
}

.msg-row.user .msg-bubble {
  background: var(--cm-gradient);
  color: #fff;
  border-radius: 14px 4px 14px 14px;
}

.msg-time {
  font-size: 11px;
  color: #cbd5e1;
  margin-top: 4px;
}

.msg-row.user .msg-time {
  color: rgba(255, 255, 255, 0.7);
}

.typing {
  display: flex;
  gap: 5px;
  padding: 6px 2px;
}

.typing span {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #a5b4fc;
  animation: typing 1.2s infinite;
}

.typing span:nth-child(2) {
  animation-delay: 0.2s;
}

.typing span:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes typing {
  0%,
  100% {
    transform: translateY(0);
    opacity: 0.4;
  }
  50% {
    transform: translateY(-6px);
    opacity: 1;
  }
}

.chat-input {
  padding: 14px 20px;
  border-top: 1px solid #f1f5f9;
}

@media (max-width: 900px) {
  .chat-layout {
    grid-template-columns: 1fr;
  }
  .quick-panel {
    display: none;
  }
}
</style>
