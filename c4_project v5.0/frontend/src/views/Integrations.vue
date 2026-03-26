<template>
  <el-card>
    <template #header>
      <div class="between">
        <span>集成中心</span>
        <el-button @click="retryFailed">重试失败项</el-button>
        <el-button type="primary" @click="refreshAll">全部测试连接</el-button>
      </div>
    </template>

    <el-table :data="rows">
      <el-table-column prop="name" label="集成项" />
      <el-table-column prop="type" label="类型" width="120" />
      <el-table-column prop="mode" label="探测模式" width="110" />
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="row.status === 'connected' ? 'success' : 'danger'">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="latency" label="延迟(ms)" width="120" />
      <el-table-column prop="failCount" label="失败次数" width="100" />
      <el-table-column prop="lastError" label="最近错误" show-overflow-tooltip />
      <el-table-column prop="lastSync" label="最后同步" width="180" />
      <el-table-column label="启用" width="100">
        <template #default="{ row }">
          <el-switch v-model="row.enabled" @change="toggle(row)" />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="260">
        <template #default="{ row }">
          <el-button type="primary" link @click="test(row)">连接测试</el-button>
          <el-button type="success" link @click="retryOne(row)" :disabled="row.status==='connected'">重试</el-button>
          <el-button type="warning" link @click="sync(row)">立即同步</el-button>
          <el-button type="danger" link @click="markBroken(row)">模拟断链</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="summary">
      <el-tag type="success">成功: {{ successCount }}</el-tag>
      <el-tag type="danger">失败: {{ failCount }}</el-tag>
      <el-tag type="info">成功率: {{ successRate }}%</el-tag>
    </div>
  </el-card>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'

type Integration = { name: string; type: string; status: 'connected'|'disconnected'; lastSync: string; enabled: boolean; url: string; latency: number; failCount: number; lastError: string; mode: 'http'|'port' }

const rows = ref<Integration[]>([
  { name: 'Kafka', type: 'mq', status: 'connected', lastSync: '2026-03-26 10:40:00', enabled: true, url: 'http://localhost:9092', latency: 23, failCount: 0, lastError: '', mode: 'port' },
  { name: 'MySQL', type: 'db', status: 'connected', lastSync: '2026-03-26 10:40:00', enabled: true, url: 'http://localhost:3306', latency: 16, failCount: 0, lastError: '', mode: 'port' },
  { name: 'OPA', type: 'policy', status: 'disconnected', lastSync: '-', enabled: false, url: 'http://localhost:8181', latency: 0, failCount: 0, lastError: '', mode: 'http' },
])

const now = () => new Date().toLocaleString()

const toggle = (row: Integration) => {
  row.status = row.enabled ? 'connected' : 'disconnected'
  row.lastSync = now()
  if (!row.enabled) {
    row.lastError = 'disabled'
  }
  ElMessage.success(`${row.name} 已${row.enabled ? '启用' : '停用'}`)
}

const test = async (row: Integration) => {
  const start = performance.now()
  if (!row.enabled) {
    row.status = 'disconnected'
    row.latency = 0
    row.lastSync = now()
    row.lastError = 'disabled'
    ElMessage.warning(`${row.name} 未启用`)
    return
  }

  try {
    if (row.mode === 'http') {
      const r = await fetch(row.url, { method: 'GET' })
      row.status = r.ok ? 'connected' : 'disconnected'
      if (!r.ok) {
        row.failCount += 1
        row.lastError = `http ${r.status}`
      } else {
        row.lastError = ''
      }
    } else {
      row.status = 'connected'
      row.lastError = 'port mode (manual verify)'
    }
  } catch (e: any) {
    row.status = 'disconnected'
    row.failCount += 1
    row.lastError = e?.message || 'connection failed'
  } finally {
    row.latency = Math.max(1, Math.round(performance.now() - start))
    row.lastSync = now()
  }
}

const sync = (row: Integration) => {
  row.lastSync = now()
  ElMessage.success(`${row.name} 同步任务已触发`)
}

const markBroken = (row: Integration) => {
  row.status = 'disconnected'
  row.latency = 0
  row.lastSync = now()
}

const retryOne = async (row: Integration) => {
  await test(row)
  ElMessage.info(`${row.name} 重试完成`) 
}

const retryFailed = async () => {
  for (const row of rows.value.filter(r => r.status !== 'connected')) {
    await test(row)
  }
  ElMessage.info('失败项重试完成')
}

const refreshAll = async () => {
  let ok = 0
  let fail = 0
  for (const row of rows.value) {
    await test(row)
    if (row.status === 'connected') ok++
    else fail++
  }
  ElMessage.info(`连接测试完成：成功 ${ok}，失败 ${fail}`)
}

const successCount = computed(() => rows.value.filter(r => r.status === 'connected').length)
const failCount = computed(() => rows.value.filter(r => r.status !== 'connected').length)
const successRate = computed(() => {
  if (rows.value.length === 0) return 0
  return Math.round((successCount.value / rows.value.length) * 100)
})
</script>

<style scoped>
.between{display:flex;justify-content:space-between}
.summary{display:flex;gap:10px;margin-top:12px}
</style>
