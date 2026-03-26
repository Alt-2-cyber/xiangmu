<template>
  <el-card>
    <template #header>
      <div class="between">
        <span>服务健康检查</span>
        <div>
          <el-button @click="sortByLatency">按延迟排序</el-button>
          <el-button @click="retryFailed">重试失败项</el-button>
          <el-button type="primary" @click="checkAll">全部探活</el-button>
        </div>
      </div>
    </template>

    <el-table :data="rows">
      <el-table-column prop="service" label="服务" />
      <el-table-column prop="url" label="URL" show-overflow-tooltip />
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="row.status === 'UP' ? 'success' : 'danger'">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="latency" label="延迟(ms)" width="120" />
      <el-table-column prop="retry" label="重试次数" width="100" />
      <el-table-column prop="checkedAt" label="最近检查" width="180" />
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button type="primary" link @click="checkOne(row)">探活</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup lang="ts">
import { ref } from 'vue'

type Item = { service: string; url: string; status: 'UP' | 'DOWN'; latency: number; checkedAt: string; retry: number }

const rows = ref<Item[]>([
  { service: 'gateway', url: 'http://localhost:8080/actuator/health', status: 'UP', latency: 32, checkedAt: '-', retry: 0 },
  { service: 'attack-automation', url: 'http://localhost:8081/actuator/health', status: 'UP', latency: 45, checkedAt: '-', retry: 0 },
  { service: 'policy-manager', url: 'http://localhost:8082/actuator/health', status: 'UP', latency: 28, checkedAt: '-', retry: 0 },
  { service: 'blockchain-service', url: 'http://localhost:8083/actuator/health', status: 'UP', latency: 41, checkedAt: '-', retry: 0 },
  { service: 'alert-service', url: 'http://localhost:8084/actuator/health', status: 'UP', latency: 30, checkedAt: '-', retry: 0 },
])

const now = () => new Date().toLocaleString()

const checkOne = async (row: Item) => {
  const start = performance.now()
  try {
    const res = await fetch(row.url)
    const json = await res.json()
    row.status = json?.status === 'UP' ? 'UP' : 'DOWN'
  } catch {
    row.status = 'DOWN'
    row.retry += 1
  } finally {
    row.latency = Math.max(1, Math.round(performance.now() - start))
    row.checkedAt = now()
  }
}

const checkAll = async () => {
  for (const row of rows.value) await checkOne(row)
}

const retryFailed = async () => {
  for (const row of rows.value.filter(r => r.status === 'DOWN')) await checkOne(row)
}

const sortByLatency = () => {
  rows.value = [...rows.value].sort((a, b) => b.latency - a.latency)
}
</script>

<style scoped>
.between{display:flex;justify-content:space-between}
</style>
