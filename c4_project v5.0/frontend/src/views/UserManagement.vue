<template>
  <el-card>
    <template #header>
      <div class="between">
        <span>用户与权限</span>
        <el-button type="primary" @click="addUser">新增用户</el-button>
      </div>
    </template>

    <el-form :inline="true" class="mb12">
      <el-form-item label="关键字">
        <el-input v-model="filters.keyword" clearable placeholder="用户名" style="width: 180px" />
      </el-form-item>
      <el-form-item label="角色">
        <el-select v-model="filters.role" clearable style="width: 160px">
          <el-option label="admin" value="admin" />
          <el-option label="analyst" value="analyst" />
          <el-option label="viewer" value="viewer" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="filters.status" clearable style="width: 140px">
          <el-option label="active" value="active" />
          <el-option label="disabled" value="disabled" />
        </el-select>
      </el-form-item>
    </el-form>

    <el-table :data="filteredRows">
      <el-table-column prop="username" label="用户名" />
      <el-table-column prop="role" label="角色" width="120">
        <template #default="{ row }">
          <el-select v-model="row.role" size="small" style="width: 110px" @change="onRoleChange(row)">
            <el-option label="admin" value="admin" />
            <el-option label="analyst" value="analyst" />
            <el-option label="viewer" value="viewer" />
          </el-select>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="row.status === 'active' ? 'success' : 'danger'">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="260">
        <template #default="{ row }">
          <el-button type="primary" link @click="resetPassword(row)">重置密码</el-button>
          <el-button type="warning" link @click="toggleStatus(row)">{{ row.status === 'active' ? '禁用' : '启用' }}</el-button>
          <el-button type="danger" link @click="removeUser(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'

type UserRow = { id: string; username: string; role: 'admin'|'analyst'|'viewer'; status: 'active'|'disabled' }

const rows = ref<UserRow[]>([
  { id: 'u1', username: 'admin', role: 'admin', status: 'active' },
  { id: 'u2', username: 'analyst01', role: 'analyst', status: 'active' },
  { id: 'u3', username: 'viewer01', role: 'viewer', status: 'disabled' },
])

const filters = reactive({ keyword: '', role: '', status: '' })

const filteredRows = computed(() => rows.value.filter(r => {
  const okKw = !filters.keyword || r.username.includes(filters.keyword)
  const okRole = !filters.role || r.role === filters.role
  const okStatus = !filters.status || r.status === filters.status
  return okKw && okRole && okStatus
}))

const onRoleChange = (row: UserRow) => {
  ElMessage.success(`角色已更新: ${row.username} -> ${row.role}`)
}

const resetPassword = (row: UserRow) => {
  ElMessage.success(`已重置密码: ${row.username}`)
}

const toggleStatus = (row: UserRow) => {
  row.status = row.status === 'active' ? 'disabled' : 'active'
  ElMessage.success(`状态已更新: ${row.username} -> ${row.status}`)
}

const removeUser = (id: string) => {
  rows.value = rows.value.filter(r => r.id !== id)
  ElMessage.success('用户已删除')
}

const addUser = () => {
  rows.value.unshift({ id: String(Date.now()), username: `user${rows.value.length + 1}`, role: 'viewer', status: 'active' })
  ElMessage.success('用户已新增（模拟）')
}
</script>

<style scoped>
.between{display:flex;justify-content:space-between}.mb12{margin-bottom:12px}
</style>
