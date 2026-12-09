import { createRouter, createWebHistory } from 'vue-router'

const APP_NAME = 'CampusMind 校园智能生活服务平台'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('../views/Register.vue'),
    meta: { public: true, title: '注册' }
  },
  {
    path: '/',
    component: () => import('../layout/MainLayout.vue'),
    children: [
      {
        path: '',
        name: 'Dashboard',
        component: () => import('../views/Dashboard.vue'),
        meta: { title: '工作台' }
      },
      {
        path: 'schedule',
        name: 'Schedule',
        component: () => import('../views/Schedule.vue'),
        meta: { title: '智能课表' }
      },
      {
        path: 'canteen',
        name: 'Canteen',
        component: () => import('../views/Canteen.vue'),
        meta: { title: '智慧食堂' }
      },
      {
        path: 'activities',
        name: 'Activities',
        component: () => import('../views/Activities.vue'),
        meta: { title: '校园活动' }
      },
      {
        path: 'study',
        name: 'Study',
        component: () => import('../views/Study.vue'),
        meta: { title: '自习管理' }
      },
      {
        path: 'help',
        name: 'Help',
        component: () => import('../views/Help.vue'),
        meta: { title: '校园互助' }
      },
      {
        path: 'affairs',
        name: 'Affairs',
        component: () => import('../views/Affairs.vue'),
        meta: { title: '学生事务' }
      },
      {
        path: 'assistant',
        name: 'Assistant',
        component: () => import('../views/Assistant.vue'),
        meta: { title: 'AI助手' }
      },
      {
        path: 'admin-dashboard',
        name: 'AdminDashboard',
        component: () => import('../views/AdminDashboard.vue'),
        meta: { title: '管理驾驶舱' }
      },
      {
        path: 'admin/users',
        name: 'AdminUsers',
        component: () => import('../views/AdminUsers.vue'),
        meta: { title: '用户管理' }
      },
      {
        path: 'admin/notices',
        name: 'AdminNotices',
        component: () => import('../views/AdminNotices.vue'),
        meta: { title: '公告管理' }
      },
      {
        path: 'admin/data',
        name: 'AdminData',
        component: () => import('../views/AdminData.vue'),
        meta: { title: '基础数据' }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('../views/Profile.vue'),
        meta: { title: '个人中心' }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 全局守卫：除 public 页面外均需登录
router.beforeEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} - ${APP_NAME}` : APP_NAME
  const token = localStorage.getItem('cm_token')
  if (!to.meta.public && !token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.public && token && (to.path === '/login' || to.path === '/register')) {
    return { path: '/' }
  }
  return true
})

export default router
