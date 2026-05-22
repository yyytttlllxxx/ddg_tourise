<template>
  <div class="home-page">
    <section class="hero-block">
      <BannerCarousel />
    </section>

    <section class="card section-card">
      <div class="section-head">
        <h2>热门景点</h2>
        <RouterLink class="more" to="/items">查看全部</RouterLink>
      </div>
      <div class="grid">
        <MovieCard v-for="m in popular" :key="m.id" :item="m" @click="$router.push(`/items/${m.id}`)" />
      </div>
    </section>

    <section class="card section-card">
      <div class="section-head">
        <h2>最新更新</h2>
        <RouterLink class="more" to="/items">继续浏览</RouterLink>
      </div>
      <div class="grid">
        <MovieCard v-for="m in news" :key="m.id" :item="m" @click="$router.push(`/items/${m.id}`)" />
      </div>
    </section>

    <section class="card planner-card">
      <div>
        <p class="eyebrow">AI Planner</p>
        <h2>智能行程规划</h2>
        <p>按目的地、天数、预算和偏好生成每日路线，快速得到完整出游方案。</p>
      </div>
      <RouterLink class="planner-link" to="/travel-plan">开始规划</RouterLink>
    </section>

    <section class="card section-card" v-if="user.isAuthed">
      <div class="section-head">
        <h2>为你推荐</h2>
        <RouterLink class="more" to="/recommend">查看全部</RouterLink>
      </div>
      <div class="grid">
        <MovieCard v-for="m in personalized" :key="m.id" :item="m" @click="$router.push(`/items/${m.id}`)" />
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref } from "vue"
import { useUserStore } from "../store/user"
import { getPopular, getNew, getPersonalized } from "../api/recommend"
import BannerCarousel from "../components/banner-carousel.vue"
import MovieCard from "../components/movie-card.vue"

const user = useUserStore()
const popular = ref([])
const news = ref([])
const personalized = ref([])

onMounted(async () => {
  try {
    const [p, n] = await Promise.all([
      getPopular({ limit: 12 }),
      getNew({ limit: 12 })
    ])
    popular.value = p.data?.items || []
    news.value = n.data?.items || []
  } catch {
    popular.value = []
    news.value = []
  }

  if (user.isAuthed) {
    try {
      const { data } = await getPersonalized({ page: 1, per_page: 12 })
      personalized.value = data?.recommendations || []
    } catch {
      personalized.value = []
    }
  }
})
</script>

<style scoped>
.home-page {
  display: grid;
  gap: 16px;
}

.hero-block {
  padding: 0;
}

.section-card {
  padding: 14px 14px 16px;
}

.planner-card {
  padding: 18px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
}

.planner-card h2 {
  margin-top: 4px;
}

.planner-card p:not(.eyebrow) {
  margin: 6px 0 0;
  color: var(--theme-muted);
  line-height: 1.7;
}

.eyebrow {
  margin: 0;
  font-size: 12px;
  letter-spacing: 1.5px;
  text-transform: uppercase;
  color: var(--theme-muted);
}

.planner-link {
  position: relative;
  z-index: 1;
  padding: 10px 16px;
  border-radius: 12px;
  color: #fff;
  font-weight: 700;
  background: linear-gradient(135deg, var(--theme-primary), var(--theme-primary-600));
  box-shadow: 0 10px 18px rgba(31, 101, 64, 0.22);
}

.section-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin: 2px 4px 14px;
  gap: 10px;
}

.more {
  font-size: 14px;
  font-weight: 600;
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

@media (max-width: 980px) {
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
