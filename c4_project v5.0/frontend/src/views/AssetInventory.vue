<template>
  <el-card>
    <template #header>
      <div class="between">
        <span>资产台账</span>
        <div>
          <el-button @click="exportCsv">导出</el-button>
          <el-button type="primary" @click="addAsset">新增资产</el-button>
        </div>
      </div>
    </template>

    <el-form :inline="true" class="mb12">
      <el-form-item label="环境">
        <el-select v-model="filters.env" clearable style="width: 140px">
          <el-option label="prod" value="prod" />
          <el-option label="staging" value="staging" />
          <el-option label="dev" value="dev" />
        </el-select>
      </el-form-item>
      <el-form-item label="关键字">
        <el-input v-model="filters.keyword" clearable placeholder="资产名/IP" style="width: 200px" />
      </el-form-item>
    </el-form>

    <el-table :data="pagedRows">
      <el-table-column prop="name" label="资产" />
      <el-table-column prop="ip" label="IP" />
      <el-table-column prop="env" label="环境" width="100" />
      <el-table-column prop="owner" label="负责人" width="120" />
      <el-table-column prop="status" label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="row.status === 'online' ? 'success' : 'info'">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="220">
        <template #default="{ row }">
          <el-button type="primary" link @click="toggle(row)">{{ row.status === 'online' ? '下线' : '上线' }}</el-button>
          <el-button type="danger" link @click="remove(row.id)">删除</el-button>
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

type A = { id: string; name: string; ip: string; env: string; owner: string; status: 'online'|'offline' }
const rows = ref<A[]>([
  { id: 'a1', name: 'gateway-01', ip: '10.0.0.11', env: 'prod', owner: 'platform', status: 'online' },
  { id: 'a2', name: 'policy-01', ip: '10.0.0.12', env: 'prod', owner: 'sec', status: 'online' },
  { id: 'a3', name: 'ui-dev', ip: '10.0.0.99', env: 'dev', owner: 'frontend', status: 'offline' },
])

const filters = reactive({ env: '', keyword: '' })
const page = ref(1)
const size = ref(10)

const filteredRows = computed(() => rows.value.filter(r =>
  (!filters.env || r.env === filters.env) &&
  (!filters.keyword || `${r.name} ${r.ip}`.toLowerCase().includes(filters.keyword.toLowerCase()))
))

const pagedRows = computed(() => {
  const start = (page.value - 1) * size.value
  return filteredRows.value.slice(start, start + size.value)
})

const addAsset = () => {
  rows.value.unshift({ id: String(Date.now()), name: 'new-asset', ip: '10.0.0.100', env: 'dev', owner: 'ops', status: 'offline' })
}

const toggle = (row: A) => { row.status = row.status === 'online' ? 'offline' : 'online' }
const remove = (id: string) => { rows.value = rows.value.filter(r => r.id !== id) }

const exportCsv = () => {
  const h = ['资产','IP','环境','负责人','状态']
  const lines = [h.join(',')].concat(filteredRows.value.map(r => [r.name,r.ip,r.env,r.owner,r.status].map(v=>`"${v}"`).join(',')))
  const blob = new Blob([`\uFEFF${lines.join('\n')}`], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `assets-${Date.now()}.csv`
  a.click()
  URL.revokeObjectURL(url)
}
</script>

<style scoped>
.between{display:flex;justify-content:space-between}.mb12{margin-bottom:12px}.mt12{margin-top:12px}
</style>
