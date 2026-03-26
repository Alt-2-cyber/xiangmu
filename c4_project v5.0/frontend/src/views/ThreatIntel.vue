<template>
  <div class="page">
    <el-row :gutter="16" class="mb16">
      <el-col :span="6"><el-card><div class="kpi"><span>IOC 总量</span><b>{{ rows.length }}</b></div></el-card></el-col>
      <el-col :span="6"><el-card><div class="kpi"><span>高危 IOC</span><b>{{ highCount }}</b></div></el-card></el-col>
      <el-col :span="6"><el-card><div class="kpi"><span>今日新增</span><b>{{ todayAdded }}</b></div></el-card></el-col>
      <el-col :span="6"><el-card><div class="kpi"><span>命中次数</span><b>{{ hitCount }}</b></div></el-card></el-col>
    </el-row>

    <el-card>
      <template #header>
        <div class="between">
          <span>威胁情报库</span>
          <div>
            <el-button @click="reset">重置</el-button>
            <el-button type="primary" @click="simulateImport">导入情报</el-button>
          </div>
        </div>
      </template>

      <el-form :inline="true" class="mb12">
        <el-form-item label="类型">
          <el-select v-model="filters.type" clearable style="width: 140px">
            <el-option label="IP" value="IP" />
            <el-option label="DOMAIN" value="DOMAIN" />
            <el-option label="URL" value="URL" />
            <el-option label="HASH" value="HASH" />
          </el-select>
        </el-form-item>
        <el-form-item label="等级">
          <el-select v-model="filters.severity" clearable style="width: 140px">
            <el-option label="critical" value="critical" />
            <el-option label="high" value="high" />
            <el-option label="medium" value="medium" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键字">
          <el-input v-model="filters.keyword" clearable placeholder="值/来源" style="width: 240px" />
        </el-form-item>
      </el-form>

      <el-table :data="pagedRows">
        <el-table-column prop="type" label="类型" width="120" />
        <el-table-column prop="value" label="值" />
        <el-table-column prop="severity" label="等级" width="120" />
        <el-table-column prop="source" label="来源" width="140" />
        <el-table-column prop="updatedAt" label="更新时间" width="180" />
        <el-table-column label="操作" width="140">
          <template #default="{ row }">
            <el-button type="danger" link @click="removeRow(row.id)">移除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        class="mt12"
        v-model:current-page="page"
        v-model:page-size="size"
        :total="filteredRows.length"
        :page-sizes="[5, 10, 20]"
        layout="total, sizes, prev, pager, next"
      />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'

type IOC = { id: string; type: string; value: string; severity: string; source: string; updatedAt: string; hits: number }

const rows = ref<IOC[]>([
  { id: '1', type: 'IP', value: '185.22.11.9', severity: 'high', source: 'MISP', updatedAt: '2026-03-26 10:20:00', hits: 91 },
  { id: '2', type: 'DOMAIN', value: 'malicious-c2.net', severity: 'critical', source: 'OTX', updatedAt: '2026-03-26 10:10:00', hits: 132 },
  { id: '3', type: 'URL', value: 'http://x.bad/loader', severity: 'medium', source: 'TI-Feed', updatedAt: '2026-03-26 09:55:00', hits: 23 },
])

const filters = reactive({ type: '', severity: '', keyword: '' })
const page = ref(1)
const size = ref(10)

const filteredRows = computed(() => rows.value.filter((r) => {
  const okType = !filters.type || r.type === filters.type
  const okSev = !filters.severity || r.severity === filters.severity
  const kw = filters.keyword.trim().toLowerCase()
  const okKw = !kw || `${r.value} ${r.source}`.toLowerCase().includes(kw)
  return okType && okSev && okKw
}))

const pagedRows = computed(() => {
  const start = (page.value - 1) * size.value
  return filteredRows.value.slice(start, start + size.value)
})

const highCount = computed(() => rows.value.filter(r => r.severity === 'high' || r.severity === 'critical').length)
const todayAdded = computed(() => 182)
const hitCount = computed(() => rows.value.reduce((a, b) => a + b.hits, 0))

const removeRow = (id: string) => {
  rows.value = rows.value.filter(r => r.id !== id)
  ElMessage.success('已移除情报')
}

const simulateImport = () => {
  rows.value.unshift({ id: String(Date.now()), type: 'HASH', value: 'sha256:abf0...9d2', severity: 'high', source: 'AutoFeed', updatedAt: new Date().toLocaleString(), hits: 0 })
  ElMessage.success('导入成功（模拟）')
}

const reset = () => {
  filters.type = ''
  filters.severity = ''
  filters.keyword = ''
  page.value = 1
}
</script>

<style scoped>
.mb16{margin-bottom:16px}.mb12{margin-bottom:12px}.mt12{margin-top:12px}.kpi{display:flex;justify-content:space-between}.between{display:flex;justify-content:space-between}
</style>
