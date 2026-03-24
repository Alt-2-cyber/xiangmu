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
        <el-form-item>
          <el-button type="primary" @click="fetchAlerts">查询</el-button>
          <el-button @click="resetFilters">重置</el-button>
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
import { ref, reactive, onMounted, onUnmounted } from 'vue'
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

const filters = reactive({
  level: '',
  status: '',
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
    alerts.value = data.content
    pagination.total = data.totalElements
  } catch (error) {
    console.error('Fetch alerts failed:', error)
    // 使用模拟数据
    alerts.value = [
      {
        id: '1',
        level: 'critical',
        title: 'SQL注入攻击检测',
        message: '检测到SQL注入攻击尝试',
        source: '192.168.1.100',
        timestamp: '2024-03-23 21:30:00',
        status: 'pending',
      },
      {
        id: '2',
        level: 'high',
        title: 'XSS攻击尝试',
        message: '检测到XSS攻击尝试',
        source: '192.168.1.101',
        timestamp: '2024-03-23 21:25:00',
        status: 'processing',
      },
    ]
    pagination.total = 2
  } finally {
    loading.value = false
  }
}

// 重置筛选
const resetFilters = () => {
  filters.level = ''
  filters.status = ''
  pagination.page = 1
  fetchAlerts()
}

// 处理选择变化
const handleSelectionChange = (selection: Alert[]) => {
  selectedAlerts.value = selection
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

// 切换 WebSocket 连接
const toggleWebSocket = () => {
  if (alertStore.connected) {
    alertStore.disconnectWebSocket()
  } else {
    alertStore.connectWebSocket('ws://localhost:8080/ws/alerts')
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

onMounted(() => {
  fetchAlerts()
  // 自动连接 WebSocket
  // alertStore.connectWebSocket('ws://localhost:8080/ws/alerts')
})

onUnmounted(() => {
  // alertStore.disconnectWebSocket()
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

  .el-pagination {
    margin-top: 20px;
    justify-content: flex-end;
  }
}
</style>
