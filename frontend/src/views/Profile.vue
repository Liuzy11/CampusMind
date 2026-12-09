<template>
  <div class="page-wrap">
    <h2 class="page-title">👤 个人中心</h2>

    <div class="profile-grid">
      <!-- 资料卡片 -->
      <div class="cm-card profile-card">
        <div class="profile-hero">
          <div class="big-avatar" :style="avatarStyle">{{ avatarChar }}</div>
          <div class="hero-info">
            <div class="hero-name">{{ auth.name }}</div>
            <el-tag :type="roleTagType(auth.role)" effect="dark" round size="small">
              {{ roleName(auth.role) }}
            </el-tag>
          </div>
        </div>
        <div class="hero-meta">
          <div v-if="auth.user?.major">🎯 专业：{{ auth.user.major }}</div>
          <div v-if="auth.user?.class_name">🏫 班级：{{ auth.user.class_name }}</div>
          <div v-if="auth.user?.dorm">🏠 宿舍：{{ auth.user.dorm }}</div>
        </div>
      </div>

      <!-- 资料编辑 -->
      <div class="cm-card">
        <div class="cm-card-title">📝 编辑资料</div>
        <el-form :model="form" :rules="rules" ref="formRef" label-width="90px">
          <el-form-item label="用户名">
            <el-input :model-value="auth.user?.username" disabled />
          </el-form-item>
          <el-form-item label="姓名">
            <el-input v-model="form.name" />
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="form.phone" />
          </el-form-item>
          <el-form-item label="邮箱">
            <el-input v-model="form.email" />
          </el-form-item>
          <el-form-item label="宿舍号">
            <el-input v-model="form.dorm" />
          </el-form-item>
          <el-button type="primary" :loading="saving" @click="saveProfile">💾 保存修改</el-button>
        </el-form>
      </div>

      <!-- 修改密码 -->
      <div class="cm-card">
        <div class="cm-card-title">🔒 修改密码</div>
        <el-form :model="pwdForm" :rules="pwdRules" ref="pwdRef" label-width="90px">
          <el-form-item label="原密码" prop="oldPassword">
            <el-input v-model="pwdForm.oldPassword" type="password" show-password />
          </el-form-item>
          <el-form-item label="新密码" prop="newPassword">
            <el-input v-model="pwdForm.newPassword" type="password" show-password />
          </el-form-item>
          <el-form-item label="确认密码" prop="confirm">
            <el-input v-model="pwdForm.confirm" type="password" show-password />
          </el-form-item>
          <el-button type="warning" :loading="changing" @click="savePassword">🔑 修改密码</el-button>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../store/auth'
import { updateProfile, updatePassword } from '../api'
import { roleName, roleTagType } from '../utils'

const auth = useAuthStore()

const formRef = ref()
const pwdRef = ref()
const saving = ref(false)
const changing = ref(false)

const form = reactive({ name: '', phone: '', email: '', dorm: '' })
const rules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }]
}

const pwdForm = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码至少 6 位', trigger: 'blur' }
  ],
  confirm: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, cb) =>
        value === pwdForm.newPassword ? cb() : cb(new Error('两次输入的密码不一致')),
      trigger: 'blur'
    }
  ]
}

const avatarChar = computed(() => (auth.name || '?').slice(0, 1))
const avatarStyle = computed(() => {
  const color = auth.user?.avatar_color || '#3B82F6'
  return { background: `linear-gradient(135deg, ${color}, #6366F1)` }
})

async function saveProfile() {
  await formRef.value.validate()
  saving.value = true
  try {
    const user = await updateProfile({ ...form })
    auth.setUser(user)
    ElMessage.success('资料已更新 ✅')
  } finally {
    saving.value = false
  }
}

async function savePassword() {
  await pwdRef.value.validate()
  changing.value = true
  try {
    await updatePassword({
      oldPassword: pwdForm.oldPassword,
      newPassword: pwdForm.newPassword
    })
    ElMessage.success('密码修改成功，下次登录请使用新密码 🔑')
    pwdForm.oldPassword = ''
    pwdForm.newPassword = ''
    pwdForm.confirm = ''
  } finally {
    changing.value = false
  }
}

onMounted(() => {
  const u = auth.user || {}
  form.name = u.name || ''
  form.phone = u.phone || ''
  form.email = u.email || ''
  form.dorm = u.dorm || ''
})
</script>

<style scoped>
.profile-grid {
  display: grid;
  grid-template-columns: 300px 1fr 1fr;
  gap: 16px;
  align-items: start;
}

.profile-card {
  text-align: center;
}

.profile-hero {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 10px 0 16px;
}

.big-avatar {
  width: 88px;
  height: 88px;
  border-radius: 50%;
  color: #fff;
  font-size: 36px;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 10px 24px rgba(99, 102, 241, 0.35);
}

.hero-name {
  font-size: 20px;
  font-weight: 800;
}

.hero-meta {
  border-top: 1px dashed #eef1f6;
  padding-top: 14px;
  text-align: left;
  font-size: 13px;
  color: #64748b;
  line-height: 2;
}

@media (max-width: 1100px) {
  .profile-grid {
    grid-template-columns: 1fr;
  }
}
</style>
