<template>
  <el-card>
    <template #header>
      <div class="between">
        <span>合规中心</span>
        <div>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" @click="exportCsv">导出</el-button>
        </div>
      </div>
    </template>

    <el-form :inline="true" class="mb12">
      <el-form-item label="框架">
        <el-select v-model="filters.framework" clearable style="width: 180px">
          <el-option label="ISO27001" value="ISO27001" />
          <el-option label="等保2.0" value="等保2.0" />
          <el-option label="NIST" value="NIST" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="filters.status" clearable style="width: 140px">
          <el-option label="通过" value="通过" />
          <el-option label="整改中" value="整改中" />
          <el-option label="待评估" value="待评估" />
        </el-select>
      </el-form-item>
    </el-form>

    <el-table :data="filteredRows">
      <el-table-column prop="framework" label="框架" />
      <el-table-column prop="score" label="合规分" width="100" />
      <el-table-column prop="status" label="状态" width="120" />
      <el-table-column prop="updatedAt" label="更新时间" width="180" />
      <el-table-column label="操作" width="220">
        <template #default="{ row }">
          <el-button type="primary" link @click="setStatus(row, '整改中')">发起整改</el-button>
          <el-button type="success" link @click="setStatus(row, '通过')">标记通过</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'

type Row = { framework: string; score: number; status: string; updatedAt: string }
const rows = ref<Row[]>([
  { framework: 'ISO27001', score: 86, status: '通过', updatedAt: '2026-03-26 10:30:00' },
  { framework: '等保2.0', score: 78, status: '整改中', updatedAt: '2026-03-26 10:15:00' },
  { framework: 'NIST', score: 72, status: '待评估', updatedAt: '2026-03-26 09:40:00' },
])

const filters = reactive({ framework: '', status: '' })
const filteredRows = computed(() => rows.value.filter(r => (!filters.framework || r.framework === filters.framework) && (!filters.status || r.status === filters.status)))

const setStatus = (row: Row, s: string) => {
  row.status = s
  row.updatedAt = new Date().toLocaleString()
}

const reset = () => {
  filters.framework = ''
  filters.status = ''
}

const exportCsv = () => {
  const header = ['框架', '合规分', '状态', '更新时间']
  const lines = [header.join(',')].concat(filteredRows.value.map(r => [r.framework, r.score, r.status, r.updatedAt].map(v => `"${v}"`).join(',')))
  const blob = new Blob([`\uFEFF${lines.join('\n')}`], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `compliance-${Date.now()}.csv`
  a.click()
  URL.revokeObjectURL(url)
}
</script>

<style scoped>
.between{display:flex;justify-content:space-between}.mb12{margin-bottom:12px}
</style>
