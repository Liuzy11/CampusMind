<template>
  <div class="page-wrap">
    <h2 class="page-title">👥 用户管理</h2>

    <div class="cm-card">
      <div class="toolbar">
        <el-input
          v-model="keyword"
          placeholder="搜索用户名 / 姓名 / 学号..."
          clearable
          style="width: 280px"
          @keyup.enter="load"
          @clear="load"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="role" placeholder="全部角色" clearable style="width: 150px" @change="load">
          <el-option label="学生" value="student" />
          <el-option label="教师" value="teacher" />
          <el-option label="干部" value="cadre" />
          <el-option label="管理员" value="admin" />
        </el-select>
        <el-button type="primary" @click="load">🔍 查询</el-button>
      </div>

      <el-table v-loading="loading" :data="users" stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="username" label="用户名" width="140" />
        <el-table-column prop="name" label="姓名" width="110" />
        <el-table-column label="角色" width="100">
          <template #default="{ row }">
            <el-tag :type="roleTagType(row.role)" effect="light" round size="small">
              {{ roleName(row.role) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="major" label="专业" min-width="120" show-overflow-tooltip />
        <el-table-column prop="class_name" label="班级" width="110" />
        <el-table-column prop="dorm" label="宿舍" width="100" />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column label="注册时间" width="160">
          <template #default="{ row }">{{ fmtTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="120" fixed="right">
          <template #default="{ row }">
            <el-switch
              :model-value="row.status === 1"
              :loading="switchingId === row.id"
              active-text="启用"
              inactive-text="禁用"
              inline-prompt
              @change="(val) => toggleStatus(row, val)"
            />
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getAdminUsers, updateUserStatus } from '../api'
import { fmtTime, roleName, roleTagType } from '../utils'

const users = ref([])
const keyword = ref('')
const role = ref('')
const loading = ref(true)
const switchingId = ref(null)

async function load() {
  loading.value = true
  try {
    users.value =
      (await getAdminUsers({
        keyword: keyword.value || undefined,
        role: role.value || undefined
      })) || []
  } finally {
    loading.value = false
  }
}

async function toggleStatus(row, val) {
  switchingId.value = row.id
  try {
    await updateUserStatus(row.id, val ? 1 : 0)
    row.status = val ? 1 : 0
    ElMessage.success(val ? `已启用用户「${row.name}」` : `已禁用用户「${row.name}」`)
  } finally {
    switchingId.value = null
  }
}

onMounted(load)
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}
</style>
