<template>
  <div class="recommend-page">
    <div class="card intro-card">
      <div>
        <p class="eyebrow">Recommendation</p>
        <h2>智能推荐</h2>
        <p class="muted">结合你的收藏、评分和浏览行为，生成更贴近出行偏好的推荐清单。</p>
      </div>
      <div class="chips">
        <span>个性化推荐</span>
        <span>热门景点</span>
        <span>分类拓展</span>
      </div>
    </div>

    <div class="card tab-card">
      <el-tabs v-model="active">
        <el-tab-pane label="为你推荐" name="personal">
          <el-empty v-if="!user.isAuthed" description="请先登录后查看专属推荐" />
          <div v-else>
            <div class="grid">
              <movie-card
                v-for="m in personal.list"
                :key="m.id"
                :item="m"
                @click="$router.push(`/items/${m.id}`)"
              />
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../store/user'
import { getPersonalized } from '../api/recommend'
import MovieCard from '../components/movie-card.vue'

const user = useUserStore()
const active = ref('personal')
const personal = reactive({ list: [], page: 1, per_page: 10, total: 0 })

async function loadPersonal() {
  if (!user.isAuthed) return
  try {
    const { data } = await getPersonalized({ page: personal.page, per_page: personal.per_page })
    personal.list = data?.recommendations || []
    personal.total = data?.total || 0
  } catch (e) {
    personal.list = []
    personal.total = 0
    ElMessage.error(e?.response?.data?.message || '获取个性化推荐失败')
  }
}

onMounted(() => {
  loadPersonal()
})
</script>

<style scoped>
.recommend-page {
  display: grid;
  gap: 14px;
}

.intro-card {
  padding: 18px;
  display: flex;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.intro-card h2 {
  margin-top: 4px;
}

.eyebrow {
  margin: 0;
  font-size: 12px;
  letter-spacing: 1.5px;
  text-transform: uppercase;
  color: var(--theme-muted);
}

.muted {
  margin: 6px 0 0;
  color: var(--theme-muted);
  line-height: 1.7;
}

.chips {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.chips span {
  padding: 6px 10px;
  border-radius: 999px;
  border: 1px dashed rgba(53, 133, 88, 0.3);
  color: var(--theme-muted);
  font-size: 12px;
}

.tab-card {
  padding: 10px;
}

.grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 14px;
}

@media (max-width: 1200px) {
  .grid {
    grid-template-columns: repeat(4, 1fr);
  }
}

@media (max-width: 920px) {
  .grid {
    grid-template-columns: repeat(3, 1fr);
  }
}

@media (max-width: 640px) {
  .grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
