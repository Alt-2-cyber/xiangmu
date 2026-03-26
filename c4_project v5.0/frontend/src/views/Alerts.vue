<template>
  <div class="alerts-page">
    <!-- 筛选栏 -->
    <el-card class="filter-card">
      <el-form :inline="true" :model="filters">
        <el-form-item label="告警级别">
          <el-select v-model="filters.level" placeholder="全部" clearable>
            <el-option label="Critical" value="critical" />
            <el-option label="High" value="high" />
            <el-option label="Medium" value="medium" />
            <el-option label="Low" value="low" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="filters.status" placeholder="全部" clearable>
            <el-option label="待处理" value="pending" />
            <el-option label="处理中" value="processing" />
            <el-option label="已解决" value="resolved" />
          </el-select>
        </el-form-item>
        <el-form-item label="来源IP">
          <el-input v-model="filters.source" placeholder="如 10.0.0.1" clearable />
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="filters.keyword" placeholder="标题/消息关键词" clearable />
        </el-form-item>
        <el-form-item label="TraceId">
          <el-input v-model="filters.traceId" placeholder="链路ID筛选" clearable />
        </el-form-item>
        <el-form-item label="TraceId">
          <el-input v-model="filters.traceId" placeholder="链路ID筛选" clearable />
        </el-form-item>
        <el-form-item label="时间范围">
          <el-date-picker
            v-model="filters.timeRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
        <el-form-item>
          <el-checkbox v-model="filters.onlyAggregated">仅看聚合更新</el-checkbox>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="fetchAlerts">查询</el-button>
          <el-button @click="resetFilters">重置</el-button>
          <el-button type="success" @click="exportCsv">导出CSV</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 实时状态 -->
    <el-card class="status-card">
      <div class="status-content">
        <div class="status-item">
          <span class="label">WebSocket 状态:</span>
          <el-tag :type="alertStore.connected ? 'success' : 'danger'">
            {{ alertStore.connected ? '已连接' : '未连接' }}
          </el-tag>
        </div>
        <div class="status-item">
          <span class="label">未读告警:</span>
          <el-badge :value="alertStore.unreadCount" :max="99" />
        </div>
        <div class="status-item">
          <span class="label">重连次数:</span>
          <el-tag type="info">{{ alertStore.reconnectCount }}</el-tag>
        </div>
        <div class="status-item" v-if="alertStore.lastConnectedAt">
          <span class="label">最近连接:</span>
          <span>{{ formatTime(alertStore.lastConnectedAt) }}</span>
        </div>
        <div class="status-item" v-if="alertStore.lastDisconnectedAt">
          <span class="label">最近断开:</span>
          <span>{{ formatTime(alertStore.lastDisconnectedAt) }}</span>
        </div>
        <div class="status-item" v-if="alertStore.lastError">
          <span class="label">最近错误:</span>
          <el-tag type="danger">{{ alertStore.lastError }}</el-tag>
        </div>
        <el-button
          :type="alertStore.connected ? 'danger' : 'primary'"
          @click="toggleWebSocket"
        >
          {{ alertStore.connected ? '断开连接' : '连接 WebSocket' }}
        </el-button>
      </div>
    </el-card>

    <!-- 告警列表 -->
    <el-card>
      <div class="batch-actions">
        <el-button type="primary" :disabled="selectedAlerts.length===0" @click="batchHandle('processing')">批量设为处理中</el-button>
        <el-button type="success" :disabled="selectedAlerts.length===0" @click="batchHandle('resolved')">批量设为已解决</el-button>
        <span class="selected-tip">已选 {{ selectedAlerts.length }} 项</span>
      </div>
      <el-table
        :data="alerts"
        v-loading="loading"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="55" />
        <el-table-column prop="level" label="级别" width="100">
          <template #default="{ row }">
            <el-tag :type="getLevelType(row.level)">
              {{ row.level.toUpperCase() }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" show-overflow-tooltip />
        <el-table-column prop="source" label="来源" width="150" />
        <el-table-column prop="aggregationCount" label="聚合" width="80">
          <template #default="{ row }">
            <el-tag :type="row.aggregated ? 'warning' : 'info'">{{ row.aggregationCount || 1 }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="eventId" label="EventId" width="180" show-overflow-tooltip />
        <el-table-column label="TraceId" width="200">
          <template #default="{ row }">
            <el-button v-if="row.traceId" link type="primary" @click="copyTrace(row.traceId)">复制</el-button>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)">
              {{ getStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="timestamp" label="时间" width="180" />
        <el-table-column label="操作" width="200">
          <template #default="{ row }">
            <el-button type="primary" link @click="viewDetail(row)">
              详情
            </el-button>
            <el-button
              v-if="row.status === 'pending'"
              type="success"
              link
              @click="handleAlert(row.id, 'processing')"
            >
              处理
            </el-button>
            <el-button
              v-if="row.status !== 'resolved'"
              type="warning"
              link
              @click="handleAlert(row.id, 'resolved')"
            >
              解决
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <el-pagination
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.size"
        :total="pagination.total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="fetchAlerts"
        @current-change="fetchAlerts"
      />
    </el-card>

    <el-dialog v-model="batchFailVisible" title="批量失败明细" width="680px">
      <el-alert type="warning" :closable="false" show-icon title="以下ID更新失败，可复制后重试" />
      <el-input v-model="batchFailText" type="textarea" :rows="10" readonly style="margin-top:12px" />
      <template #footer>
        <el-button @click="copyBatchFail">复制失败ID</el-button>
        <el-button @click="exportBatchFailTxt">导出失败ID txt</el-button>
        <el-button type="primary" @click="batchFailVisible=false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 详情对话框 -->
    <el-dialog v-model="detailVisible" title="告警详情" width="600px">
      <el-descriptions :column="1" border v-if="currentAlert">
        <el-descriptions-item label="告警ID">
          {{ currentAlert.id }}
        </el-descriptions-item>
        <el-descriptions-item label="级别">
          <el-tag :type="getLevelType(currentAlert.level)">
            {{ currentAlert.level.toUpperCase() }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="标题">
          {{ currentAlert.title }}
        </el-descriptions-item>
        <el-descriptions-item label="消息">
          {{ currentAlert.message }}
        </el-descriptions-item>
        <el-descriptions-item label="来源">
          {{ currentAlert.source }}
        </el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="getStatusType(currentAlert.status)">
            {{ getStatusText(currentAlert.status) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="时间">
          {{ currentAlert.timestamp }}
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted, watch } from 'vue'
import { alertApi } from '@/api'
import { useAlertStore } from '@/stores/alert'
import { ElMessage } from 'element-plus'
import type { Alert } from '@/types'

const alertStore = useAlertStore()

const loading = ref(false)
const alerts = ref<Alert[]>([])
const selectedAlerts = ref<Alert[]>([])
const detailVisible = ref(false)
const currentAlert = ref<Alert | null>(null)
const batchFailVisible = ref(false)
const batchFailText = ref('')

const filters = reactive({
  level: '',
  status: '',
  source: '',
  keyword: '',
  traceId: '',
  timeRange: [] as string[],
  onlyAggregated: false,
})

const pagination = reactive({
  page: 1,
  size: 20,
  total: 0,
})

// 获取告警列表
const fetchAlerts = async () => {
  loading.value = true
  try {
    const data = await alertApi.getList({
      level: filters.level,
      status: filters.status,
      page: pagination.page - 1,
      size: pagination.size,
    })

    let list = data.content

    if (filters.source) {
      list = list.filter((a) => (a.source || '').includes(filters.source))
    }

    if (filters.keyword) {
      const kw = filters.keyword.toLowerCase()
      list = list.filter((a) =>
        ((a.title || '') + ' ' + (a.message || '')).toLowerCase().includes(kw)
      )
    }

    if (filters.traceId) {
      const tid = filters.traceId.toLowerCase()
      list = list.filter((a) => (a.traceId || '').toLowerCase().includes(tid))
    }

    if (filters.timeRange && filters.timeRange.length === 2) {
      const [start, end] = filters.timeRange
      const startTs = new Date(start).getTime()
      const endTs = new Date(end).getTime()
      list = list.filter((a) => {
        const t = new Date(a.timestamp).getTime()
        return !Number.isNaN(t) && t >= startTs && t <= endTs
      })
    }

    if (filters.onlyAggregated) {
      list = list.filter((a) => !!a.aggregated)
    }

    alerts.value = list
    pagination.total = list.length
  } catch (error) {
    console.error('Fetch alerts failed:', error)
    ElMessage.error('获取告警列表失败')
    alerts.value = []
    pagination.total = 0
  } finally {
    loading.value = false
  }
}

// 重置筛选
const resetFilters = () => {
  filters.level = ''
  filters.status = ''
  filters.source = ''
  filters.keyword = ''
  filters.traceId = ''
  filters.timeRange = []
  pagination.page = 1
  fetchAlerts()
}

const exportCsv = () => {
  const headers = ['ID', '级别', '标题', '消息', '来源', '状态', '聚合次数', 'EventId', 'TraceId', '时间']
  const rows = alerts.value.map((a) => [
    a.id,
    a.level,
    a.title,
    (a.message || '').replace(/,/g, ' '),
    a.source,
    a.status,
    a.aggregationCount || 1,
    a.eventId || '',
    a.traceId || '',
    a.timestamp,
  ])

  const csv = [headers, ...rows]
    .map((r) => r.map((v) => `"${String(v ?? '')}"`).join(','))
    .join('\n')

  const blob = new Blob([`\uFEFF${csv}`], { type: 'text/csv;charset=utf-8;' })
  const url = window.URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `alerts-${new Date().toISOString().slice(0, 19).replace(/[:T]/g, '-')}.csv`
  link.click()
  window.URL.revokeObjectURL(url)
}

// 处理选择变化
const handleSelectionChange = (selection: Alert[]) => {
  selectedAlerts.value = selection
}

const copyTrace = async (traceId?: string) => {
  if (!traceId) return
  try {
    await navigator.clipboard.writeText(traceId)
    ElMessage.success('TraceId 已复制')
  } catch {
    ElMessage.warning('复制失败，请手动复制')
  }
}

const copyBatchFail = async () => {
  if (!batchFailText.value) return
  try {
    await navigator.clipboard.writeText(batchFailText.value)
    ElMessage.success('失败ID已复制')
  } catch {
    ElMessage.warning('复制失败，请手动复制')
  }
}

const exportBatchFailTxt = () => {
  if (!batchFailText.value) return
  const blob = new Blob([batchFailText.value], { type: 'text/plain;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `alert-batch-fail-${Date.now()}.txt`
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('失败ID已导出')
}

// 查看详情
const viewDetail = (alert: Alert) => {
  currentAlert.value = alert
  detailVisible.value = true
}

// 处理告警
const handleAlert = async (id: string, status: string) => {
  try {
    await alertApi.updateStatus(id, status)
    ElMessage.success('操作成功')
    fetchAlerts()
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

const batchHandle = async (status: string) => {
  if (selectedAlerts.value.length === 0) return
  let success = 0
  const failedIds: string[] = []
  for (const a of selectedAlerts.value) {
    try {
      await alertApi.updateStatus(a.id, status)
      success++
    } catch {
      failedIds.push(a.id)
    }
  }
  if (failedIds.length > 0) {
    batchFailText.value = failedIds.join('\n')
    batchFailVisible.value = true
    ElMessage.warning(`批量完成：成功 ${success}，失败 ${failedIds.length}`)
  } else {
    ElMessage.success(`批量完成：${success}/${selectedAlerts.value.length}`)
  }
  fetchAlerts()
}

// 切换 WebSocket 连接
const toggleWebSocket = () => {
  if (alertStore.connected) {
    alertStore.disconnectWebSocket()
  } else {
    alertStore.connectWebSocket()
  }
}

// 获取级别类型
const getLevelType = (level: string): 'primary' | 'success' | 'warning' | 'info' | 'danger' => {
  const types: Record<string, 'primary' | 'success' | 'warning' | 'info' | 'danger'> = {
    critical: 'danger',
    high: 'warning',
    medium: 'primary',
    low: 'info',
  }
  return types[level] || 'info'
}

// 获取状态类型
const getStatusType = (status: string): 'primary' | 'success' | 'warning' | 'info' | 'danger' => {
  const types: Record<string, 'primary' | 'success' | 'warning' | 'info' | 'danger'> = {
    pending: 'warning',
    processing: 'primary',
    resolved: 'success',
  }
  return types[status] || 'info'
}

// 获取状态文本
const getStatusText = (status: string) => {
  const texts: Record<string, string> = {
    pending: '待处理',
    processing: '处理中',
    resolved: '已解决',
  }
  return texts[status] || status
}

const formatTime = (iso: string) => {
  if (!iso) return ''
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return iso
  return d.toLocaleString()
}

watch(
  () => alertStore.alerts.length,
  () => {
    const wsAlerts = alertStore.alerts
    if (!wsAlerts || wsAlerts.length === 0) return
    const merged = [...wsAlerts, ...alerts.value]
    const map = new Map<string, Alert>()
    merged.forEach((a) => {
      if (a?.id) map.set(a.id, a)
    })
    alerts.value = Array.from(map.values()).slice(0, pagination.size)
    pagination.total = Math.max(pagination.total, alerts.value.length)
  }
)

onMounted(() => {
  fetchAlerts()
})

onUnmounted(() => {
  // 保持连接由用户控制
})
</script>

<style scoped lang="scss">
.alerts-page {
  .filter-card,
  .status-card {
    margin-bottom: 20px;
  }

  .status-card {
    .status-content {
      display: flex;
      align-items: center;
      gap: 20px;

      .status-item {
        display: flex;
        align-items: center;
        gap: 10px;

        .label {
          font-weight: 500;
        }
      }
    }
  }

  .batch-actions {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 12px;

    .selected-tip {
      color: #666;
      font-size: 13px;
      margin-left: 8px;
    }
  }

  .el-pagination {
    margin-top: 20px;
    justify-content: flex-end;
  }
}
</style>
