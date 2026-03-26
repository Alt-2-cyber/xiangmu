<template>
  <el-row :gutter="16">
    <el-col :span="8"><el-card><div class="k">总体风险评分<b>{{ totalRisk }}</b></div></el-card></el-col>
    <el-col :span="8"><el-card><div class="k">业务系统风险<b>{{ bizRisk }}</b></div></el-card></el-col>
    <el-col :span="8"><el-card><div class="k">外部暴露风险<b>{{ extRisk }}</b></div></el-card></el-col>
  </el-row>

  <el-card style="margin-top:16px">
    <template #header>
      <div class="between">
        <span>风险项列表</span>
        <div>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" @click="exportCsv">导出</el-button>
        </div>
      </div>
    </template>

    <el-form :inline="true" class="mb12">
      <el-form-item label="责任人"><el-input v-model="filters.owner" clearable style="width:140px" /></el-form-item>
      <el-form-item label="状态">
        <el-select v-model="filters.status" clearable style="width:140px">
          <el-option label="待整改" value="todo" />
          <el-option label="整改中" value="doing" />
          <el-option label="已完成" value="done" />
        </el-select>
      </el-form-item>
    </el-form>

    <el-table :data="filteredRows">
      <el-table-column prop="name" label="风险项" />
      <el-table-column prop="owner" label="责任人" width="120" />
      <el-table-column prop="score" label="分值" width="100" />
      <el-table-column prop="deadline" label="整改截止" width="160" />
      <el-table-column prop="status" label="状态" width="120" />
      <el-table-column label="操作" width="180">
        <template #default="{ row }">
          <el-button type="primary" link @click="setStatus(row, 'doing')">开始整改</el-button>
          <el-button type="success" link @click="setStatus(row, 'done')">标记完成</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'

type R = { name: string; owner: string; score: number; deadline: string; status: 'todo'|'doing'|'done' }
const rows = ref<R[]>([
  { name: '弱口令暴露', owner: 'ops', score: 90, deadline: '2026-03-30', status: 'todo' },
  { name: '未打补丁', owner: 'sec', score: 75, deadline: '2026-04-05', status: 'doing' },
])

const filters = reactive({ owner: '', status: '' })
const filteredRows = computed(() => rows.value.filter(r => (!filters.owner || r.owner.includes(filters.owner)) && (!filters.status || r.status === filters.status)))

const totalRisk = computed(() => Math.round(rows.value.reduce((a,b)=>a+b.score,0)/rows.value.length))
const bizRisk = computed(() => 65)
const extRisk = computed(() => 81)

const setStatus = (row: R, s: R['status']) => { row.status = s }
const reset = () => { filters.owner = ''; filters.status = '' }

const exportCsv = () => {
  const h = ['风险项','责任人','分值','整改截止','状态']
  const lines = [h.join(',')].concat(filteredRows.value.map(r => [r.name,r.owner,r.score,r.deadline,r.status].map(v=>`"${v}"`).join(',')))
  const blob = new Blob([`\uFEFF${lines.join('\n')}`], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `risk-${Date.now()}.csv`
  a.click()
  URL.revokeObjectURL(url)
}
</script>

<style scoped>
.k{display:flex;justify-content:space-between}.between{display:flex;justify-content:space-between}.mb12{margin-bottom:12px}
</style>
