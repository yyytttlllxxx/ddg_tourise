<template>
  <div class="collections-page">
    <div class="card heading-card">
      <p class="eyebrow">My Collection</p>
      <h2>我的收藏景点</h2>
      <p class="muted">统一管理你收藏的内容，可随时进入详情继续出行或取消收藏。</p>
    </div>

    <el-empty v-if="list.length === 0" description="暂未收藏景点" />

    <div v-else class="grid">
      <div class="card item-card" v-for="m in list" :key="m.id">
        <movie-card :item="m" @click="$router.push(`/items/${m.id}`)" />
        <div class="item-actions">
          <el-popconfirm title="确认取消收藏该景点？" @confirm="remove(m.id)">
            <template #reference>
              <el-button type="danger" text>取消收藏</el-button>
            </template>
          </el-popconfirm>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getCollections } from '../api/user'
import { uncollectItem } from '../api/items'
import MovieCard from '../components/movie-card.vue'

const list = ref([])

async function load() {
  try {
    const { data } = await getCollections()
    list.value = data?.items || data || []
  } catch {
    list.value = []
  }
}

async function remove(id) {
  try {
    await uncollectItem(id)
    list.value = list.value.filter((i) => i.id !== id)
    ElMessage.success('已取消收藏')
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '取消收藏失败')
  }
}

onMounted(load)
</script>

<style scoped>
.collections-page {
  display: grid;
  gap: 12px;
}

.heading-card {
  padding: 16px;
}

.eyebrow {
  margin: 0;
  font-size: 12px;
  letter-spacing: 1.4px;
  text-transform: uppercase;
  color: var(--theme-muted);
}

.heading-card h2 {
  margin-top: 4px;
}

.muted {
  margin: 6px 0 0;
  color: var(--theme-muted);
  line-height: 1.7;
}

.grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}

.item-card {
  padding: 10px;
}

.item-actions {
  display: flex;
  justify-content: flex-end;
  padding: 8px 4px 0;
}

@media (max-width: 1200px) {
  .grid {
    grid-template-columns: repeat(3, 1fr);
  }
}

@media (max-width: 920px) {
  .grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
