<template>
  <el-card>
    <template #header>
      <div class="between">
        <span>数字取证工作台</span>
        <div>
          <el-button @click="exportReport">导出报告</el-button>
          <el-button type="primary" @click="addEvidence">新增证据</el-button>
        </div>
      </div>
    </template>

    <el-descriptions :column="2" border>
      <el-descriptions-item label="案件编号">{{ caseInfo.id }}</el-descriptions-item>
      <el-descriptions-item label="状态">{{ caseInfo.status }}</el-descriptions-item>
      <el-descriptions-item label="证据数量">{{ rows.length }}</el-descriptions-item>
      <el-descriptions-item label="责任人">{{ caseInfo.owner }}</el-descriptions-item>
    </el-descriptions>

    <el-form :inline="true" class="mt12 mb12">
      <el-form-item label="关键字">
        <el-input v-model="keyword" clearable placeholder="文件名/hash" style="width: 240px" />
      </el-form-item>
    </el-form>

    <el-table :data="filteredRows">
      <el-table-column prop="name" label="证据" />
      <el-table-column prop="hash" label="Hash" show-overflow-tooltip />
      <el-table-column prop="verified" label="校验" width="100" />
      <el-table-column prop="updatedAt" label="更新时间" width="180" />
      <el-table-column label="操作" width="220">
        <template #default="{ row }">
          <el-button type="primary" link @click="verify(row)">重新校验</el-button>
          <el-button type="danger" link @click="remove(row.id)">移除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'

type E = { id: string; name: string; hash: string; verified: string; updatedAt: string }
const caseInfo = ref({ id: 'CASE-20260326-01', status: '分析中', owner: 'SOC-01' })
const keyword = ref('')
const rows = ref<E[]>([
  { id: 'e1', name: 'memory.dmp', hash: '0xabc...12', verified: '通过', updatedAt: '2026-03-26 10:30:00' },
  { id: 'e2', name: 'access.log', hash: '0xdef...90', verified: '通过', updatedAt: '2026-03-26 10:28:00' },
])

const filteredRows = computed(() => rows.value.filter(r => !keyword.value || `${r.name} ${r.hash}`.toLowerCase().includes(keyword.value.toLowerCase())))

const verify = (row: E) => {
  row.verified = '通过'
  row.updatedAt = new Date().toLocaleString()
  ElMessage.success(`${row.name} 校验完成`)
}

const remove = (id: string) => {
  rows.value = rows.value.filter(r => r.id !== id)
}

const addEvidence = () => {
  rows.value.unshift({ id: String(Date.now()), name: `capture-${rows.value.length+1}.pcap`, hash: '0x' + Math.random().toString(16).slice(2, 10), verified: '待校验', updatedAt: new Date().toLocaleString() })
}

const exportReport = () => {
  ElMessage.success('取证报告导出已触发（模拟）')
}
</script>

<style scoped>
.between{display:flex;justify-content:space-between}.mt12{margin-top:12px}.mb12{margin-bottom:12px}
</style>
