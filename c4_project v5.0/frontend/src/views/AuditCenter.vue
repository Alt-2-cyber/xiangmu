<template>
  <el-card>
    <template #header>
      <div class="between">
        <span>审计中心</span>
        <el-button type="primary" @click="exportCsv">导出CSV</el-button>
      </div>
    </template>

    <el-form :inline="true" class="mb12">
      <el-form-item label="用户">
        <el-input v-model="filters.user" clearable placeholder="用户名" style="width: 180px" />
      </el-form-item>
      <el-form-item label="动作">
        <el-select v-model="filters.action" clearable style="width: 180px">
          <el-option label="更新策略" value="更新策略" />
          <el-option label="处理告警" value="处理告警" />
          <el-option label="创建演练" value="创建演练" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button @click="reset">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table :data="pagedRows">
      <el-table-column prop="time" label="时间" width="180" />
      <el-table-column prop="user" label="用户" width="120" />
      <el-table-column prop="action" label="操作" />
      <el-table-column prop="target" label="对象" />
      <el-table-column prop="traceId" label="TraceId" show-overflow-tooltip />
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button type="primary" link @click="copyTrace(row.traceId)">复制Trace</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      class="mt12"
      v-model:current-page="page"
      v-model:page-size="size"
      :total="filteredRows.length"
      :page-sizes="[10, 20, 50]"
      layout="total, sizes, prev, pager, next"
    />
  </el-card>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'

type Row = { time: string; user: string; action: string; target: string; traceId: string }

const rows = ref<Row[]>([
  { time: '2026-03-26 10:01:00', user: 'admin', action: '更新策略', target: 'policy-001', traceId: 'tr-001' },
  { time: '2026-03-26 10:04:00', user: 'analyst', action: '处理告警', target: 'alert-123', traceId: 'tr-002' },
  { time: '2026-03-26 10:08:00', user: 'red-team', action: '创建演练', target: 'attack-778', traceId: 'tr-003' },
])

const filters = reactive({ user: '', action: '' })
const page = ref(1)
const size = ref(10)

const filteredRows = computed(() => rows.value.filter((r) => {
  const okUser = !filters.user || r.user.includes(filters.user)
  const okAction = !filters.action || r.action === filters.action
  return okUser && okAction
}))

const pagedRows = computed(() => {
  const start = (page.value - 1) * size.value
  return filteredRows.value.slice(start, start + size.value)
})

const reset = () => {
  filters.user = ''
  filters.action = ''
  page.value = 1
}

const copyTrace = async (trace: string) => {
  try {
    await navigator.clipboard.writeText(trace)
    ElMessage.success('TraceId 已复制')
  } catch {
    ElMessage.error('复制失败')
  }
}

const exportCsv = () => {
  const headers = ['时间', '用户', '操作', '对象', 'TraceId']
  const lines = [headers.join(',')].concat(filteredRows.value.map(r => [r.time, r.user, r.action, r.target, r.traceId].map(v => `"${v}"`).join(',')))
  const blob = new Blob([`\uFEFF${lines.join('\n')}`], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `audit-${Date.now()}.csv`
  a.click()
  URL.revokeObjectURL(url)
}
</script>

<style scoped>
.between{display:flex;justify-content:space-between}.mb12{margin-bottom:12px}.mt12{margin-top:12px}
</style>
