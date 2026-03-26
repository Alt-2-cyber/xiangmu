<template>
  <el-card>
    <template #header>
      <div class="between">
        <span>报表中心</span>
        <div>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" @click="createReport">生成报表</el-button>
        </div>
      </div>
    </template>

    <el-form :inline="true" class="mb12">
      <el-form-item label="轮询状态">
        <el-badge :is-dot="isPollingActive" :type="isPollingActive ? 'success' : 'info'">
          <el-tag :type="isPollingActive ? 'success' : 'info'">{{ isPollingActive ? '运行中' : '已暂停' }}</el-tag>
        </el-badge>
      </el-form-item>
      <el-form-item label="自动轮询">
        <el-switch v-model="autoPolling" />
      </el-form-item>
      <el-form-item label="轮询间隔(s)">
        <el-input-number v-model="pollSeconds" :min="2" :max="30" />
      </el-form-item>
      <el-form-item label="报表类型">
        <el-select v-model="form.type" style="width: 180px">
          <el-option label="安全周报" value="security-weekly" />
          <el-option label="攻防月报" value="attack-monthly" />
          <el-option label="合规报告" value="compliance" />
        </el-select>
      </el-form-item>
      <el-form-item label="时间范围">
        <el-date-picker v-model="form.range" type="daterange" value-format="YYYY-MM-DD" />
      </el-form-item>
      <el-form-item label="负责人">
        <el-input v-model="form.owner" style="width:160px" />
      </el-form-item>
    </el-form>

    <el-table :data="rows">
      <el-table-column prop="name" label="报表名称" />
      <el-table-column prop="period" label="周期" width="120" />
      <el-table-column prop="owner" label="负责人" width="120" />
      <el-table-column prop="status" label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="row.status==='ready' ? 'success' : row.status==='running' ? 'warning' : 'danger'">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="updatedAt" label="更新时间" width="180" />
      <el-table-column label="操作" width="220">
        <template #default="{ row }">
          <el-button type="primary" link @click="poll(row)" :disabled="row.status!=='running'">轮询</el-button>
          <el-button type="success" link @click="download(row)" :disabled="row.status!=='ready'">下载</el-button>
          <el-button type="danger" link @click="remove(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup lang="ts">
import { computed, onUnmounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'

type Report = { id: string; name: string; period: string; owner: string; status: 'running'|'ready'|'failed'; updatedAt: string; progress: number }

const rows = ref<Report[]>([
  { id: 'r1', name: '安全周报', period: 'weekly', owner: 'soc', status: 'ready', updatedAt: '2026-03-26 09:00:00', progress: 100 },
  { id: 'r2', name: '攻防演练月报', period: 'monthly', owner: 'red-team', status: 'ready', updatedAt: '2026-03-25 18:00:00', progress: 100 },
])

const form = reactive({ type: 'security-weekly', range: [] as string[], owner: 'soc' })
const autoPolling = ref(false)
const pollSeconds = ref(5)
const timer = ref<number | undefined>(undefined)
const isPollingActive = computed(() => autoPolling.value && !!timer.value)

const createReport = () => {
  const nameMap: Record<string, string> = {
    'security-weekly': '安全周报',
    'attack-monthly': '攻防月报',
    compliance: '合规报告',
  }
  rows.value.unshift({
    id: String(Date.now()),
    name: nameMap[form.type],
    period: form.type.includes('weekly') ? 'weekly' : 'monthly',
    owner: form.owner || 'unknown',
    status: 'running',
    updatedAt: new Date().toLocaleString(),
    progress: 0,
  })
  ElMessage.success('报表任务已创建')
}

const poll = (row: Report) => {
  row.progress = Math.min(100, row.progress + 30)
  row.updatedAt = new Date().toLocaleString()
  if (row.progress >= 100) {
    row.status = 'ready'
    ElMessage.success(`${row.name} 已生成完成`)
  } else {
    ElMessage.info(`${row.name} 生成中 ${row.progress}%`)
  }
}

const download = (row: Report) => {
  ElMessage.success(`开始下载: ${row.name}`)
}

const remove = (id: string) => {
  rows.value = rows.value.filter(r => r.id !== id)
  ElMessage.success('已删除')
}

const tickAll = () => {
  const running = rows.value.filter(r => r.status === 'running')
  if (running.length === 0) {
    autoPolling.value = false
    ElMessage.info('无运行中任务，已自动暂停轮询')
    return
  }
  running.forEach(poll)
}

const startTimer = () => {
  if (timer.value) window.clearInterval(timer.value)
  timer.value = window.setInterval(() => {
    if (autoPolling.value) tickAll()
  }, pollSeconds.value * 1000)
}

watch([autoPolling, pollSeconds], () => {
  if (autoPolling.value) startTimer()
  else if (timer.value) {
    window.clearInterval(timer.value)
    timer.value = undefined
  }
})

onUnmounted(() => {
  if (timer.value) window.clearInterval(timer.value)
})

const reset = () => {
  form.type = 'security-weekly'
  form.range = []
  form.owner = 'soc'
}
</script>

<style scoped>
.between{display:flex;justify-content:space-between}.mb12{margin-bottom:12px}
</style>
