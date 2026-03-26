<template>
  <div>
    <el-card class="mb12">
      <el-form :inline="true">
        <el-form-item label="优先级">
          <el-select v-model="priority" clearable style="width: 140px">
            <el-option label="P1" value="P1" />
            <el-option label="P2" value="P2" />
            <el-option label="P3" value="P3" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="status" clearable style="width: 160px">
            <el-option label="open" value="open" />
            <el-option label="investigating" value="investigating" />
            <el-option label="resolved" value="resolved" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="keyword" clearable style="width: 200px" placeholder="标题/负责人" />
        </el-form-item>
        <el-form-item><el-button @click="reset">重置</el-button></el-form-item>
      </el-form>
    </el-card>

    <el-card>
      <template #header>
        <div class="between">
          <span>事件中心</span>
          <div>
            <el-button @click="batchResolve" :disabled="selected.length===0">批量解决</el-button>
            <el-button type="primary" @click="createIncident">新建事件</el-button>
          </div>
        </div>
      </template>
      <el-table :data="filteredRows" @selection-change="onSelection">
        <el-table-column type="selection" width="55" />
        <el-table-column prop="id" label="事件ID" width="180" />
        <el-table-column prop="title" label="标题" />
        <el-table-column prop="priority" label="优先级" width="80" />
        <el-table-column prop="status" label="状态" width="140" />
        <el-table-column prop="owner" label="负责人" width="120" />
        <el-table-column prop="updatedAt" label="更新时间" width="180" />
        <el-table-column label="操作" width="320">
          <template #default="{ row }">
            <el-button type="primary" link @click="nextStatus(row)">推进状态</el-button>
            <el-button type="success" link @click="assign(row)">指派</el-button>
            <el-button type="info" link @click="viewDetail(row)">详情</el-button>
            <el-button type="warning" link @click="goAlerts">关联告警</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="detailVisible" title="事件详情" width="720px">
      <el-descriptions :column="2" border v-if="current">
        <el-descriptions-item label="事件ID">{{ current.id }}</el-descriptions-item>
        <el-descriptions-item label="优先级">{{ current.priority }}</el-descriptions-item>
        <el-descriptions-item label="标题" :span="2">{{ current.title }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ current.status }}</el-descriptions-item>
        <el-descriptions-item label="负责人">{{ current.owner }}</el-descriptions-item>
        <el-descriptions-item label="更新时间" :span="2">{{ current.updatedAt }}</el-descriptions-item>
      </el-descriptions>

      <el-divider>处理时间线</el-divider>
      <el-timeline>
        <el-timeline-item v-for="t in timeline" :key="t.id" :timestamp="t.time">{{ t.msg }}</el-timeline-item>
      </el-timeline>

      <template #footer>
        <el-button @click="detailVisible=false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'

const router = useRouter()

type Incident = { id: string; title: string; priority: 'P1'|'P2'|'P3'; status: 'open'|'investigating'|'resolved'; owner: string; updatedAt: string }
const rows = ref<Incident[]>([
  { id: 'INC-20260326-001', title: '疑似SQL注入波动', priority: 'P1', status: 'investigating', owner: 'SOC-A', updatedAt: '2026-03-26 11:10:00' },
  { id: 'INC-20260326-002', title: '异常登录告警聚集', priority: 'P2', status: 'open', owner: 'SOC-B', updatedAt: '2026-03-26 10:42:00' },
])

const priority = ref('')
const status = ref('')
const keyword = ref('')
const selected = ref<Incident[]>([])
const detailVisible = ref(false)
const current = ref<Incident | null>(null)
const timeline = ref<{ id: string; time: string; msg: string }[]>([])

const filteredRows = computed(() => rows.value.filter(r =>
  (!priority.value || r.priority === priority.value) &&
  (!status.value || r.status === status.value) &&
  (!keyword.value || `${r.title} ${r.owner}`.toLowerCase().includes(keyword.value.toLowerCase()))
))

const now = () => new Date().toLocaleString()
const onSelection = (list: Incident[]) => { selected.value = list }

const nextStatus = (row: Incident) => {
  if (row.status === 'open') row.status = 'investigating'
  else if (row.status === 'investigating') row.status = 'resolved'
  row.updatedAt = now()
}

const assign = async (row: Incident) => {
  const res = await ElMessageBox.prompt('输入负责人', '指派事件', { inputValue: row.owner })
  row.owner = res.value || row.owner
  row.updatedAt = now()
}

const createIncident = () => {
  rows.value.unshift({ id: `INC-${Date.now()}`, title: '新建事件', priority: 'P3', status: 'open', owner: 'SOC-A', updatedAt: now() })
  ElMessage.success('事件已创建')
}

const batchResolve = () => {
  selected.value.forEach(r => { r.status = 'resolved'; r.updatedAt = now() })
  ElMessage.success(`已解决 ${selected.value.length} 条事件`)
}

const viewDetail = (row: Incident) => {
  current.value = row
  detailVisible.value = true
  timeline.value = [
    { id: `${row.id}-1`, time: row.updatedAt, msg: `事件状态: ${row.status}` },
    { id: `${row.id}-2`, time: new Date().toLocaleString(), msg: `负责人: ${row.owner}` },
  ]
}

const goAlerts = () => router.push('/alerts')
const reset = () => { priority.value = ''; status.value = ''; keyword.value = '' }
</script>

<style scoped>.mb12{margin-bottom:12px}.between{display:flex;justify-content:space-between}</style>
