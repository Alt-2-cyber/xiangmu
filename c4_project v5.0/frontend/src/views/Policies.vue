<template>
  <div class="policies-page">
    <!-- 操作栏 -->
    <el-card class="action-card">
      <el-button type="primary" @click="createPolicy">
        <el-icon><Plus /></el-icon>
        新建策略
      </el-button>
    </el-card>

    <!-- 策略列表 -->
    <el-card>
      <el-table :data="policies" v-loading="loading">
        <el-table-column prop="name" label="策略名称" />
        <el-table-column prop="type" label="类型" width="150">
          <template #default="{ row }">
            <el-tag>{{ getTypeText(row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)">
              {{ getStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="version" label="版本" width="80" />
        <el-table-column prop="updatedAt" label="更新时间" width="180" />
        <el-table-column prop="createdBy" label="创建人" width="120" />
        <el-table-column label="操作" width="280">
          <template #default="{ row }">
            <el-button type="primary" link @click="editPolicy(row)">
              编辑
            </el-button>
            <el-button type="success" link @click="syncPolicy(row.id)">
              同步
            </el-button>
            <el-button type="warning" link @click="viewVersions(row)">
              版本
            </el-button>
            <el-button type="danger" link @click="deletePolicy(row.id)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="versionVisible" title="版本历史与回滚" width="900px">
      <div class="version-toolbar">
        <el-switch v-model="versionDesc" active-text="时间倒序" inactive-text="时间正序" />
      </div>
      <el-table :data="sortedVersions" v-loading="versionLoading" @row-click="previewVersion" :row-class-name="versionRowClassName">
        <el-table-column prop="version" label="版本" width="80">
          <template #default="{ row }">
            <el-tag :type="row.version === currentVersion ? 'success' : 'info'">v{{ row.version }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdBy" label="创建人" width="120" />
        <el-table-column prop="createdAt" label="创建时间" width="180" />
        <el-table-column prop="changeReason" label="变更原因" show-overflow-tooltip />
        <el-table-column label="操作" width="120">
          <template #default="{ row }">
            <el-button type="warning" link @click="rollbackVersion(row.version)">回滚</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-divider>当前版本 vs 选中版本（简化对比）</el-divider>
      <el-input v-model="compareText" type="textarea" :rows="6" readonly />
      <el-divider>选中版本内容预览</el-divider>
      <el-input v-model="previewContent" type="textarea" :rows="10" readonly />
      <div class="preview-actions">
        <el-button @click="copyPreviewContent">复制版本内容</el-button>
      </div>
    </el-dialog>

    <!-- 编辑对话框 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="600px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="策略名称">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="策略类型">
          <el-select v-model="form.type">
            <el-option label="访问控制" value="access_control" />
            <el-option label="数据保护" value="data_protection" />
            <el-option label="威胁检测" value="threat_detection" />
            <el-option label="合规性" value="compliance" />
          </el-select>
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="策略内容">
          <el-input v-model="form.content" type="textarea" :rows="10" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status">
            <el-option label="激活" value="active" />
            <el-option label="停用" value="inactive" />
            <el-option label="草稿" value="draft" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="savePolicy">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed } from 'vue'
import { policyApi } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import type { Policy } from '@/types'

const loading = ref(false)
const policies = ref<Policy[]>([])
const dialogVisible = ref(false)
const dialogTitle = ref('新建策略')
const isEdit = ref(false)
const versionVisible = ref(false)
const versionLoading = ref(false)
const versions = ref<any[]>([])
const currentPolicyId = ref('')
const currentVersion = ref<number | null>(null)
const compareText = ref('请选择版本查看差异摘要')
const previewContent = ref('点击版本行预览内容')
const versionDesc = ref(true)

const sortedVersions = computed(() => {
  const list = [...versions.value]
  list.sort((a, b) => {
    const ta = new Date(a?.createdAt || 0).getTime()
    const tb = new Date(b?.createdAt || 0).getTime()
    return versionDesc.value ? tb - ta : ta - tb
  })
  return list
})

const form = reactive({
  id: '',
  name: '',
  type: 'access_control',
  description: '',
  content: '',
  status: 'draft',
})

// 获取策略列表
const fetchPolicies = async () => {
  loading.value = true
  try {
    const data = await policyApi.getList()
    policies.value = data.content
  } catch (error) {
    console.error('Fetch policies failed:', error)
    ElMessage.error('获取策略列表失败')
    policies.value = []
  } finally {
    loading.value = false
  }
}

// 创建策略
const createPolicy = () => {
  isEdit.value = false
  dialogTitle.value = '新建策略'
  Object.assign(form, {
    id: '',
    name: '',
    type: 'access_control',
    description: '',
    content: '',
    status: 'draft',
  })
  dialogVisible.value = true
}

// 编辑策略
const editPolicy = (policy: Policy) => {
  isEdit.value = true
  dialogTitle.value = '编辑策略'
  Object.assign(form, {
    id: policy.id,
    name: policy.name,
    type: policy.type,
    description: policy.description,
    content: policy.content,
    status: policy.status,
  })
  dialogVisible.value = true
}

// 保存策略
const savePolicy = async () => {
  try {
    if (isEdit.value) {
      await policyApi.update(form.id, form as Partial<Policy>)
    } else {
      await policyApi.create(form as Partial<Policy>)
    }
    ElMessage.success('保存成功')
    dialogVisible.value = false
    fetchPolicies()
  } catch (error) {
    ElMessage.error('保存失败')
  }
}

// 同步策略
const syncPolicy = async (id: string) => {
  try {
    await policyApi.syncToOPA(id)
    ElMessage.success('同步成功')
  } catch (error) {
    ElMessage.error('同步失败')
  }
}

// 查看版本
const viewVersions = async (policy: Policy) => {
  versionVisible.value = true
  versionLoading.value = true
  currentPolicyId.value = policy.id
  currentVersion.value = policy.version
  compareText.value = `当前策略：${policy.name}\n当前版本：v${policy.version}\n----\n等待选择历史版本进行回滚比较...`
  previewContent.value = '点击版本行预览内容'
  try {
    versions.value = await policyApi.getVersions(policy.id)
  } catch {
    versions.value = []
    ElMessage.error('获取版本历史失败')
  } finally {
    versionLoading.value = false
  }
}

const rollbackVersion = async (version: number) => {
  if (!currentPolicyId.value) return
  try {
    await ElMessageBox.confirm(`确认回滚到版本 v${version} ?`, '回滚确认', { type: 'warning' })
    await policyApi.rollback(currentPolicyId.value, version)
    compareText.value = `已执行回滚：策略 ${currentPolicyId.value} -> v${version}\n请刷新列表查看最新版本。`
    ElMessage.success('回滚成功')
    await fetchPolicies()
    currentVersion.value = version
    const refreshed = await policyApi.getVersions(currentPolicyId.value)
    versions.value = refreshed
    const hit = refreshed.find((v: any) => v.version === version)
    if (hit) {
      previewVersion(hit)
    }
  } catch {
    // cancel
  }
}

const previewVersion = (row: any) => {
  previewContent.value = row?.content || '(该版本无内容)'
  compareText.value = `选中版本: v${row?.version || '-'}\n创建人: ${row?.createdBy || '-'}\n变更原因: ${row?.changeReason || '-'}\n创建时间: ${row?.createdAt || '-'}\n` +
    `\n与当前版本差异摘要（简化）：\n- 版本号: 当前 -> v${row?.version || '-'}\n- 可执行动作: 回滚到该版本`
}

const copyPreviewContent = async () => {
  if (!previewContent.value) return
  try {
    await navigator.clipboard.writeText(previewContent.value)
    ElMessage.success('版本内容已复制')
  } catch {
    ElMessage.warning('复制失败，请手动复制')
  }
}

// 删除策略
const deletePolicy = async (id: string) => {
  try {
    await ElMessageBox.confirm('确定要删除该策略吗？', '提示', {
      type: 'warning',
    })
    await policyApi.delete(id)
    ElMessage.success('删除成功')
    fetchPolicies()
  } catch (error) {
    // 取消删除
  }
}

// 获取类型文本
const getTypeText = (type: string) => {
  const texts: Record<string, string> = {
    access_control: '访问控制',
    data_protection: '数据保护',
    threat_detection: '威胁检测',
    compliance: '合规性',
  }
  return texts[type] || type
}

// 获取状态类型
const getStatusType = (status: string): 'primary' | 'success' | 'warning' | 'info' | 'danger' => {
  const types: Record<string, 'primary' | 'success' | 'warning' | 'info' | 'danger'> = {
    active: 'success',
    inactive: 'info',
    draft: 'warning',
  }
  return types[status] || 'info'
}

// 获取状态文本
const getStatusText = (status: string) => {
  const texts: Record<string, string> = {
    active: '激活',
    inactive: '停用',
    draft: '草稿',
  }
  return texts[status] || status
}

fetchPolicies()
</script>

<style scoped lang="scss">
.policies-page {
  .action-card {
    margin-bottom: 20px;
  }

  .preview-actions {
    margin-top: 10px;
    display: flex;
    justify-content: flex-end;
  }
}
</style>
