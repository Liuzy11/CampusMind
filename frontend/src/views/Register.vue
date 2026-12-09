<template>
  <div class="register-page">
    <div class="deco deco-1"></div>
    <div class="deco deco-2"></div>

    <div class="register-card">
      <div class="brand">
        <div class="brand-emoji">🎓</div>
        <h1 class="brand-title">加入 CampusMind</h1>
        <p class="brand-sub">校园智能生活服务平台 · 注册账号</p>
      </div>

      <el-form :model="form" :rules="rules" ref="formRef" size="large">
        <div class="form-grid">
          <el-form-item prop="username">
            <el-input v-model="form.username" placeholder="用户名（学号/工号）" />
          </el-form-item>
          <el-form-item prop="name">
            <el-input v-model="form.name" placeholder="姓名" />
          </el-form-item>
          <el-form-item prop="password">
            <el-input v-model="form.password" type="password" placeholder="密码" show-password />
          </el-form-item>
          <el-form-item prop="role">
            <el-select v-model="form.role" placeholder="身份角色" style="width: 100%">
              <el-option label="学生" value="student" />
              <el-option label="教师" value="teacher" />
              <el-option label="干部" value="cadre" />
            </el-select>
          </el-form-item>
          <el-form-item prop="major">
            <el-input v-model="form.major" placeholder="专业" />
          </el-form-item>
          <el-form-item prop="class_name">
            <el-input v-model="form.class_name" placeholder="班级" />
          </el-form-item>
          <el-form-item prop="dorm">
            <el-input v-model="form.dorm" placeholder="宿舍号（如 3-512）" />
          </el-form-item>
          <el-form-item prop="phone">
            <el-input v-model="form.phone" placeholder="手机号" />
          </el-form-item>
        </div>
        <el-form-item>
          <el-button
            class="register-btn"
            type="primary"
            size="large"
            :loading="loading"
            @click="onSubmit"
          >
            注册并登录
          </el-button>
        </el-form-item>
      </el-form>

      <div class="footer-link">
        已有账号？
        <router-link class="login-link" to="/login">返回登录 →</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register } from '../api'
import { useAuthStore } from '../store/auth'

const router = useRouter()
const auth = useAuthStore()
const formRef = ref()
const loading = ref(false)

const form = reactive({
  username: '',
  password: '',
  name: '',
  role: 'student',
  major: '',
  class_name: '',
  dorm: '',
  phone: ''
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少 6 位', trigger: 'blur' }
  ],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }]
}

async function onSubmit() {
  await formRef.value.validate()
  loading.value = true
  try {
    const data = await register({ ...form })
    // 注册接口返回 {token,user}，直接写入本地登录态
    localStorage.setItem('cm_token', data.token)
    localStorage.setItem('cm_user', JSON.stringify(data.user))
    auth.token = data.token
    auth.user = data.user
    ElMessage.success('注册成功，欢迎加入 CampusMind！')
    router.replace('/')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.register-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #3b82f6 0%, #6366f1 55%, #8b5cf6 100%);
  position: relative;
  overflow: hidden;
  padding: 24px;
}

.deco {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.1);
}

.deco-1 {
  width: 460px;
  height: 460px;
  top: -160px;
  right: -120px;
}

.deco-2 {
  width: 340px;
  height: 340px;
  bottom: -120px;
  left: -100px;
}

.register-card {
  width: 460px;
  max-width: 100%;
  background: #fff;
  border-radius: 20px;
  box-shadow: 0 24px 60px rgba(15, 23, 42, 0.25);
  padding: 34px 36px 24px;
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
  margin-bottom: 22px;
}

.brand-emoji {
  font-size: 40px;
}

.brand-title {
  margin: 6px 0 4px;
  font-size: 22px;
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

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  column-gap: 14px;
}

.register-btn {
  width: 100%;
  height: 44px;
  font-size: 16px;
  font-weight: 600;
  border-radius: 12px;
  margin-top: 4px;
}

.footer-link {
  text-align: center;
  color: #94a3b8;
  font-size: 13px;
}

.login-link {
  color: #6366f1;
  font-weight: 600;
}

.login-link:hover {
  text-decoration: underline;
}
</style>
