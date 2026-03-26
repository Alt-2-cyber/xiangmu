<template>
  <el-card>
    <template #header>
      <div class="between">
        <span>API Keys</span>
        <el-button type="primary" @click="createKey">创建Key</el-button>
      </div>
    </template>

    <el-table :data="rows">
      <el-table-column prop="name" label="名称" />
      <el-table-column prop="key" label="Key" show-overflow-tooltip />
      <el-table-column prop="scope" label="权限" />
      <el-table-column prop="status" label="状态" width="100" />
      <el-table-column prop="expiresAt" label="过期时间" width="180" />
      <el-table-column label="操作" width="220">
        <template #default="{ row }">
          <el-button type="primary" link @click="copyKey(row.key)">复制</el-button>
          <el-button type="warning" link @click="toggle(row)">{{ row.status === 'enabled' ? '禁用' : '启用' }}</el-button>
          <el-button type="danger" link @click="remove(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'

type K = { id: string; name: string; key: string; scope: string; status: 'enabled'|'disabled'; expiresAt: string }
const rows = ref<K[]>([
  { id: 'k1', name: 'frontend-dev', key: 'sk_live_xxx...123', scope: 'read:alerts', status: 'enabled', expiresAt: '2026-06-30 00:00:00' },
])

const randomKey = () => `sk_live_${Math.random().toString(36).slice(2, 10)}...${Math.random().toString(36).slice(2, 6)}`

const createKey = () => {
  rows.value.unshift({ id: String(Date.now()), name: `service-${rows.value.length+1}`, key: randomKey(), scope: 'read:alerts,read:reports', status: 'enabled', expiresAt: '2026-12-31 00:00:00' })
  ElMessage.success('Key 创建成功（模拟）')
}

const copyKey = async (k: string) => {
  try {
    await navigator.clipboard.writeText(k)
    ElMessage.success('已复制')
  } catch {
    ElMessage.error('复制失败')
  }
}

const toggle = (row: K) => {
  row.status = row.status === 'enabled' ? 'disabled' : 'enabled'
  ElMessage.success(`已${row.status === 'enabled' ? '启用' : '禁用'}`)
}

const remove = (id: string) => {
  rows.value = rows.value.filter(r => r.id !== id)
  ElMessage.success('已删除')
}
</script>

<style scoped>
.between{display:flex;justify-content:space-between}
</style>
