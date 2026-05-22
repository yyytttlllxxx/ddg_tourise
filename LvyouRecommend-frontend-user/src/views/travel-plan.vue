<template>
  <div class="planner-page">
    <section class="card page-head">
      <div>
        <p class="eyebrow">AI Planner</p>
        <h2>AI行程规划</h2>
        <p class="muted">输入目的地、天数和偏好，实时生成可执行的每日路线。</p>
      </div>
      <div class="quick-actions">
        <el-button text type="primary" :disabled="loading" @click="fillExample('city')">城市周末</el-button>
        <el-button text type="primary" :disabled="loading" @click="fillExample('family')">亲子慢游</el-button>
        <el-button text type="primary" :disabled="loading" @click="fillExample('budget')">低预算</el-button>
      </div>
    </section>

    <section class="planner-grid">
      <div class="card form-panel">
        <el-form label-position="top" class="planner-form" @submit.prevent>
          <div class="form-grid">
            <el-form-item label="目的地" required>
              <el-input v-model="form.destination" placeholder="例如：杭州、西安、成都" maxlength="80" clearable />
            </el-form-item>

            <el-form-item label="出发地">
              <el-input v-model="form.departureCity" placeholder="例如：上海" maxlength="80" clearable />
            </el-form-item>

            <el-form-item label="行程天数">
              <el-input-number v-model="form.days" :min="1" :max="30" controls-position="right" />
            </el-form-item>

            <el-form-item label="出行时间">
              <el-input v-model="form.travelTime" placeholder="例如：6月中旬 / 国庆假期" maxlength="80" clearable />
            </el-form-item>

            <el-form-item label="出行人数">
              <el-input v-model="form.travelers" placeholder="例如：2人 / 亲子3人" maxlength="80" clearable />
            </el-form-item>

            <el-form-item label="预算">
              <el-input v-model="form.budget" placeholder="例如：人均2000元" maxlength="80" clearable />
            </el-form-item>
          </div>

          <el-form-item label="旅行节奏">
            <el-radio-group v-model="form.pace">
              <el-radio-button label="轻松" />
              <el-radio-button label="适中" />
              <el-radio-button label="紧凑" />
            </el-radio-group>
          </el-form-item>

          <el-form-item label="兴趣偏好">
            <el-checkbox-group v-model="form.preferences" class="preference-grid">
              <el-checkbox-button v-for="item in preferenceOptions" :key="item" :label="item" />
            </el-checkbox-group>
          </el-form-item>

          <el-form-item label="补充需求">
            <el-input
              v-model="form.extraRequirements"
              type="textarea"
              :rows="4"
              maxlength="800"
              show-word-limit
              placeholder="例如：少走路、带老人、想拍照、希望包含当地特色餐厅"
            />
          </el-form-item>

          <div class="form-actions">
            <el-button :disabled="loading" @click="resetForm">重置</el-button>
            <el-button v-if="loading" type="warning" plain @click="stopGenerate">停止生成</el-button>
            <el-button type="primary" :loading="loading" @click="onGenerate">
              {{ loading ? '流式生成中...' : '生成行程' }}
            </el-button>
          </div>
        </el-form>
      </div>

      <div class="card result-panel" :class="{ 'is-streaming': loading }">
        <div class="result-head">
          <div>
            <p class="eyebrow">Plan</p>
            <h3>规划结果</h3>
          </div>
          <div class="result-tools">
            <el-tag v-if="loading" type="warning" effect="plain">生成中</el-tag>
            <el-tag v-if="modelName" type="success" effect="plain">{{ modelName }}</el-tag>
          </div>
        </div>

        <el-empty v-if="!planText && !loading" description="填写信息后生成行程规划" />
        <el-empty v-else-if="!planText && loading" description="正在连接AI服务" />
        <article v-else ref="resultBody" class="plan-output" v-html="renderedPlan"></article>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import MarkdownIt from 'markdown-it'
import { streamTravelPlan } from '../api/ai'

const preferenceOptions = ['自然风光', '历史文化', '美食', '亲子', '摄影', '博物馆', '轻徒步', '夜景', '小众路线']
const markdown = new MarkdownIt({
  html: false,
  linkify: true,
  breaks: true
})

const defaultForm = () => ({
  destination: '',
  departureCity: '',
  days: 3,
  travelTime: '',
  travelers: '',
  budget: '',
  pace: '适中',
  preferences: [],
  extraRequirements: ''
})

const form = reactive(defaultForm())
const loading = ref(false)
const planText = ref('')
const modelName = ref('')
const resultBody = ref()
const abortController = ref()
const renderedPlan = computed(() => markdown.render(planText.value || ''))

function resetForm() {
  stopGenerate(false)
  Object.assign(form, defaultForm())
  planText.value = ''
  modelName.value = ''
}

function stopGenerate(showMessage = true) {
  if (abortController.value) {
    abortController.value.abort()
    abortController.value = null
  }
  if (loading.value && showMessage) {
    ElMessage.info('已停止生成')
  }
  loading.value = false
}

function fillExample(type) {
  const examples = {
    city: {
      destination: '杭州',
      departureCity: '上海',
      days: 3,
      travelTime: '周五晚到周日',
      travelers: '2人',
      budget: '人均1800元',
      pace: '适中',
      preferences: ['自然风光', '美食', '摄影'],
      extraRequirements: '希望住宿靠近地铁，路线不要过度绕路。'
    },
    family: {
      destination: '广州',
      departureCity: '深圳',
      days: 4,
      travelTime: '暑假',
      travelers: '2大1小',
      budget: '总预算6000元',
      pace: '轻松',
      preferences: ['亲子', '美食', '博物馆'],
      extraRequirements: '孩子8岁，午后需要安排休息时间。'
    },
    budget: {
      destination: '西安',
      departureCity: '郑州',
      days: 5,
      travelTime: '5月下旬',
      travelers: '1人',
      budget: '总预算2500元',
      pace: '紧凑',
      preferences: ['历史文化', '美食', '小众路线'],
      extraRequirements: '尽量选择公共交通和性价比住宿。'
    }
  }
  Object.assign(form, examples[type])
}

async function onGenerate() {
  if (!form.destination.trim()) {
    ElMessage.warning('请输入目的地')
    return
  }

  stopGenerate(false)
  loading.value = true
  planText.value = ''
  modelName.value = ''
  const controller = new AbortController()
  abortController.value = controller
  try {
    const payload = {
      ...form,
      destination: form.destination.trim(),
      preferences: [...form.preferences]
    }
    await streamTravelPlan(payload, {
      signal: controller.signal,
      onMeta: (meta) => {
        modelName.value = meta?.model || modelName.value
      },
      onDelta: (content) => {
        planText.value += content
        scrollResultToBottom()
      }
    })
    if (!planText.value) {
      ElMessage.warning('AI没有返回有效行程')
    }
  } catch (e) {
    if (e?.name !== 'AbortError') {
      ElMessage.error(e?.message || '生成行程失败')
    }
  } finally {
    if (abortController.value === controller) {
      abortController.value = null
    }
    loading.value = false
  }
}

function scrollResultToBottom() {
  nextTick(() => {
    if (resultBody.value) {
      resultBody.value.scrollTop = resultBody.value.scrollHeight
    }
  })
}

onBeforeUnmount(() => {
  stopGenerate(false)
})
</script>

<style scoped>
.planner-page {
  display: grid;
  gap: 14px;
}

.page-head {
  padding: 18px;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
}

.eyebrow {
  margin: 0;
  font-size: 12px;
  letter-spacing: 1.5px;
  text-transform: uppercase;
  color: var(--theme-muted);
}

.page-head h2,
.result-head h3 {
  margin-top: 4px;
}

.muted {
  margin: 6px 0 0;
  color: var(--theme-muted);
  line-height: 1.7;
}

.quick-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.planner-grid {
  display: grid;
  grid-template-columns: minmax(0, 0.95fr) minmax(0, 1.05fr);
  gap: 14px;
  align-items: start;
}

.form-panel,
.result-panel {
  padding: 18px;
}

.planner-form {
  position: relative;
  z-index: 1;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 14px;
}

.preference-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.preference-grid :deep(.el-checkbox-button__inner) {
  border-radius: 10px;
  border: 1px solid var(--line);
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.result-panel {
  min-height: 520px;
  max-height: calc(100vh - 178px);
  display: grid;
  grid-template-rows: auto minmax(0, 1fr);
  overflow: hidden;
}

.result-panel.is-streaming {
  border-color: rgba(216, 151, 43, 0.32);
}

.result-head {
  position: relative;
  z-index: 1;
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 10px;
  margin-bottom: 14px;
}

.result-tools {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  flex-wrap: wrap;
}

.plan-output {
  position: relative;
  z-index: 1;
  margin: 0;
  min-height: 0;
  overflow: auto;
  padding-right: 6px;
  white-space: normal;
  word-break: break-word;
  line-height: 1.85;
  color: var(--theme-text);
  font-size: 15px;
}

.plan-output :deep(h1),
.plan-output :deep(h2),
.plan-output :deep(h3),
.plan-output :deep(h4) {
  margin: 18px 0 8px;
  color: var(--theme-text);
  line-height: 1.35;
}

.plan-output :deep(h1) {
  font-size: 24px;
}

.plan-output :deep(h2) {
  font-size: 21px;
}

.plan-output :deep(h3) {
  font-size: 18px;
}

.plan-output :deep(h4) {
  font-size: 16px;
}

.plan-output :deep(p) {
  margin: 8px 0;
}

.plan-output :deep(ul),
.plan-output :deep(ol) {
  margin: 8px 0 12px;
  padding-left: 22px;
}

.plan-output :deep(li) {
  margin: 5px 0;
}

.plan-output :deep(strong) {
  color: var(--theme-primary-600);
  font-weight: 700;
}

.plan-output :deep(hr) {
  margin: 18px 0;
  border: none;
  border-top: 1px solid var(--line);
}

.plan-output :deep(blockquote) {
  margin: 12px 0;
  padding: 8px 12px;
  border-left: 3px solid var(--theme-primary);
  border-radius: 8px;
  color: var(--theme-muted);
  background: rgba(236, 247, 239, 0.72);
}

.plan-output :deep(code) {
  padding: 2px 5px;
  border-radius: 6px;
  background: rgba(53, 133, 88, 0.1);
}

@media (max-width: 980px) {
  .planner-grid,
  .form-grid {
    grid-template-columns: 1fr;
  }

  .result-panel {
    min-height: 360px;
    max-height: none;
  }
}
</style>
