<template>
  <div class="dashboard">
    <!-- 统计卡片 -->
    <el-row :gutter="20" class="stats-row">
      <el-col :span="6" v-for="stat in statsCards" :key="stat.title">
        <el-card class="stat-card" :body-style="{ padding: '20px' }">
          <div class="stat-content">
            <div class="stat-icon" :style="{ backgroundColor: stat.color }">
              <el-icon :size="32"><component :is="stat.icon" /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stat.value }}</div>
              <div class="stat-title">{{ stat.title }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表区域 -->
    <el-row :gutter="20" class="charts-row">
      <!-- 攻击趋势图 -->
      <el-col :span="16">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>攻击趋势</span>
              <el-radio-group v-model="trendRange" size="small">
                <el-radio-button label="7d">近7天</el-radio-button>
                <el-radio-button label="30d">近30天</el-radio-button>
              </el-radio-group>
            </div>
          </template>
          <div ref="trendChartRef" class="chart-container"></div>
        </el-card>
      </el-col>

      <!-- 告警分布 -->
      <el-col :span="8">
        <el-card>
          <template #header>
            <span>告警级别分布</span>
          </template>
          <div ref="alertPieChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="charts-row">
      <!-- 攻击类型 TOP5 -->
      <el-col :span="12">
        <el-card>
          <template #header>
            <span>攻击类型 TOP5</span>
          </template>
          <div ref="attackTypeChartRef" class="chart-container"></div>
        </el-card>
      </el-col>

      <!-- 最近告警 -->
      <el-col :span="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>最近告警</span>
              <el-button type="primary" link @click="goToAlerts">
                查看全部
              </el-button>
            </div>
          </template>
          <el-table :data="recentAlerts" style="width: 100%">
            <el-table-column prop="level" label="级别" width="80">
              <template #default="{ row }">
                <el-tag :type="getLevelType(row.level)">
                  {{ row.level }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="title" label="标题" show-overflow-tooltip />
            <el-table-column prop="timestamp" label="时间" width="180" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import { dashboardApi, alertApi } from '@/api'
import { ElMessage } from 'element-plus'
import type { ECharts } from 'echarts'
import { useAlertStore } from '@/stores/alert'

const router = useRouter()
const alertStore = useAlertStore()

// 统计数据
const stats = ref({
  totalAttacks: 0,
  blockedAttacks: 0,
  blockRate: 0,
  activeAlerts: 0,
  activePolicies: 0,
})

// 统计卡片配置
const statsCards = ref([
  {
    title: '总攻击次数',
    value: 0,
    icon: 'Aim',
    color: '#409eff',
  },
  {
    title: '已拦截',
    value: 0,
    icon: 'DocumentChecked',
    color: '#67c23a',
  },
  {
    title: '拦截率',
    value: '0%',
    icon: 'Warning',
    color: '#e6a23c',
  },
  {
    title: '活跃告警',
    value: 0,
    icon: 'Bell',
    color: '#f56c6c',
  },
])

// 趋势图时间范围
const trendRange = ref('7d')

// 最近告警
const recentAlerts = ref<any[]>([])

// 图表实例
const trendChartRef = ref<HTMLElement>()
const alertPieChartRef = ref<HTMLElement>()
const attackTypeChartRef = ref<HTMLElement>()
let trendChart: ECharts | null = null
let alertPieChart: ECharts | null = null
let attackTypeChart: ECharts | null = null

// 获取统计数据
const fetchStats = async () => {
  try {
    const data = await dashboardApi.getStats()
    stats.value = data

    // 更新统计卡片
    statsCards.value[0].value = data.totalAttacks
    statsCards.value[1].value = data.blockedAttacks
    statsCards.value[2].value = `${data.blockRate.toFixed(1)}%`
    statsCards.value[3].value = data.activeAlerts
  } catch (error) {
    console.error('Fetch stats failed:', error)
    ElMessage.error('获取统计数据失败')
    statsCards.value[0].value = 0
    statsCards.value[1].value = 0
    statsCards.value[2].value = '0%'
    statsCards.value[3].value = 0
  }
}

// 获取最近告警
const fetchRecentAlerts = async () => {
  try {
    const data = await alertApi.getList({ size: 5 })
    recentAlerts.value = data.content
  } catch (error) {
    console.error('Fetch alerts failed:', error)
    ElMessage.error('获取最近告警失败')
    recentAlerts.value = []
  }
}

// 初始化趋势图
const initTrendChart = () => {
  if (!trendChartRef.value) return

  trendChart = echarts.init(trendChartRef.value)
  const option = {
    tooltip: {
      trigger: 'axis',
    },
    legend: {
      data: ['攻击次数', '拦截次数'],
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true,
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: ['03-17', '03-18', '03-19', '03-20', '03-21', '03-22', '03-23'],
    },
    yAxis: {
      type: 'value',
    },
    series: [
      {
        name: '攻击次数',
        type: 'line',
        smooth: true,
        data: [1820, 1932, 1901, 2034, 2090, 2140, 2280],
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(64, 158, 255, 0.3)' },
            { offset: 1, color: 'rgba(64, 158, 255, 0.1)' },
          ]),
        },
        lineStyle: {
          color: '#409eff',
        },
        itemStyle: {
          color: '#409eff',
        },
      },
      {
        name: '拦截次数',
        type: 'line',
        smooth: true,
        data: [1720, 1832, 1801, 1934, 1990, 2040, 2180],
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(103, 194, 58, 0.3)' },
            { offset: 1, color: 'rgba(103, 194, 58, 0.1)' },
          ]),
        },
        lineStyle: {
          color: '#67c23a',
        },
        itemStyle: {
          color: '#67c23a',
        },
      },
    ],
  }
  trendChart.setOption(option)
}

// 初始化告警分布饼图
const initAlertPieChart = () => {
  if (!alertPieChartRef.value) return

  alertPieChart = echarts.init(alertPieChartRef.value)
  const option = {
    tooltip: {
      trigger: 'item',
    },
    legend: {
      orient: 'vertical',
      left: 'left',
    },
    series: [
      {
        name: '告警级别',
        type: 'pie',
        radius: '50%',
        data: [
          { value: 5, name: 'Critical', itemStyle: { color: '#f56c6c' } },
          { value: 15, name: 'High', itemStyle: { color: '#e6a23c' } },
          { value: 30, name: 'Medium', itemStyle: { color: '#409eff' } },
          { value: 50, name: 'Low', itemStyle: { color: '#909399' } },
        ],
        emphasis: {
          itemStyle: {
            shadowBlur: 10,
            shadowOffsetX: 0,
            shadowColor: 'rgba(0, 0, 0, 0.5)',
          },
        },
      },
    ],
  }
  alertPieChart.setOption(option)
}

// 初始化攻击类型柱状图
const initAttackTypeChart = () => {
  if (!attackTypeChartRef.value) return

  attackTypeChart = echarts.init(attackTypeChartRef.value)
  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow',
      },
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true,
    },
    xAxis: {
      type: 'value',
    },
    yAxis: {
      type: 'category',
      data: ['SQL注入', 'XSS', '路径遍历', '命令注入', 'SSRF'],
    },
    series: [
      {
        name: '攻击次数',
        type: 'bar',
        data: [3200, 2800, 2100, 1800, 1500],
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#409eff' },
            { offset: 1, color: '#67c23a' },
          ]),
        },
      },
    ],
  }
  attackTypeChart.setOption(option)
}

// 获取告警级别类型
const getLevelType = (level: string): 'primary' | 'success' | 'warning' | 'info' | 'danger' => {
  const types: Record<string, 'primary' | 'success' | 'warning' | 'info' | 'danger'> = {
    critical: 'danger',
    high: 'warning',
    medium: 'primary',
    low: 'info',
  }
  return types[level] || 'info'
}

// 跳转到告警页面
const goToAlerts = () => {
  router.push('/alerts')
}

// 窗口大小变化时重新调整图表
const handleResize = () => {
  trendChart?.resize()
  alertPieChart?.resize()
  attackTypeChart?.resize()
}

// 监听时间范围变化
watch(trendRange, () => {
  fetchStats()
})

watch(
  () => alertStore.alerts.length,
  () => {
    if (!alertStore.alerts.length) return

    const merged = [...alertStore.alerts, ...recentAlerts.value]
    const map = new Map<string, any>()
    merged.forEach((a) => {
      if (a?.id) map.set(a.id, a)
    })
    recentAlerts.value = Array.from(map.values()).slice(0, 5)

    const current = statsCards.value[3].value
    const n = typeof current === 'number' ? current : Number(current) || 0
    statsCards.value[3].value = n + 1

    if (trendChart) {
      const option = trendChart.getOption()
      const xData = (option.xAxis?.[0] as any)?.data || []
      const s0 = (option.series?.[0] as any)?.data || []
      const s1 = (option.series?.[1] as any)?.data || []
      const now = new Date()
      const label = `${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`

      if (xData[xData.length - 1] !== label) {
        xData.push(label)
        s0.push((s0[s0.length - 1] || 0) + 1)
        s1.push((s1[s1.length - 1] || 0) + 1)
      } else {
        s0[s0.length - 1] = (s0[s0.length - 1] || 0) + 1
        s1[s1.length - 1] = (s1[s1.length - 1] || 0) + 1
      }

      while (xData.length > 14) {
        xData.shift()
        s0.shift()
        s1.shift()
      }

      trendChart.setOption({
        xAxis: [{ data: xData }],
        series: [{ data: s0 }, { data: s1 }],
      })
    }
  }
)

onMounted(() => {
  fetchStats()
  fetchRecentAlerts()
  initTrendChart()
  initAlertPieChart()
  initAttackTypeChart()
  if (!alertStore.connected) {
    alertStore.connectWebSocket()
  }
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  trendChart?.dispose()
  alertPieChart?.dispose()
  attackTypeChart?.dispose()
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped lang="scss">
.dashboard {
  .stats-row {
    margin-bottom: 20px;

    .stat-card {
      .stat-content {
        display: flex;
        align-items: center;
        gap: 20px;

        .stat-icon {
          width: 64px;
          height: 64px;
          border-radius: 8px;
          display: flex;
          align-items: center;
          justify-content: center;
          color: #fff;
        }

        .stat-info {
          .stat-value {
            font-size: 28px;
            font-weight: bold;
            color: #333;
          }

          .stat-title {
            font-size: 14px;
            color: #999;
            margin-top: 5px;
          }
        }
      }
    }
  }

  .charts-row {
    margin-bottom: 20px;

    .card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
    }

    .chart-container {
      width: 100%;
      height: 300px;
    }
  }
}
</style>
