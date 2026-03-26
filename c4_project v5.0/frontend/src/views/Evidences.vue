<template>
  <div class="evidences-page">
    <el-card class="search-card">
      <el-form :inline="true" :model="search">
        <el-form-item label="事件ID">
          <el-input v-model="search.eventId" placeholder="输入事件ID" clearable />
        </el-form-item>
        <el-form-item label="Hash">
          <el-input v-model="search.hash" placeholder="输入哈希关键字" clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="fetchEvidences">查询</el-button>
          <el-button @click="reset">重置</el-button>
          <el-button type="success" @click="batchVerify" :disabled="selected.length===0">批量验证</el-button>
          <el-button @click="exportCsv">导出CSV</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card>
      <el-table :data="pagedEvidences" v-loading="loading" @selection-change="onSelect">
        <el-table-column type="selection" width="55" />
        <el-table-column prop="eventId" label="事件ID" width="220" />
        <el-table-column prop="transactionId" label="交易ID" show-overflow-tooltip />
        <el-table-column prop="blockNumber" label="区块号" width="120" />
        <el-table-column prop="hash" label="Hash" show-overflow-tooltip />
        <el-table-column prop="timestamp" label="时间戳" width="180" />
        <el-table-column prop="verified" label="验证状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.verified ? 'success' : 'danger'">{{ row.verified ? '已验证' : '未验证' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200">
          <template #default="{ row }">
            <el-button type="primary" link @click="viewDetail(row)">详情</el-button>
            <el-button type="success" link @click="verifyEvidence(row.id)">验证</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        class="mt12"
        v-model:current-page="page"
        v-model:page-size="size"
        :total="filteredEvidences.length"
        :page-sizes="[10,20,50]"
        layout="total, sizes, prev, pager, next"
      />
    </el-card>

    <el-dialog v-model="detailVisible" title="存证详情" width="760px">
      <el-descriptions :column="2" border v-if="currentEvidence">
        <el-descriptions-item label="存证ID" :span="2">{{ currentEvidence.id }}</el-descriptions-item>
        <el-descriptions-item label="事件ID">{{ currentEvidence.eventId }}</el-descriptions-item>
        <el-descriptions-item label="交易ID">{{ currentEvidence.transactionId }}</el-descriptions-item>
        <el-descriptions-item label="区块号">{{ currentEvidence.blockNumber }}</el-descriptions-item>
        <el-descriptions-item label="时间戳">{{ currentEvidence.timestamp }}</el-descriptions-item>
        <el-descriptions-item label="数据哈希" :span="2">{{ currentEvidence.hash }}</el-descriptions-item>
        <el-descriptions-item label="验证状态">
          <el-tag :type="currentEvidence.verified ? 'success' : 'danger'">{{ currentEvidence.verified ? '已验证' : '未验证' }}</el-tag>
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailVisible=false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { evidenceApi } from '@/api'
import { ElMessage } from 'element-plus'
import type { Evidence } from '@/types'

const loading = ref(false)
const evidences = ref<Evidence[]>([])
const selected = ref<Evidence[]>([])
const detailVisible = ref(false)
const currentEvidence = ref<Evidence | null>(null)

const page = ref(1)
const size = ref(20)

const search = reactive({ eventId: '', hash: '' })

const filteredEvidences = computed(() => evidences.value.filter(e => {
  const okEvent = !search.eventId || (e.eventId || '').includes(search.eventId)
  const okHash = !search.hash || (e.hash || '').toLowerCase().includes(search.hash.toLowerCase())
  return okEvent && okHash
}))

const pagedEvidences = computed(() => {
  const start = (page.value - 1) * size.value
  return filteredEvidences.value.slice(start, start + size.value)
})

const fetchEvidences = async () => {
  loading.value = true
  try {
    const data = await evidenceApi.getList({ eventId: search.eventId })
    evidences.value = data.content
  } catch {
    ElMessage.error('获取存证列表失败')
    evidences.value = []
  } finally {
    loading.value = false
  }
}

const viewDetail = (evidence: Evidence) => {
  currentEvidence.value = evidence
  detailVisible.value = true
}

const verifyEvidence = async (id: string) => {
  try {
    const target = evidences.value.find((e) => e.id === id)
    const hash = target?.hash || id
    const result = await evidenceApi.verify(hash)
    target && (target.verified = !!result.verified)
    ElMessage[result.verified ? 'success' : 'warning'](result.verified ? '验证通过' : (result.message || '验证未通过'))
  } catch {
    ElMessage.error('验证失败')
  }
}

const batchVerify = async () => {
  let pass = 0
  for (const e of selected.value) {
    try {
      const res = await evidenceApi.verify(e.hash)
      e.verified = !!res.verified
      if (res.verified) pass++
    } catch {
      // ignore one
    }
  }
  ElMessage.success(`批量验证完成：${pass}/${selected.value.length} 通过`)
}

const onSelect = (list: Evidence[]) => { selected.value = list }

const exportCsv = () => {
  const h = ['eventId','transactionId','blockNumber','hash','timestamp','verified']
  const lines = [h.join(',')].concat(filteredEvidences.value.map(e => [e.eventId,e.transactionId,e.blockNumber,e.hash,e.timestamp,e.verified].map(v => `"${String(v ?? '')}"`).join(',')))
  const blob = new Blob([`\uFEFF${lines.join('\n')}`], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `evidences-${Date.now()}.csv`
  a.click()
  URL.revokeObjectURL(url)
}

const reset = () => {
  search.eventId = ''
  search.hash = ''
  page.value = 1
}

fetchEvidences()
</script>

<style scoped lang="scss">
.evidences-page {.search-card{margin-bottom:20px}}
.mt12{margin-top:12px}
</style>
