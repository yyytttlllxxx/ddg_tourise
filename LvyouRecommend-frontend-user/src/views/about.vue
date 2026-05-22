<template>
  <div class="about-page">
    <div class="card hero-card">
      <p class="eyebrow">System</p>
      <h2 class="title">关于旅游规划系统</h2>
      <p class="intro">
        本系统面向日常旅行场景，提供景点浏览、筛选、收藏、评分、推荐、AI行程规划与社区交流等能力，帮助你更高效地发现并管理感兴趣的目的地。
      </p>
      <div class="hero-grid">
        <div class="pill-card">
          <strong>AI行程规划</strong>
          <span>按目的地、天数、预算和偏好生成每日路线与出行建议。</span>
        </div>
        <div class="pill-card">
          <strong>个性化推荐</strong>
          <span>结合收藏和评分记录生成专属清单，持续优化推荐效果。</span>
        </div>
        <div class="pill-card">
          <strong>景点检索</strong>
          <span>支持分类筛选与关键词搜索，快速定位目标景点。</span>
        </div>
        <div class="pill-card">
          <strong>社区讨论</strong>
          <span>发布帖子、参与回复，查看真实游玩反馈与讨论观点。</span>
        </div>
      </div>
    </div>

    <div class="card section-card">
      <h3 class="section">功能模块</h3>
      <div class="features">
        <div class="feature">
          <div class="feature-title">景点库</div>
          <p>展示热门与最新景点，支持多维筛选与排序。</p>
        </div>
        <div class="feature">
          <div class="feature-title">AI行程规划</div>
          <p>生成每日游玩路线、交通动线、预算分配与备选方案。</p>
        </div>
        <div class="feature">
          <div class="feature-title">景点推荐</div>
          <p>基于用户行为数据提供个性化推荐列表。</p>
        </div>
        <div class="feature">
          <div class="feature-title">社区讨论</div>
          <p>支持帖子发布、回复互动和内容浏览。</p>
        </div>
        <div class="feature">
          <div class="feature-title">个人中心</div>
          <p>维护资料、头像与密码，管理个人收藏与偏好。</p>
        </div>
      </div>
    </div>

    <div class="card section-card">
      <h3 class="section">使用说明</h3>
      <ol class="guide">
        <li>未登录状态可浏览首页、景点库与社区公开内容。</li>
        <li>登录后可收藏景点、发表评论并查看个性化推荐。</li>
        <li>AI行程规划可根据目的地、预算与偏好生成完整出游方案。</li>
        <li>顶部搜索支持按景点名、分类或关键词快速检索。</li>
      </ol>
      <div class="note">系统仅用于旅游内容规划、推荐与旅行交流，不会采集与服务无关的信息。</div>
    </div>

    <div class="card section-card">
      <h3 class="section">旅行寄语</h3>
      <div class="quotes-grid">
        <figure class="quote-card">
          <blockquote>好目的地值得反复探索与交流。</blockquote>
          <figcaption>常用引言</figcaption>
        </figure>
        <figure class="quote-card">
          <blockquote>每一次出发，都会带来新的体验。</blockquote>
          <figcaption>系统寄语</figcaption>
        </figure>
        <figure class="quote-card">
          <blockquote>把喜欢的景点加入收藏，随时规划行程。</blockquote>
          <figcaption>系统寄语</figcaption>
        </figure>
        <figure class="quote-card">
          <blockquote>记录评分与短评，会让推荐越来越贴合。</blockquote>
          <figcaption>系统寄语</figcaption>
        </figure>
      </div>
    </div>
  </div>
</template>

<script setup>
// 静态说明页
</script>

<style scoped>
.about-page {
  display: grid;
  gap: 16px;
}

.hero-card {
  padding: 20px 24px;
}

.section-card {
  padding: 18px 20px;
}

.eyebrow {
  margin: 0;
  text-transform: uppercase;
  letter-spacing: 1.6px;
  font-size: 12px;
  color: var(--theme-muted);
}

.intro {
  margin: 8px 0 10px;
  color: var(--theme-text);
  line-height: 1.85;
}

.section {
  margin: 6px 0 12px;
  font-weight: 700;
}

.hero-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 12px;
}

.pill-card {
  padding: 12px 14px;
  border-radius: 12px;
  border: 1px dashed rgba(53, 133, 88, 0.3);
  background: rgba(236, 247, 239, 0.76);
  display: grid;
  gap: 6px;
}

.pill-card span {
  color: var(--theme-muted);
  line-height: 1.7;
}

.features {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 12px;
}

.feature {
  padding: 12px 14px;
  border-radius: 12px;
  border: 1px solid rgba(53, 133, 88, 0.22);
  background: rgba(242, 249, 244, 0.86);
}

.feature-title {
  font-weight: 700;
  margin-bottom: 6px;
}

.feature p {
  margin: 0;
  color: var(--theme-muted);
  line-height: 1.7;
}

.guide {
  margin: 0;
  padding-left: 18px;
  line-height: 1.9;
}

.note {
  margin-top: 12px;
  color: var(--theme-muted);
}

.quotes-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 12px;
}

.quote-card {
  margin: 0;
  padding: 12px 14px;
  border-radius: 12px;
  border: 1px solid rgba(53, 133, 88, 0.22);
  background: rgba(242, 249, 244, 0.86);
}

.quote-card blockquote {
  margin: 0;
  line-height: 1.8;
  color: var(--theme-text);
}

.quote-card figcaption {
  margin-top: 8px;
  text-align: right;
  color: var(--theme-muted);
  font-size: 13px;
}
</style>
