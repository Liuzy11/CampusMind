<template>
  <div class="page-wrap">
    <h2 class="page-title">🗄️ 基础数据管理</h2>

    <el-tabs v-model="activeTab" class="data-tabs" @tab-change="onTab">
      <!-- ================= 食堂 ================= -->
      <el-tab-pane label="🍽️ 食堂" name="canteen">
        <div class="tab-toolbar">
          <el-button type="primary" @click="openCanteen()">➕ 新增食堂</el-button>
        </div>
        <el-table v-loading="loading.canteen" :data="canteens" stripe>
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column prop="name" label="名称" width="160" />
          <el-table-column label="图标" width="90">
            <template #default="{ row }">
              <span class="row-emoji">{{ row.emoji || '🍽️' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="location" label="位置" min-width="150" />
          <el-table-column prop="openTime" label="营业时间" width="140" />
          <el-table-column prop="description" label="简介" min-width="200" show-overflow-tooltip />
          <el-table-column label="操作" width="170" fixed="right">
            <template #default="{ row }">
              <el-button size="small" round @click="openCanteen(row)">编辑</el-button>
              <el-button size="small" round type="danger" @click="removeCanteen(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- ================= 菜品 ================= -->
      <el-tab-pane label="🍱 菜品" name="dish">
        <div class="tab-toolbar">
          <el-select v-model="dishCanteenId" placeholder="选择食堂" style="width: 160px" @change="loadDishes">
            <el-option v-for="c in canteens" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
          <el-button type="primary" :disabled="!dishCanteenId" @click="openDish()">➕ 新增菜品</el-button>
          <el-button :disabled="!dishCanteenId" @click="openWindow()">➕ 新增窗口</el-button>
        </div>
        <el-table v-loading="loading.dish" :data="dishRows" stripe>
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column label="图标" width="80">
            <template #default="{ row }">
              <span class="row-emoji">{{ row.emoji || '🍲' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="name" label="名称" width="150" />
          <el-table-column prop="windowName" label="窗口" width="120" />
          <el-table-column label="价格" width="90">
            <template #default="{ row }">¥{{ Number(row.price).toFixed(1) }}</template>
          </el-table-column>
          <el-table-column label="辣度" width="90">
            <template #default="{ row }">{{ spicyText(row.spicy) }}</template>
          </el-table-column>
          <el-table-column label="评分" width="80">
            <template #default="{ row }">⭐ {{ row.rating ?? '-' }}</template>
          </el-table-column>
          <el-table-column label="点赞/销量" width="110">
            <template #default="{ row }">❤️{{ row.likes ?? 0 }} / {{ row.sales ?? 0 }}</template>
          </el-table-column>
          <el-table-column prop="tags" label="标签" min-width="130" show-overflow-tooltip />
          <el-table-column label="操作" width="170" fixed="right">
            <template #default="{ row }">
              <el-button size="small" round @click="openDish(row)">编辑</el-button>
              <el-button size="small" round type="danger" @click="removeDish(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <!-- 窗口管理 -->
        <div class="window-section">
          <div class="window-title">🪟 窗口列表</div>
          <div class="window-chips">
            <el-tag
              v-for="w in windows"
              :key="w.windowId"
              closable
              effect="plain"
              size="large"
              class="window-chip"
              @close="removeWindow(w)"
            >
              {{ w.windowName }}（{{ w.category || '未分类' }}）
            </el-tag>
            <el-empty v-if="!windows.length" description="该食堂暂无窗口" :image-size="60" />
          </div>
        </div>
      </el-tab-pane>

      <!-- ================= 教室 ================= -->
      <el-tab-pane label="🏫 教室" name="classroom">
        <div class="tab-toolbar">
          <el-button type="primary" @click="openClassroom()">➕ 新增教室</el-button>
        </div>
        <el-table v-loading="loading.classroom" :data="classrooms" stripe>
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column prop="name" label="教室名" width="140" />
          <el-table-column prop="buildingName" label="教学楼" width="150" />
          <el-table-column prop="capacity" label="容量" width="90" />
          <el-table-column label="空调" width="90">
            <template #default="{ row }">{{ row.hasAc ? '❄️ 有' : '—' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'danger' : 'success'" effect="light" round size="small">
                {{ row.status === 1 ? '维护中' : '可用' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="170" fixed="right">
            <template #default="{ row }">
              <el-button size="small" round @click="openClassroom(row)">编辑</el-button>
              <el-button size="small" round type="danger" @click="removeClassroom(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- ================= 课程 ================= -->
      <el-tab-pane label="📅 课程" name="course">
        <div class="tab-toolbar">
          <el-button type="primary" @click="openCourse()">➕ 新增课程</el-button>
        </div>
        <el-table v-loading="loading.course" :data="courses" stripe>
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column prop="name" label="课程名" width="160" />
          <el-table-column prop="teacherName" label="教师" width="110" />
          <el-table-column prop="className" label="班级" width="110" />
          <el-table-column prop="classroomName" label="教室" width="130" />
          <el-table-column label="时间" width="150">
            <template #default="{ row }">周{{ WEEK_NAMES[Number(row.dayOfWeek) - 1] }} 第{{ row.startSection }}-{{ row.endSection }}节</template>
          </el-table-column>
          <el-table-column prop="weeks" label="周次" width="90" />
          <el-table-column label="颜色" width="80">
            <template #default="{ row }">
              <span class="color-dot" :style="{ background: row.color || '#3B82F6' }"></span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="170" fixed="right">
            <template #default="{ row }">
              <el-button size="small" round @click="openCourse(row)">编辑</el-button>
              <el-button size="small" round type="danger" @click="removeCourse(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <!-- ===== 弹窗 ===== -->
    <!-- 食堂 -->
    <el-dialog v-model="dlg.canteen" :title="canteenForm.id ? '编辑食堂' : '新增食堂'" width="460px">
      <el-form :model="canteenForm" label-width="80px">
        <el-form-item label="名称" required>
          <el-input v-model="canteenForm.name" placeholder="如：第一食堂" />
        </el-form-item>
        <el-form-item label="图标">
          <el-input v-model="canteenForm.emoji" placeholder="如 🍜" style="width: 120px" />
        </el-form-item>
        <el-form-item label="位置">
          <el-input v-model="canteenForm.location" />
        </el-form-item>
        <el-form-item label="营业时间">
          <el-input v-model="canteenForm.openTime" placeholder="如 06:30-21:00" />
        </el-form-item>
        <el-form-item label="简介">
          <el-input v-model="canteenForm.description" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg.canteen = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveCanteen">保存</el-button>
      </template>
    </el-dialog>

    <!-- 窗口 -->
    <el-dialog v-model="dlg.window" title="新增窗口" width="420px">
      <el-form :model="windowForm" label-width="80px">
        <el-form-item label="窗口名" required>
          <el-input v-model="windowForm.name" placeholder="如：2号窗口·麻辣香锅" />
        </el-form-item>
        <el-form-item label="分类">
          <el-input v-model="windowForm.category" placeholder="如：川菜 / 面食" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg.window = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveWindow">保存</el-button>
      </template>
    </el-dialog>

    <!-- 菜品 -->
    <el-dialog v-model="dlg.dish" :title="dishForm.id ? '编辑菜品' : '新增菜品'" width="500px">
      <el-form :model="dishForm" label-width="80px">
        <el-form-item label="名称" required>
          <el-input v-model="dishForm.name" />
        </el-form-item>
        <el-form-item label="所属窗口" required>
          <el-select v-model="dishForm.windowId" style="width: 100%">
            <el-option v-for="w in windows" :key="w.windowId" :label="w.windowName" :value="w.windowId" />
          </el-select>
        </el-form-item>
        <el-form-item label="价格" required>
          <el-input-number v-model="dishForm.price" :min="0" :max="100" :precision="1" />
        </el-form-item>
        <el-form-item label="图标">
          <el-input v-model="dishForm.emoji" placeholder="如 🍗" style="width: 120px" />
        </el-form-item>
        <el-form-item label="辣度">
          <el-select v-model="dishForm.spicy" style="width: 100%">
            <el-option label="🌶 不辣" :value="0" />
            <el-option label="🌶 微辣" :value="1" />
            <el-option label="🌶🌶 中辣" :value="2" />
            <el-option label="🌶🌶🌶 特辣" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="标签">
          <el-input v-model="dishForm.tags" placeholder="逗号分隔，如：招牌,人气,微辣" />
        </el-form-item>
        <el-form-item label="评分">
          <el-input-number v-model="dishForm.rating" :min="0" :max="5" :precision="1" />
        </el-form-item>
        <el-form-item label="简介">
          <el-input v-model="dishForm.description" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg.dish = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveDish">保存</el-button>
      </template>
    </el-dialog>

    <!-- 教室 -->
    <el-dialog v-model="dlg.classroom" :title="classroomForm.id ? '编辑教室' : '新增教室'" width="460px">
      <el-form :model="classroomForm" label-width="80px">
        <el-form-item label="教学楼" required>
          <el-select v-model="classroomForm.buildingId" style="width: 100%">
            <el-option v-for="b in buildings" :key="b.id" :label="b.name" :value="b.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="教室名" required>
          <el-input v-model="classroomForm.name" placeholder="如 101" />
        </el-form-item>
        <el-form-item label="容量" required>
          <el-input-number v-model="classroomForm.capacity" :min="1" :max="500" />
        </el-form-item>
        <el-form-item label="空调">
          <el-switch v-model="classroomForm.hasAc" active-text="有" inactive-text="无" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="classroomForm.status" :active-value="1" :inactive-value="0" active-text="可用" inactive-text="维护" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg.classroom = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveClassroom">保存</el-button>
      </template>
    </el-dialog>

    <!-- 课程 -->
    <el-dialog v-model="dlg.course" :title="courseForm.id ? '编辑课程' : '新增课程'" width="520px">
      <el-form :model="courseForm" label-width="90px">
        <el-form-item label="课程名" required>
          <el-input v-model="courseForm.name" />
        </el-form-item>
        <el-form-item label="教师" required>
          <el-select v-model="courseForm.teacherId" style="width: 100%">
            <el-option v-for="t in teachers" :key="t.id" :label="t.name" :value="t.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="班级" required>
          <el-input v-model="courseForm.className" placeholder="如 计244" />
        </el-form-item>
        <el-form-item label="教室">
          <el-select v-model="courseForm.classroomId" clearable style="width: 100%">
            <el-option
              v-for="c in classrooms"
              :key="c.id"
              :label="`${c.buildingName} ${c.name}`"
              :value="c.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="星期" required>
          <el-select v-model="courseForm.dayOfWeek" style="width: 100%">
            <el-option v-for="(d, i) in WEEK_NAMES" :key="i" :label="d" :value="i + 1" />
          </el-select>
        </el-form-item>
        <el-form-item label="节次" required>
          <el-input-number v-model="courseForm.startSection" :min="1" :max="8" />
          <span class="sep">-</span>
          <el-input-number v-model="courseForm.endSection" :min="1" :max="8" />
        </el-form-item>
        <el-form-item label="周次" required>
          <el-input v-model="courseForm.weeks" placeholder="如 1-16 或 1-8,10-16" />
        </el-form-item>
        <el-form-item label="颜色">
          <div class="color-picker">
            <span
              v-for="c in COLOR_OPTIONS"
              :key="c"
              class="color-option"
              :class="{ active: courseForm.color === c }"
              :style="{ background: c }"
              @click="courseForm.color = c"
            ></span>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg.course = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveCourse">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getCanteens,
  createCanteen,
  updateCanteen,
  deleteCanteen,
  getCanteenDishes,
  createDish,
  updateDish,
  deleteDish,
  createWindow,
  deleteWindow,
  getBuildings,
  getStudyClassrooms,
  getAdminClassrooms,
  createClassroom,
  updateClassroom,
  deleteClassroom,
  getAllCourses,
  createCourse,
  updateCourse,
  deleteCourse,
  getAdminUsers
} from '../api'
import { WEEK_NAMES, spicyText } from '../utils'

const activeTab = ref('canteen')
const loading = reactive({ canteen: true, dish: false, classroom: true, course: true })
const saving = ref(false)
const dlg = reactive({ canteen: false, window: false, dish: false, classroom: false, course: false })

const COLOR_OPTIONS = ['#3B82F6', '#6366F1', '#10B981', '#F59E0B', '#EF4444', '#8B5CF6', '#EC4899', '#14B8A6']

/* ---- 食堂 ---- */
const canteens = ref([])
const canteenForm = reactive({ id: null, name: '', emoji: '', location: '', openTime: '', description: '' })

/* ---- 菜品/窗口 ---- */
const dishCanteenId = ref(null)
const dishRows = ref([])
const windows = ref([])
const dishForm = reactive({
  id: null,
  name: '',
  windowId: null,
  price: 10,
  emoji: '',
  spicy: 0,
  tags: '',
  rating: 4.5,
  description: ''
})
const windowForm = reactive({ name: '', category: '' })

/* ---- 教室 ---- */
const buildings = ref([])
const classrooms = ref([])
const classroomForm = reactive({ id: null, buildingId: null, name: '', capacity: 60, hasAc: true, status: 0 })

/* ---- 课程 ---- */
const courses = ref([])
const teachers = ref([])
const courseForm = reactive({
  id: null,
  name: '',
  teacherId: null,
  className: '',
  classroomId: null,
  dayOfWeek: 1,
  startSection: 1,
  endSection: 2,
  weeks: '1-16',
  color: '#3B82F6'
})

/* ---------- 加载 ---------- */
async function loadCanteens() {
  loading.canteen = true
  try {
    canteens.value = (await getCanteens()) || []
    if (!dishCanteenId.value && canteens.value.length) dishCanteenId.value = canteens.value[0].id
  } finally {
    loading.canteen = false
  }
}

async function loadDishes() {
  if (!dishCanteenId.value) return
  loading.dish = true
  try {
    const data = (await getCanteenDishes(dishCanteenId.value)) || []
    windows.value = data.map((w) => ({ windowId: w.windowId, windowName: w.windowName, category: w.category }))
    dishRows.value = data.flatMap((w) =>
      (w.dishes || []).map((d) => ({ ...d, windowId: w.windowId, windowName: w.windowName }))
    )
  } finally {
    loading.dish = false
  }
}

async function loadClassrooms() {
  loading.classroom = true
  try {
    // 契约未定义管理端教室列表路径：优先 /classrooms，回退 /study/classrooms
    try {
      classrooms.value = (await getAdminClassrooms()) || []
    } catch (e) {
      classrooms.value =
        (await getStudyClassrooms({ date: new Date().toISOString().slice(0, 10) })) || []
    }
    classrooms.value = classrooms.value.map((c) => ({ ...c, buildingId: c.buildingId || c.buildingName }))
  } finally {
    loading.classroom = false
  }
}

async function loadCourses() {
  loading.course = true
  try {
    courses.value = (await getAllCourses()) || []
  } finally {
    loading.course = false
  }
}

async function loadTeachers() {
  try {
    teachers.value = (await getAdminUsers({ role: 'teacher' })) || []
  } catch (e) {
    teachers.value = []
  }
}

/* ---------- 食堂 ---------- */
function openCanteen(row) {
  Object.assign(canteenForm, row
    ? { id: row.id, name: row.name, emoji: row.emoji || '', location: row.location || '', openTime: row.openTime || '', description: row.description || '' }
    : { id: null, name: '', emoji: '', location: '', openTime: '', description: '' })
  dlg.canteen = true
}

async function saveCanteen() {
  if (!canteenForm.name.trim()) return ElMessage.warning('请输入食堂名称')
  saving.value = true
  try {
    if (canteenForm.id) await updateCanteen(canteenForm.id, { ...canteenForm })
    else await createCanteen({ ...canteenForm })
    ElMessage.success('保存成功 ✅')
    dlg.canteen = false
    loadCanteens()
  } finally {
    saving.value = false
  }
}

async function removeCanteen(row) {
  await ElMessageBox.confirm(`确定删除食堂「${row.name}」吗？其下窗口与菜品可能受影响`, '提示', { type: 'warning' })
  try {
    await deleteCanteen(row.id)
    ElMessage.success('已删除')
    loadCanteens()
  } catch (e) {}
}

/* ---------- 窗口 ---------- */
function openWindow() {
  Object.assign(windowForm, { name: '', category: '' })
  dlg.window = true
}

async function saveWindow() {
  if (!windowForm.name.trim()) return ElMessage.warning('请输入窗口名')
  saving.value = true
  try {
    await createWindow({ canteenId: dishCanteenId.value, ...windowForm })
    ElMessage.success('窗口创建成功 ✅')
    dlg.window = false
    loadDishes()
  } finally {
    saving.value = false
  }
}

async function removeWindow(w) {
  await ElMessageBox.confirm(`确定删除窗口「${w.windowName}」吗？`, '提示', { type: 'warning' })
  try {
    await deleteWindow(w.windowId)
    ElMessage.success('已删除')
    loadDishes()
  } catch (e) {}
}

/* ---------- 菜品 ---------- */
function openDish(row) {
  Object.assign(dishForm, row
    ? {
        id: row.id,
        name: row.name,
        windowId: row.windowId,
        price: Number(row.price),
        emoji: row.emoji || '',
        spicy: row.spicy ?? 0,
        tags: row.tags || '',
        rating: Number(row.rating ?? 0),
        description: row.description || ''
      }
    : { id: null, name: '', windowId: windows.value[0]?.windowId || null, price: 10, emoji: '', spicy: 0, tags: '', rating: 4.5, description: '' })
  dlg.dish = true
}

async function saveDish() {
  if (!dishForm.name.trim()) return ElMessage.warning('请输入菜品名称')
  if (!dishForm.windowId) return ElMessage.warning('请选择所属窗口')
  saving.value = true
  try {
    const payload = { ...dishForm }
    if (dishForm.id) await updateDish(dishForm.id, payload)
    else await createDish(payload)
    ElMessage.success('保存成功 ✅')
    dlg.dish = false
    loadDishes()
  } finally {
    saving.value = false
  }
}

async function removeDish(row) {
  await ElMessageBox.confirm(`确定删除菜品「${row.name}」吗？`, '提示', { type: 'warning' })
  try {
    await deleteDish(row.id)
    ElMessage.success('已删除')
    loadDishes()
  } catch (e) {}
}

/* ---------- 教室 ---------- */
function openClassroom(row) {
  const bid = buildings.value[0]?.id
  Object.assign(classroomForm, row
    ? {
        id: row.id,
        buildingId: row.buildingId ?? row.buildingName,
        name: row.name,
        capacity: row.capacity,
        hasAc: !!row.hasAc,
        status: row.status ?? 0
      }
    : { id: null, buildingId: bid || null, name: '', capacity: 60, hasAc: true, status: 0 })
  dlg.classroom = true
}

async function saveClassroom() {
  if (!classroomForm.buildingId) return ElMessage.warning('请选择教学楼')
  if (!classroomForm.name.trim()) return ElMessage.warning('请输入教室名')
  saving.value = true
  try {
    const payload = { ...classroomForm }
    if (classroomForm.id) await updateClassroom(classroomForm.id, payload)
    else await createClassroom(payload)
    ElMessage.success('保存成功 ✅')
    dlg.classroom = false
    loadClassrooms()
  } finally {
    saving.value = false
  }
}

async function removeClassroom(row) {
  await ElMessageBox.confirm(`确定删除教室「${row.name}」吗？`, '提示', { type: 'warning' })
  try {
    await deleteClassroom(row.id)
    ElMessage.success('已删除')
    loadClassrooms()
  } catch (e) {}
}

/* ---------- 课程 ---------- */
function openCourse(row) {
  Object.assign(courseForm, row
    ? {
        id: row.id,
        name: row.name,
        teacherId: row.teacherId ?? row.teacherName,
        className: row.className,
        classroomId: row.classroomId ?? row.classroomName,
        dayOfWeek: Number(row.dayOfWeek),
        startSection: Number(row.startSection),
        endSection: Number(row.endSection),
        weeks: row.weeks || '1-16',
        color: row.color || '#3B82F6'
      }
    : { id: null, name: '', teacherId: null, className: '', classroomId: null, dayOfWeek: 1, startSection: 1, endSection: 2, weeks: '1-16', color: '#3B82F6' })
  dlg.course = true
}

async function saveCourse() {
  if (!courseForm.name.trim()) return ElMessage.warning('请输入课程名')
  if (!courseForm.teacherId) return ElMessage.warning('请选择教师')
  if (!courseForm.className.trim()) return ElMessage.warning('请输入班级')
  if (courseForm.endSection < courseForm.startSection) return ElMessage.warning('结束节次不能早于开始节次')
  saving.value = true
  try {
    const payload = { ...courseForm }
    if (courseForm.id) await updateCourse(courseForm.id, payload)
    else await createCourse(payload)
    ElMessage.success('保存成功 ✅')
    dlg.course = false
    loadCourses()
  } finally {
    saving.value = false
  }
}

async function removeCourse(row) {
  await ElMessageBox.confirm(`确定删除课程「${row.name}」吗？`, '提示', { type: 'warning' })
  try {
    await deleteCourse(row.id)
    ElMessage.success('已删除')
    loadCourses()
  } catch (e) {}
}

function onTab(name) {
  if (name === 'dish' && !dishRows.value.length) loadDishes()
}

onMounted(async () => {
  const safe = (p) => p.catch(() => null)
  await Promise.all([
    loadCanteens().then(() => loadDishes()),
    safe(getBuildings()).then((d) => {
      buildings.value = d || []
      return loadClassrooms()
    }),
    loadCourses(),
    loadTeachers()
  ])
})
</script>

<style scoped>
.tab-toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 14px;
  flex-wrap: wrap;
}

.row-emoji {
  font-size: 22px;
}

.color-dot {
  display: inline-block;
  width: 18px;
  height: 18px;
  border-radius: 6px;
}

.window-section {
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px dashed #eef1f6;
}

.window-title {
  font-weight: 700;
  margin-bottom: 10px;
  color: #475569;
}

.window-chips {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.window-chip {
  font-size: 13px;
}

.sep {
  margin: 0 8px;
  color: #94a3b8;
}

.color-picker {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.color-option {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  cursor: pointer;
  transition: transform 0.15s;
}

.color-option:hover {
  transform: scale(1.15);
}

.color-option.active {
  outline: 3px solid #c7d2fe;
}
</style>
