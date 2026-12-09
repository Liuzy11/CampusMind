<template>
  <el-container class="layout">
    <!-- 侧边栏 -->
    <el-aside :width="collapsed ? '64px' : '220px'" class="sidebar">
      <div class="logo" @click="$router.push('/')">
        <span class="logo-emoji">🎓</span>
        <transition name="fade">
          <span v-show="!collapsed" class="logo-text">CampusMind</span>
        </transition>
      </div>
      <el-scrollbar class="menu-scroll">
        <el-menu
          :default-active="activePath"
          router
          :collapse="collapsed"
          :collapse-transition="false"
          class="side-menu"
        >
          <el-menu-item v-for="m in visibleMenus" :key="m.path" :index="m.path">
            <span class="menu-icon">{{ m.icon }}</span>
            <template #title>
              <span>{{ m.label }}</span>
            </template>
          </el-menu-item>
        </el-menu>
      </el-scrollbar>
    </el-aside>

    <el-container class="main-container">
      <!-- 顶栏 -->
      <el-header class="header">
        <div class="header-left">
          <el-button text class="collapse-btn" @click="collapsed = !collapsed">
            <el-icon :size="20"><Fold v-if="!collapsed" /><Expand v-else /></el-icon>
          </el-button>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item v-if="currentTitle && currentTitle !== '工作台'">
              {{ currentTitle }}
            </el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <el-dropdown trigger="click" @command="onCommand">
            <div class="user-chip">
              <div class="avatar" :style="avatarStyle">{{ avatarChar }}</div>
              <div class="user-meta">
                <div class="user-name">{{ auth.name }}</div>
                <div class="user-role">{{ roleName(auth.role) }}</div>
              </div>
              <el-icon class="caret"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">👤 个人中心</el-dropdown-item>
                <el-dropdown-item divided command="logout">🚪 退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <!-- 内容区 -->
      <el-main class="content">
        <router-view v-slot="{ Component }">
          <transition name="page" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useAuthStore } from '../store/auth'
import { roleName } from '../utils'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const collapsed = ref(false)

const ALL_ROLES = ['student', 'teacher', 'cadre', 'admin']

const menuItems = [
  { path: '/', label: '工作台', icon: '🏠', roles: ALL_ROLES },
  { path: '/schedule', label: '智能课表', icon: '📅', roles: ALL_ROLES },
  { path: '/canteen', label: '智慧食堂', icon: '🍜', roles: ALL_ROLES },
  { path: '/activities', label: '校园活动', icon: '🎪', roles: ALL_ROLES },
  { path: '/study', label: '自习管理', icon: '📚', roles: ALL_ROLES },
  { path: '/help', label: '校园互助', icon: '🤝', roles: ALL_ROLES },
  { path: '/affairs', label: '学生事务', icon: '🛠️', roles: ALL_ROLES },
  { path: '/assistant', label: 'AI助手', icon: '🤖', roles: ALL_ROLES },
  { path: '/admin-dashboard', label: '管理驾驶舱', icon: '📊', roles: ['admin', 'cadre'] },
  { path: '/admin/users', label: '用户管理', icon: '👥', roles: ['admin'] },
  { path: '/admin/notices', label: '公告管理', icon: '📢', roles: ['admin'] },
  { path: '/admin/data', label: '基础数据', icon: '🗄️', roles: ['admin'] }
]

const visibleMenus = computed(() =>
  menuItems.filter((m) => m.roles.includes(auth.role))
)

const activePath = computed(() => {
  const p = route.path
  if (p.startsWith('/admin/')) return p
  return p === '/' ? '/' : '/' + p.split('/')[1]
})

const currentTitle = computed(() => route.meta.title || '')

const avatarChar = computed(() => (auth.name || '?').slice(0, 1))
const avatarStyle = computed(() => {
  const color = auth.user?.avatar_color || '#3B82F6'
  return { background: `linear-gradient(135deg, ${color}, #6366F1)` }
})

async function onCommand(cmd) {
  if (cmd === 'profile') {
    router.push('/profile')
  } else if (cmd === 'logout') {
    await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning'
    })
    auth.logout()
    router.replace('/login')
  }
}
</script>

<style scoped>
.layout {
  height: 100%;
}

.sidebar {
  background: var(--cm-sidebar);
  display: flex;
  flex-direction: column;
  transition: width 0.2s ease;
  overflow: hidden;
}

.logo {
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  cursor: pointer;
  color: #fff;
  flex-shrink: 0;
  white-space: nowrap;
}

.logo-emoji {
  font-size: 26px;
}

.logo-text {
  font-size: 18px;
  font-weight: 800;
  letter-spacing: 0.5px;
  background: linear-gradient(90deg, #93c5fd, #c7d2fe);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.menu-scroll {
  flex: 1;
}

.side-menu {
  background: transparent;
  --el-menu-bg-color: transparent;
  --el-menu-text-color: #a5b4fc;
  --el-menu-hover-bg-color: rgba(255, 255, 255, 0.08);
  --el-menu-active-color: #ffffff;
  padding: 4px 10px;
}

.side-menu :deep(.el-menu-item) {
  border-radius: 10px;
  margin: 4px 0;
  height: 46px;
  line-height: 46px;
}

.side-menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(135deg, #3b82f6, #6366f1);
  box-shadow: 0 6px 16px rgba(59, 130, 246, 0.35);
}

.menu-icon {
  font-size: 18px;
  margin-right: 10px;
}

.main-container {
  min-width: 0;
}

.header {
  background: #fff;
  box-shadow: 0 1px 8px rgba(30, 41, 59, 0.06);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  z-index: 10;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 14px;
}

.collapse-btn {
  color: #64748b;
  font-size: 18px;
  padding: 6px;
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  padding: 6px 10px;
  border-radius: 12px;
  transition: background 0.2s;
}

.user-chip:hover {
  background: #f1f5f9;
}

.avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 16px;
}

.user-meta {
  line-height: 1.2;
  text-align: left;
}

.user-name {
  font-weight: 600;
  font-size: 14px;
}

.user-role {
  font-size: 12px;
  color: #94a3b8;
}

.caret {
  color: #94a3b8;
}

.content {
  background: var(--cm-bg);
  padding: 0;
  overflow-y: auto;
}

.fade-enter-active {
  transition: opacity 0.2s;
}
.fade-enter-from {
  opacity: 0;
}

/* 页面切换动画 */
.page-enter-active {
  transition: all 0.25s ease;
}
.page-enter-from {
  opacity: 0;
  transform: translateY(10px);
}
</style>
