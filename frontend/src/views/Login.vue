<template>
  <div class="login-page">
    <div class="deco deco-1"></div>
    <div class="deco deco-2"></div>
    <div class="deco deco-3"></div>

    <div class="login-card">
      <div class="brand">
        <div class="brand-emoji">🎓</div>
        <h1 class="brand-title">CampusMind</h1>
        <p class="brand-sub">校园智能生活服务平台</p>
      </div>

      <el-form :model="form" :rules="rules" ref="formRef" size="large" @keyup.enter="onSubmit">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" clearable>
            <template #prefix><el-icon><User /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            show-password
          >
            <template #prefix><el-icon><Lock /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-form-item>
          <el-button
            class="login-btn"
            type="primary"
            size="large"
            :loading="loading"
            @click="onSubmit"
          >
            登 录
          </el-button>
        </el-form-item>
      </el-form>

      <div class="demo-block">
        <div class="demo-title">演示账号（点击一键填充）</div>
        <div class="demo-btns">
          <el-button round size="small" class="demo-btn demo-student" @click="fill('20240001')">
            🧑‍🎓 学生 20240001
          </el-button>
          <el-button round size="small" class="demo-btn demo-teacher" @click="fill('T2024001')">
            👨‍🏫 教师 T2024001
          </el-button>
          <el-button round size="small" class="demo-btn demo-admin" @click="fill('admin')">
            🛡️ 管理员 admin
          </el-button>
        </div>
        <div class="demo-tip">密码均为 123456</div>
      </div>

      <div class="footer-link">
        还没有账号？
        <router-link class="register-link" to="/register">立即注册 →</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../store/auth'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()

const formRef = ref()
const loading = ref(false)
const form = reactive({ username: '', password: '' })

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

function fill(username) {
  form.username = username
  form.password = '123456'
}

async function onSubmit() {
  await formRef.value.validate()
  loading.value = true
  try {
    await auth.login({ username: form.username, password: form.password })
    ElMessage.success(`欢迎回来，${auth.name}！`)
    router.replace(route.query.redirect || '/')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #3b82f6 0%, #6366f1 55%, #8b5cf6 100%);
  position: relative;
  overflow: hidden;
  padding: 20px;
}

.deco {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.1);
}

.deco-1 {
  width: 420px;
  height: 420px;
  top: -140px;
  left: -100px;
}

.deco-2 {
  width: 300px;
  height: 300px;
  bottom: -80px;
  right: -60px;
}

.deco-3 {
  width: 160px;
  height: 160px;
  top: 30%;
  right: 16%;
  background: rgba(255, 255, 255, 0.06);
}

.login-card {
  width: 420px;
  background: #fff;
  border-radius: 20px;
  box-shadow: 0 24px 60px rgba(15, 23, 42, 0.25);
  padding: 40px 36px 28px;
  position: relative;
  z-index: 2;
  animation: card-in 0.5s ease;
}

@keyframes card-in {
  from {
    opacity: 0;
    transform: translateY(24px) scale(0.98);
  }
  to {
    opacity: 1;
    transform: none;
  }
}

.brand {
  text-align: center;
  margin-bottom: 26px;
}

.brand-emoji {
  font-size: 44px;
  animation: bounce 2.2s infinite;
}

@keyframes bounce {
  0%,
  100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-8px);
  }
}

.brand-title {
  margin: 8px 0 4px;
  font-size: 26px;
  font-weight: 800;
  background: var(--cm-gradient);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.brand-sub {
  margin: 0;
  color: #94a3b8;
  font-size: 13px;
}

.login-btn {
  width: 100%;
  height: 44px;
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 4px;
  border-radius: 12px;
}

.demo-block {
  border-top: 1px dashed #e2e8f0;
  padding-top: 16px;
  margin-top: 6px;
}

.demo-title {
  text-align: center;
  font-size: 12px;
  color: #94a3b8;
  margin-bottom: 10px;
}

.demo-btns {
  display: flex;
  justify-content: center;
  gap: 8px;
  flex-wrap: wrap;
}

.demo-btn {
  transition: all 0.2s;
}

.demo-btn:hover {
  transform: translateY(-2px);
}

.demo-student {
  color: #059669;
  border-color: #a7f3d0;
  background: #ecfdf5;
}

.demo-teacher {
  color: #2563eb;
  border-color: #bfdbfe;
  background: #eff6ff;
}

.demo-admin {
  color: #dc2626;
  border-color: #fecaca;
  background: #fef2f2;
}

.demo-tip {
  text-align: center;
  font-size: 12px;
  color: #cbd5e1;
  margin-top: 8px;
}

.footer-link {
  text-align: center;
  color: #94a3b8;
  font-size: 13px;
  margin-top: 16px;
}

.register-link {
  color: #6366f1;
  font-weight: 600;
}

.register-link:hover {
  text-decoration: underline;
}
</style>
