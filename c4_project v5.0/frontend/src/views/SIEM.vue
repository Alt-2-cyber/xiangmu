<template>
  <el-card>
    <template #header>
      <div class="between">
        <span>SIEM 事件流</span>
        <div>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" @click="addEvent">注入测试事件</el-button>
        </div>
      </div>
    </template>

    <el-form :inline="true" class="mb12">
      <el-form-item label="级别">
        <el-select v-model="filters.level" clearable style="width: 140px">
          <el-option label="critical" value="critical" />
          <el-option label="high" value="high" />
          <el-option label="medium" value="medium" />
        </el-select>
      </el-form-item>
      <el-form-item label="来源">
        <el-input v-model="filters.source" clearable style="width: 180px" />
      </el-form-item>
      <el-form-item>
        <el-button @click="sortByTime">按时间排序</el-button>
      </el-form-item>
    </el-form>

    <el-timeline>
      <el-timeline-item
        v-for="e in filteredEvents"
        :key="e.id"
        :timestamp="e.time"
        :type="e.level === 'critical' ? 'danger' : e.level === 'high' ? 'warning' : 'primary'"
      >
        <div class="line">
          <b>[{{ e.level.toUpperCase() }}]</b> {{ e.message }}
          <el-button type="primary" link @click="goAlert(e)">查看告警</el-button>
        </div>
      </el-timeline-item>
    </el-timeline>
  </el-card>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()

type EventItem = { id: string; level: 'critical'|'high'|'medium'; source: string; message: string; time: string }

const events = ref<EventItem[]>([
  { id: 'ev1', level: 'high', source: 'waf-gw', message: 'SQL injection pattern matched', time: '2026-03-26 11:21:00' },
  { id: 'ev2', level: 'medium', source: 'api-gateway', message: 'Burst traffic detected', time: '2026-03-26 11:18:00' },
  { id: 'ev3', level: 'critical', source: 'ids', message: 'Lateral movement behavior', time: '2026-03-26 11:12:00' },
])

const filters = reactive({ level: '', source: '' })

const filteredEvents = computed(() => {
  return events.value.filter(e =>
    (!filters.level || e.level === filters.level) &&
    (!filters.source || e.source.includes(filters.source))
  )
})

const sortByTime = () => {
  events.value = [...events.value].sort((a, b) => b.time.localeCompare(a.time))
}

const addEvent = () => {
  events.value.unshift({
    id: String(Date.now()),
    level: 'high',
    source: 'simulator',
    message: 'Manual injected SIEM event',
    time: new Date().toLocaleString(),
  })
}

const goAlert = (_e: EventItem) => {
  router.push('/alerts')
}

const reset = () => {
  filters.level = ''
  filters.source = ''
}
</script>

<style scoped>
.between{display:flex;justify-content:space-between}.mb12{margin-bottom:12px}.line{display:flex;gap:8px;align-items:center}
</style>
