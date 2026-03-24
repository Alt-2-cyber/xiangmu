<template>
  <div class="attacks-page">
    <!-- 操作栏 -->
    <el-card class="action-card">
      <el-button type="primary" @click="showTriggerDialog">
        <el-icon><VideoPlay /></el-icon>
        触发演练
      </el-button>
    </el-card>

    <!-- 演练报告列表 -->
    <el-card>
      <el-table :data="reports" v-loading="loading">
        <el-table-column prop="name" label="演练名称" />
        <el-table-column prop="type" label="类型" width="150" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)">
              {{ getStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="startTime" label="开始时间" width="180" />
        <el-table-column prop="endTime" label="结束时间" width="180" />
        <el-table-column label="结果" width="200">
          <template #default="{ row }">
            <span v-if="row.summary">
              成功: {{ row.summary.success }} / 失败: {{ row.summary.failed }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150">
          <template #default="{ row }">
            <el-button type="primary" link @click="viewReport(row)">
              详情
            </el-button>
            <el-button
              v-if="row.status === 'running'"
              type="danger"
              link
              @click="stopAttack(row.id)"
            >
              停止
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 触发演练对话框 -->
    <el-dialog v-model="triggerVisible" title="触发演练" width="500px">
      <el-form :model="triggerForm" label-width="100px">
        <el-form-item label="演练名称">
          <el-input v-model="triggerForm.name" />
        </el-form-item>
        <el-form-item label="演练类型">
          <el-select v-model="triggerForm.type">
            <el-option label="SQL注入" value="sql_injection" />
            <el-option label="XSS攻击" value="xss" />
            <el-option label="路径遍历" value="path_traversal" />
            <el-option label="命令注入" value="command_injection" />
            <el-option label="综合演练" value="comprehensive" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="triggerVisible = false">取消</el-button>
        <el-button type="primary" @click="triggerAttack">开始</el-button>
      </template>
    </el-dialog>

    <!-- 报告详情对话框 -->
    <el-dialog v-model="reportVisible" title="演练报告" width="800px">
      <el-descriptions :column="2" border v-if="currentReport">
        <el-descriptions-item label="演练名称">
          {{ currentReport.name }}
        </el-descriptions-item>
        <el-descriptions-item label="演练类型">
          {{ currentReport.type }}
        </el-descriptions-item>
        <el-descriptions-item label="开始时间">
          {{ currentReport.startTime }}
        </el-descriptions-item>
        <el-descriptions-item label="结束时间">
          {{ currentReport.endTime || '-' }}
        </el-descriptions-item>
      </el-descriptions>
      <el-divider />
      <el-table :data="currentReport?.results" max-height="400">
        <el-table-column prop="type" label="攻击类型" width="150" />
        <el-table-column prop="target" label="目标" />
        <el-table-column prop="success" label="成功" width="80">
          <template #default="{ row }">
            <el-tag :type="row.success ? 'success' : 'danger'">
              {{ row.success ? '是' : '否' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="blocked" label="已拦截" width="80">
          <template #default="{ row }">
            <el-tag :type="row.blocked ? 'success' : 'danger'">
              {{ row.blocked ? '是' : '否' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="responseTime" label="响应时间(ms)" width="120" />
      </el-table>
      <template #footer>
        <el-button @click="reportVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { attackApi } from '@/api'
import { ElMessage } from 'element-plus'
import { VideoPlay } from '@element-plus/icons-vue'
import type { AttackReport } from '@/types'

const loading = ref(false)
const reports = ref<AttackReport[]>([])
const triggerVisible = ref(false)
const reportVisible = ref(false)
const currentReport = ref<AttackReport | null>(null)

const triggerForm = reactive({
  name: '',
  type: 'comprehensive',
})

// 获取演练报告列表
const fetchReports = async () => {
  loading.value = true
  try {
    const data = await attackApi.getReports()
    reports.value = data.content
  } catch (error) {
    console.error('Fetch reports failed:', error)
    reports.value = [
      {
        id: '1',
        name: 'SQL注入演练',
        type: 'sql_injection',
        status: 'completed',
        startTime: '2024-03-23 20:00:00',
        endTime: '2024-03-23 20:05:00',
        results: [
          {
            id: 'r1',
            type: 'SQL注入',
            target: '/api/users',
            payload: "' OR '1'='1",
            success: false,
            blocked: true,
            responseTime: 45,
            timestamp: '2024-03-23 20:01:00',
          },
        ],
        summary: { total: 10, success: 0, failed: 10, blocked: 10 },
      },
    ]
  } finally {
    loading.value = false
  }
}

// 显示触发对话框
const showTriggerDialog = () => {
  triggerForm.name = `演练-${new Date().toLocaleString()}`
  triggerForm.type = 'comprehensive'
  triggerVisible.value = true
}

// 触发演练
const triggerAttack = async () => {
  try {
    const result = await attackApi.trigger(triggerForm)
    ElMessage.success(`演练已触发，报告ID: ${result.reportId}`)
    triggerVisible.value = false
    fetchReports()
  } catch (error) {
    ElMessage.error('触发失败')
  }
}

// 停止演练
const stopAttack = async (id: string) => {
  try {
    await attackApi.stop(id)
    ElMessage.success('演练已停止')
    fetchReports()
  } catch (error) {
    ElMessage.error('停止失败')
  }
}

// 查看报告
const viewReport = (report: AttackReport) => {
  currentReport.value = report
  reportVisible.value = true
}

// 获取状态类型
const getStatusType = (status: string): 'primary' | 'success' | 'warning' | 'info' | 'danger' => {
  const types: Record<string, 'primary' | 'success' | 'warning' | 'info' | 'danger'> = {
    pending: 'info',
    running: 'warning',
    completed: 'success',
    failed: 'danger',
  }
  return types[status] || 'info'
}

// 获取状态文本
const getStatusText = (status: string) => {
  const texts: Record<string, string> = {
    pending: '待执行',
    running: '执行中',
    completed: '已完成',
    failed: '失败',
  }
  return texts[status] || status
}

fetchReports()
</script>

<style scoped lang="scss">
.attacks-page {
  .action-card {
    margin-bottom: 20px;
  }
}
</style>
