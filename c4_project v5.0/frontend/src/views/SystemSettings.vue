<template>
  <el-card>
    <template #header>
      <div class="between">
        <span>系统设置</span>
        <div>
          <el-button @click="rollback">回滚默认</el-button>
          <el-button type="primary" @click="save">保存配置</el-button>
        </div>
      </div>
    </template>

    <el-form label-width="160px" class="settings-form">
      <el-divider content-position="left">策略与联动</el-divider>
      <el-form-item label="策略联动">
        <el-switch v-model="form.policyLinkage" />
      </el-form-item>
      <el-form-item label="OPA开关">
        <el-switch v-model="form.opaEnabled" />
      </el-form-item>

      <el-divider content-position="left">告警与聚合</el-divider>
      <el-form-item label="告警聚合窗口(秒)">
        <el-input-number v-model="form.aggWindow" :min="60" :max="3600" />
      </el-form-item>
      <el-form-item label="高危阈值">
        <el-slider v-model="form.highThreshold" :step="0.01" :min="0.5" :max="1" show-input />
      </el-form-item>
      <el-form-item label="中危阈值">
        <el-slider v-model="form.mediumThreshold" :step="0.01" :min="0.1" :max="0.9" show-input />
      </el-form-item>

      <el-divider content-position="left">可观测性</el-divider>
      <el-form-item label="Trace采样率">
        <el-slider v-model="form.traceSampleRate" :step="0.05" :min="0.05" :max="1" show-input />
      </el-form-item>
      <el-form-item label="结构化日志">
        <el-switch v-model="form.structuredLog" />
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup lang="ts">
import { reactive } from 'vue'
import { ElMessage } from 'element-plus'

const defaults = {
  policyLinkage: false,
  opaEnabled: false,
  aggWindow: 300,
  highThreshold: 0.8,
  mediumThreshold: 0.5,
  traceSampleRate: 1,
  structuredLog: true,
}

const form = reactive({ ...defaults })

const save = () => {
  ElMessage.success('配置已保存（模拟）')
}

const rollback = () => {
  Object.assign(form, defaults)
  ElMessage.success('已回滚为默认配置')
}
</script>

<style scoped>
.between{display:flex;justify-content:space-between}
.settings-form{max-width:900px}
</style>
