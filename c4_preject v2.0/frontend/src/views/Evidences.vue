<template>
  <div class="evidences-page">
    <!-- 查询栏 -->
    <el-card class="search-card">
      <el-form :inline="true" :model="search">
        <el-form-item label="事件ID">
          <el-input v-model="search.eventId" placeholder="输入事件ID" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="fetchEvidences">查询</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 存证列表 -->
    <el-card>
      <el-table :data="evidences" v-loading="loading">
        <el-table-column prop="eventId" label="事件ID" width="200" />
        <el-table-column prop="transactionId" label="交易ID" show-overflow-tooltip />
        <el-table-column prop="blockNumber" label="区块号" width="120" />
        <el-table-column prop="timestamp" label="时间戳" width="180" />
        <el-table-column prop="verified" label="验证状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.verified ? 'success' : 'danger'">
              {{ row.verified ? '已验证' : '未验证' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200">
          <template #default="{ row }">
            <el-button type="primary" link @click="viewDetail(row)">
              详情
            </el-button>
            <el-button type="success" link @click="verifyEvidence(row.id)">
              验证
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 详情对话框 -->
    <el-dialog v-model="detailVisible" title="存证详情" width="700px">
      <el-descriptions :column="2" border v-if="currentEvidence">
        <el-descriptions-item label="存证ID" :span="2">
          {{ currentEvidence.id }}
        </el-descriptions-item>
        <el-descriptions-item label="事件ID">
          {{ currentEvidence.eventId }}
        </el-descriptions-item>
        <el-descriptions-item label="交易ID">
          {{ currentEvidence.transactionId }}
        </el-descriptions-item>
        <el-descriptions-item label="区块号">
          {{ currentEvidence.blockNumber }}
        </el-descriptions-item>
        <el-descriptions-item label="时间戳">
          {{ currentEvidence.timestamp }}
        </el-descriptions-item>
        <el-descriptions-item label="数据哈希" :span="2">
          {{ currentEvidence.hash }}
        </el-descriptions-item>
        <el-descriptions-item label="验证状态">
          <el-tag :type="currentEvidence.verified ? 'success' : 'danger'">
            {{ currentEvidence.verified ? '已验证' : '未验证' }}
          </el-tag>
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { evidenceApi } from '@/api'
import { ElMessage } from 'element-plus'
import type { Evidence } from '@/types'

const loading = ref(false)
const evidences = ref<Evidence[]>([])
const detailVisible = ref(false)
const currentEvidence = ref<Evidence | null>(null)

const search = reactive({
  eventId: '',
})

// 获取存证列表
const fetchEvidences = async () => {
  loading.value = true
  try {
    const data = await evidenceApi.getList({ eventId: search.eventId })
    evidences.value = data.content
  } catch (error) {
    console.error('Fetch evidences failed:', error)
    evidences.value = [
      {
        id: '1',
        eventId: 'evt-001',
        transactionId: 'tx-0x1234567890abcdef',
        blockNumber: 12345,
        timestamp: '2024-03-23 21:30:00',
        hash: '0xabcdef1234567890',
        verified: true,
      },
    ]
  } finally {
    loading.value = false
  }
}

// 查看详情
const viewDetail = (evidence: Evidence) => {
  currentEvidence.value = evidence
  detailVisible.value = true
}

// 验证存证
const verifyEvidence = async (id: string) => {
  try {
    const result = await evidenceApi.verify(id)
    if (result.verified) {
      ElMessage.success('验证通过')
    } else {
      ElMessage.warning(result.message)
    }
    fetchEvidences()
  } catch (error) {
    ElMessage.error('验证失败')
  }
}

fetchEvidences()
</script>

<style scoped lang="scss">
.evidences-page {
  .search-card {
    margin-bottom: 20px;
  }
}
</style>
