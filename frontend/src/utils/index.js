/* ===== 通用工具函数 ===== */

/** 后端时间戳字符串转可读格式 (兼容 "2026-12-08T10:00:00" 与 "2026-12-08 10:00:00") */
export function fmtTime(s) {
  if (!s) return '-'
  return String(s).replace('T', ' ').slice(0, 16)
}

export function fmtDate(s) {
  if (!s) return '-'
  return String(s).slice(0, 10)
}

/** 拥挤等级 (1-5) → 徽章文本 */
export function crowdingText(level) {
  const lv = Number(level) || 1
  if (lv <= 2) return '🟢 舒适'
  if (lv === 3) return '🟡 一般'
  if (lv === 4) return '🟠 拥挤'
  return '🔴 爆满'
}

/** 拥挤等级 → 标签类型 */
export function crowdingTagType(level) {
  const lv = Number(level) || 1
  if (lv <= 2) return 'success'
  if (lv === 3) return 'warning'
  if (lv === 4) return 'warning'
  return 'danger'
}

/** 拥挤等级 → 热力颜色 */
export function crowdingColor(level) {
  const lv = Number(level) || 1
  const map = { 1: '#10b981', 2: '#a3e635', 3: '#f59e0b', 4: '#f97316', 5: '#ef4444' }
  return map[lv] || map[1]
}

/** 周几数字 → 中文 */
export const WEEK_NAMES = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']

/** 时段编号 → 文本 */
export const SLOT_NAMES = {
  1: '08:00-10:00',
  2: '10:00-12:00',
  3: '14:00-16:00',
  4: '16:00-18:00'
}

export function slotName(slot) {
  return SLOT_NAMES[slot] || `时段${slot}`
}

/** 角色 → 中文 */
export const ROLE_NAMES = {
  student: '学生',
  teacher: '教师',
  cadre: '干部',
  admin: '管理员'
}

export function roleName(role) {
  return ROLE_NAMES[role] || role || '-'
}

export function roleTagType(role) {
  return { admin: 'danger', cadre: 'warning', teacher: 'primary', student: 'success' }[role] || 'info'
}

/** 报修/工单状态 */
export const REPAIR_STATUS = { 0: '待受理', 1: '处理中', 2: '已完成' }
export const BOOKING_STATUS = { 0: '已预约', 1: '已签到', 2: '已取消' }
export const ACTIVITY_STATUS = { 0: '报名中', 1: '已结束', 2: '已取消' }
export const POST_STATUS = { 0: '进行中', 1: '已解决' }

/** 判断当前周是否在 weeks 表达式内 (如 "1-16" 或 "1-8,10-16") */
export function inWeeks(weeks, weekNo) {
  if (!weeks) return true
  const parts = String(weeks).split(',')
  return parts.some((p) => {
    const m = p.trim().split('-')
    if (m.length === 2) {
      const a = Number(m[0])
      const b = Number(m[1])
      return weekNo >= a && weekNo <= b
    }
    return Number(p.trim()) === weekNo
  })
}

/** 按学期起始日 (周一) 计算第几周 */
export const SEMESTER_START = '2026-09-07'

export function currentWeekNo(date = new Date()) {
  const start = new Date(SEMESTER_START + 'T00:00:00')
  const d = new Date(date)
  d.setHours(0, 0, 0, 0)
  const diff = Math.floor((d - start) / 86400000)
  const wk = Math.floor(diff / 7) + 1
  return Math.max(1, Math.min(wk, 20))
}

/** 问候语 */
export function greeting() {
  const h = new Date().getHours()
  if (h < 6) return '夜深了'
  if (h < 9) return '早上好'
  if (h < 12) return '上午好'
  if (h < 14) return '中午好'
  if (h < 18) return '下午好'
  return '晚上好'
}

/** 今日日期文本 */
export function todayText() {
  const d = new Date()
  const wd = ['日', '一', '二', '三', '四', '五', '六'][d.getDay()]
  return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日 星期${wd}`
}

/** 辣度 → 🌶 */
export function spicyText(n) {
  return '🌶'.repeat(Number(n) || 0)
}
