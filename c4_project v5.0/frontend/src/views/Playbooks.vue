<template>
  <el-card>
    <template #header>
      <div class="between">
        <span>响应编排 Playbooks</span>
        <div>
          <el-button @click="filter.status=''">全部</el-button>
          <el-button type="primary" @click="addPlaybook">新增剧本</el-button>
        </div>
      </div>
    </template>

    <el-form :inline="true" class="mb12">
      <el-form-item label="状态">
        <el-select v-model="filter.status" clearable style="width: 160px">
          <el-option label="ready" value="ready" />
          <el-option label="running" value="running" />
          <el-option label="success" value="success" />
          <el-option label="failed" value="failed" />
          <el-option label="stopped" value="stopped" />
        </el-select>
      </el-form-item>
      <el-form-item label="关键字">
        <el-input v-model="filter.keyword" clearable style="width: 220px" placeholder="剧本/触发条件" />
      </el-form-item>
    </el-form>

    <el-table :data="filteredRows">
      <el-table-column prop="name" label="剧本" />
      <el-table-column prop="trigger" label="触发条件" />
      <el-table-column prop="steps" label="步骤数" width="100" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="progress" label="进度" width="180">
        <template #default="{ row }">
          <el-progress :percentage="row.progress" :status="row.status==='failed' ? 'exception' : undefined" />
        </template>
      </el-table-column>
      <el-table-column prop="lastRun" label="最近执行" width="180" />
      <el-table-column label="操作" width="260">
        <template #default="{ row }">
          <el-button type="primary" link @click="run(row)" :disabled="row.status==='running'">执行</el-button>
          <el-button type="warning" link @click="stop(row)" :disabled="row.status!=='running'">停止</el-button>
          <el-button type="success" link @click="retry(row)" :disabled="row.status!=='failed'">重试</el-button>
          <el-button type="danger" link @click="fail(row)" :disabled="row.status!=='running'">模拟失败</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-divider>执行日志</el-divider>
    <el-timeline>
      <el-timeline-item v-for="l in logs" :key="l.id" :timestamp="l.time">
        {{ l.msg }}
      </el-timeline-item>
    </el-timeline>
  </el-card>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'

type Status = 'ready'|'running'|'success'|'failed'|'stopped'
type P = { id: string; name: string; trigger: string; steps: number; status: Status; progress: number; lastRun: string; timer?: number }

const rows = ref<P[]>([
  { id: 'p1', name: 'SQL注入自动封禁', trigger: 'attackType=sql_injection', steps: 6, status: 'ready', progress: 0, lastRun: '-' },
  { id: 'p2', name: '高危告警工单', trigger: 'level=high', steps: 4, status: 'ready', progress: 0, lastRun: '-' },
])

const filter = reactive({ status: '', keyword: '' })
const logs = ref<{ id: string; time: string; msg: string }[]>([])
const now = () => new Date().toLocaleString()

const filteredRows = computed(() => rows.value.filter(r =>
  (!filter.status || r.status === filter.status) &&
  (!filter.keyword || `${r.name} ${r.trigger}`.toLowerCase().includes(filter.keyword.toLowerCase()))
))

const statusType = (s: Status) => s === 'success' ? 'success' : s === 'failed' ? 'danger' : s === 'running' ? 'warning' : 'info'

const appendLog = (msg: string) => logs.value.unshift({ id: String(Date.now() + Math.random()), time: now(), msg })

const clearTimer = (row: P) => {
  if (row.timer) {
    window.clearInterval(row.timer)
    row.timer = undefined
  }
}

const run = (row: P) => {
  clearTimer(row)
  row.status = 'running'
  row.progress = 0
  appendLog(`开始执行 ${row.name}`)
  row.timer = window.setInterval(() => {
    if (row.status !== 'running') return
    row.progress = Math.min(100, row.progress + 10)
    if (row.progress >= 100) {
      clearTimer(row)
      row.status = 'success'
      row.lastRun = now()
      appendLog(`执行成功 ${row.name}`)
    }
  }, 300)
}

const stop = (row: P) => {
  clearTimer(row)
  row.status = 'stopped'
  appendLog(`已停止 ${row.name}`)
  ElMessage.warning('任务已停止')
}

const fail = (row: P) => {
  clearTimer(row)
  row.status = 'failed'
  appendLog(`执行失败 ${row.name}`)
  ElMessage.error('任务执行失败（模拟）')
}

const retry = (row: P) => {
  appendLog(`重试 ${row.name}`)
  run(row)
}

const addPlaybook = () => {
  rows.value.unshift({ id: String(Date.now()), name: '新剧本', trigger: 'custom', steps: 3, status: 'ready', progress: 0, lastRun: '-' })
  ElMessage.success('已新增剧本')
}
</script>

<style scoped>
.between{display:flex;justify-content:space-between}.mb12{margin-bottom:12px}
</style>
