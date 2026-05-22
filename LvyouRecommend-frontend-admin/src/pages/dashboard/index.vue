<template>
  <div class="dashboard-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">数据看板</h2>
        <p class="page-desc">旅游运营态势与核心指标一览</p>
      </div>
      <div class="page-actions">
        <el-button type="primary" :icon="Refresh" @click="refreshAll" :loading="loading">
          刷新数据
        </el-button>
      </div>
    </div>

    <el-row :gutter="16" class="stats-row">
      <el-col :span="6" v-for="(card, index) in statsCards" :key="card.key">
        <div class="kpi-card" :class="'kpi-card-' + (index + 1)">
          <div class="kpi-icon">
            <el-icon :size="24"><component :is="card.icon" /></el-icon>
          </div>
          <div class="kpi-content">
            <div class="kpi-label">{{ card.label }}</div>
            <div class="kpi-value">{{ formatStatValue(stat[card.key]) }}</div>
            <div class="kpi-trend" v-if="card.trend !== null && card.trend !== undefined">
              <el-icon :size="12">
                <component :is="card.trend >= 0 ? ArrowUp : ArrowDown" />
              </el-icon>
              <span>{{ Math.abs(card.trend) }}%</span>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :span="16">
        <div class="card chart-card">
          <div class="card-header">
            <h3 class="chart-title">
              <el-icon><TrendCharts /></el-icon>
              热门景点浏览与收藏
            </h3>
            <el-button text size="small" @click="buildLineOption">更新图表</el-button>
          </div>
          <v-chart class="chart" :option="lineOption" autoresize />
        </div>
      </el-col>
      <el-col :span="8">
        <div class="card chart-card">
          <div class="card-header">
            <h3 class="chart-title">
              <el-icon><PieChart /></el-icon>
              目的地分类占比
            </h3>
            <el-button text size="small" @click="buildPieOption">更新图表</el-button>
          </div>
          <v-chart class="chart" :option="pieOption" autoresize />
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="bottom-row">
      <el-col :span="12">
        <div class="card chart-card">
          <div class="card-header">
            <h3 class="chart-title">
              <el-icon><Collection /></el-icon>
              热门景点互动
            </h3>
            <el-button text size="small" @click="buildBarOption">更新图表</el-button>
          </div>
          <v-chart class="chart" :option="barOption" autoresize />
        </div>
      </el-col>

      <el-col :span="12">
        <div class="card chart-card status-card">
          <div class="card-header">
            <h3 class="chart-title">
              <el-icon><Clock /></el-icon>
              系统运行状态
            </h3>
            <el-tag type="success" size="small">运行稳定</el-tag>
          </div>
          <div class="status-grid">
            <div class="status-item" v-for="item in statusMetrics" :key="item.label">
              <span class="status-label">{{ item.label }}</span>
              <strong class="status-value">{{ item.value }}</strong>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { api } from '@/api/http'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { BarChart, PieChart as EPieChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent, TitleComponent } from 'echarts/components'
import VChart from 'vue-echarts'
import { UserFilled, Reading, ChatDotSquare, MessageBox, Collection, Refresh, TrendCharts, PieChart, Clock, ArrowUp, ArrowDown } from '@element-plus/icons-vue'

use([CanvasRenderer, BarChart, EPieChart, GridComponent, TooltipComponent, LegendComponent, TitleComponent])

const stat = ref({})
const loading = ref(false)
const currentTime = ref('')
let timeOffset = 0
const shanghaiDateTimeFormatter = new Intl.DateTimeFormat('zh-CN', {
  timeZone: 'Asia/Shanghai',
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  second: '2-digit',
  hourCycle: 'h23'
})

const statsMeta = [
  { key: 'total_users', label: '总用户数', icon: UserFilled, trendType: 'users' },
  { key: 'total_items', label: '在库景点', icon: Reading, trendType: 'items' },
  { key: 'total_comments', label: '评论总量', icon: ChatDotSquare, trendType: 'comments' },
  { key: 'total_forum_posts', label: '游记帖子', icon: MessageBox, trendType: 'forum' },
]

const statsCards = computed(() => statsMeta.map((meta) => ({
  ...meta,
  trend: calcTrend(meta.trendType)
})))

const lineOption = ref({})
const barOption = ref({})
const pieOption = ref({})

function formatStatValue(value) {
  if (typeof value !== 'number') return '-'
  if (value >= 10000) return (value / 10000).toFixed(1) + 'w'
  if (value >= 1000) return (value / 1000).toFixed(1) + 'k'
  return value.toLocaleString()
}

function getPopularItemsData() {
  const items = Array.isArray(stat.value.popular_items) ? stat.value.popular_items : []
  const sorted = [...items].sort((a, b) => (b.view_count || 0) - (a.view_count || 0))
  if (sorted.length === 0) {
    return [{ name: '暂无数据', view_count: 0, collect_count: 0, like_count: 0, comment_count: 0 }]
  }
  return sorted
}

function getLatestMonthlyValue(key) {
  const monthly = stat.value.monthly_trend
  if (!monthly || !Array.isArray(monthly[key]) || !monthly[key].length) return null
  return monthly[key][monthly[key].length - 1]
}

function calcTrend(type) {
  switch (type) {
    case 'users':
      if (!stat.value.total_users) return null
      return Math.round(((stat.value.new_users_week || 0) / stat.value.total_users) * 100)
    case 'items': {
      const latest = getLatestMonthlyValue('new_items')
      if (!stat.value.total_items || latest === null) return null
      return Math.round((latest / stat.value.total_items) * 100)
    }
    case 'comments': {
      const latest = getLatestMonthlyValue('new_comments')
      if (!stat.value.total_comments || latest === null) return null
      return Math.round((latest / stat.value.total_comments) * 100)
    }
    case 'forum':
      if (!stat.value.total_users || stat.value.active_users_today === undefined) return null
      return Math.round(((stat.value.active_users_today || 0) / stat.value.total_users) * 100)
    default:
      return null
  }
}

async function fetchStat() {
  loading.value = true
  try {
    const { data } = await api.get('/admin/statistics')
    stat.value = data || {}
    syncServerTime(stat.value.server_time)
  } catch (error) {
    console.error('获取统计数据失败:', error)
  } finally {
    loading.value = false
  }
}

async function refreshAll() {
  await fetchStat()
  buildCharts()
}

function buildCharts() {
  buildLineOption()
  buildPieOption()
  buildBarOption()
}

function buildLineOption() {
  const popularItems = getPopularItemsData()
  const labels = popularItems.map((item, index) => item.name || '景点' + (index + 1))
  const views = popularItems.map((item) => item.view_count || 0)
  const collects = popularItems.map((item) => item.collect_count || 0)

  lineOption.value = {
    textStyle: { color: '#4a705c', fontFamily: 'Inter' },
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    legend: { data: ['浏览量', '收藏量'], right: 10 },
    grid: { left: '3%', right: '3%', bottom: '6%', top: '12%', containLabel: true },
    xAxis: { type: 'category', data: labels, axisLine: { lineStyle: { color: '#8fc8a5' } } },
    yAxis: { type: 'value', axisLine: { lineStyle: { color: '#8fc8a5' } }, splitLine: { lineStyle: { color: 'rgba(52, 133, 87, 0.16)' } } },
    series: [
      {
        name: '浏览量',
        type: 'bar',
        barWidth: 18,
        itemStyle: { color: '#2f9d66', borderRadius: [8, 8, 0, 0] },
        data: views
      },
      {
        name: '收藏量',
        type: 'bar',
        barWidth: 18,
        itemStyle: { color: '#47b37a', borderRadius: [8, 8, 0, 0] },
        data: collects
      }
    ]
  }
}

function buildPieOption() {
  const categories = stat.value.category_distribution || stat.value.popular_categories || []
  const data = categories.map((cat) => ({
    name: sanitizeCategoryName(cat.name),
    value: typeof cat.item_count === 'number'
      ? cat.item_count
      : (typeof cat.count === 'number' ? cat.count : 0)
  }))

  pieOption.value = {
    tooltip: { trigger: 'item' },
    legend: {
      type: 'scroll',
      orient: 'vertical',
      right: 6,
      top: 'middle',
      textStyle: {
        width: 72,
        overflow: 'truncate',
        ellipsis: '...'
      }
    },
    series: [
      {
        name: '分类占比',
        type: 'pie',
        radius: ['32%', '58%'],
        center: ['34%', '48%'],
        avoidLabelOverlap: false,
        itemStyle: { borderRadius: 12, borderColor: '#f7fcff', borderWidth: 2 },
        label: { formatter: '{b}\n{d}%' },
        data,
        color: ['#2f9d66', '#47b37a', '#8bd9aa', '#d74b5f', '#6f8f7f']
      }
    ]
  }
}

function buildBarOption() {
  const popularItems = getPopularItemsData()
  const labels = popularItems.map((item, index) => item.name || '景点' + (index + 1))
  const likes = popularItems.map((item) => item.like_count || 0)
  const comments = popularItems.map((item) => item.comment_count || 0)

  barOption.value = {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    legend: { data: ['点赞数', '评论数'] },
    grid: { left: '3%', right: '3%', bottom: '6%', top: '12%', containLabel: true },
    xAxis: { type: 'category', data: labels, axisLine: { lineStyle: { color: '#8fc8a5' } } },
    yAxis: { type: 'value', axisLine: { lineStyle: { color: '#8fc8a5' } }, splitLine: { lineStyle: { color: 'rgba(52, 133, 87, 0.14)' } } },
    series: [
      { name: '点赞数', type: 'bar', data: likes, barWidth: 18, itemStyle: { color: '#2f9d66', borderRadius: [8, 8, 0, 0] } },
      { name: '评论数', type: 'bar', data: comments, barWidth: 18, itemStyle: { color: '#47b37a', borderRadius: [8, 8, 0, 0] } }
    ]
  }
}

function syncServerTime(serverTime) {
  if (!serverTime) {
    timeOffset = 0
    return
  }
  const serverMs = parseServerTime(serverTime)
  if (Number.isNaN(serverMs)) {
    timeOffset = 0
    return
  }
  timeOffset = serverMs - Date.now()
  updateCurrentTime()
}

function updateCurrentTime() {
  const now = new Date(Date.now() + timeOffset)
  currentTime.value = shanghaiDateTimeFormatter.format(now)
}

function parseServerTime(serverTime) {
  const raw = String(serverTime || '').trim()
  if (!raw) return Number.NaN
  // 后端返回 UTC 时间但无时区标记时，显式按 UTC 解析。
  const normalizedRaw = raw.replace(' ', 'T')
  const normalized = /([zZ]|[+-]\d{2}:?\d{2})$/.test(normalizedRaw)
    ? normalizedRaw
    : `${normalizedRaw}Z`
  return Date.parse(normalized)
}

function sanitizeCategoryName(name) {
  const text = String(name || '')
    .replace(/\\n/g, ' ')
    .replace(/\r?\n/g, ' ')
    .trim()
  return text || '未命名'
}

const statusMetrics = computed(() => [
  { label: '服务器时间', value: currentTime.value || '-' },
  { label: '今日新增用户', value: formatStatValue(stat.value.new_users_today) },
  { label: '本周新增用户', value: formatStatValue(stat.value.new_users_week) },
  { label: '本月新增用户', value: formatStatValue(stat.value.new_users_month) },
  { label: '今日活跃用户', value: formatStatValue(stat.value.active_users_today) },
  { label: '行为数据总量', value: formatStatValue(stat.value.total_behaviors) }
])

let timeInterval = null

onMounted(() => {
  refreshAll()
  updateCurrentTime()
  timeInterval = setInterval(updateCurrentTime, 1000)
})

onUnmounted(() => {
  if (timeInterval) clearInterval(timeInterval)
})
</script>

<style scoped>
.dashboard-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.stats-row {
  margin-bottom: 2px;
}

.kpi-card {
  display: flex;
  align-items: center;
  gap: 14px;
  height: 120px;
  padding: 18px;
  border-radius: 18px;
  border: 1px solid rgba(52, 133, 87, 0.2);
  background: linear-gradient(160deg, rgba(255, 255, 255, 0.95), rgba(232, 247, 237, 0.9));
  box-shadow: 0 12px 24px rgba(36, 95, 168, 0.12);
}

.kpi-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  border-radius: 14px;
  color: #fff;
  background: linear-gradient(140deg, #56bf83, #2b8758);
}

.kpi-card-2 .kpi-icon {
  background: linear-gradient(140deg, #65c597, #2f8f67);
}

.kpi-card-3 .kpi-icon {
  background: linear-gradient(140deg, #8acfaa, #3f9b6f);
}

.kpi-card-4 .kpi-icon {
  background: linear-gradient(140deg, #74c89f, #3b9a70);
}

.kpi-content {
  min-width: 0;
}

.kpi-label {
  font-size: 13px;
  color: var(--paper-text-muted);
}

.kpi-value {
  margin-top: 2px;
  font-size: 30px;
  line-height: 1.1;
  font-weight: 700;
  color: var(--paper-text);
}

.kpi-trend {
  margin-top: 6px;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 12px;
  color: var(--paper-success);
  background: rgba(22, 163, 116, 0.14);
}

.bottom-row {
  margin-top: 4px;
}

.chart-card {
  height: 416px;
  display: flex;
  flex-direction: column;
}

.chart-title {
  margin: 0;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  color: var(--paper-text);
}

.chart {
  flex: 1;
  min-height: 288px;
}

.status-card {
  height: 416px;
}

.status-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.status-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px;
  border-radius: 12px;
  border: 1px solid rgba(52, 133, 87, 0.18);
  background: rgba(232, 247, 237, 0.62);
}

.status-label {
  font-size: 12px;
  color: var(--paper-text-muted);
}

.status-value {
  font-size: 15px;
  color: var(--paper-text);
}

@media (max-width: 1280px) {
  .kpi-card {
    height: 112px;
  }

  .kpi-value {
    font-size: 24px;
  }
}

@media (max-width: 1024px) {
  .chart-card,
  .status-card {
    height: auto;
  }

  .chart {
    min-height: 250px;
  }

  .status-grid {
    grid-template-columns: 1fr;
  }
}
</style>
