import { createRouter, createWebHashHistory } from 'vue-router'
import { useUserStore } from '../store/user'

const Login = () => import('../views/login.vue')
const Register = () => import('../views/register.vue')
const Home = () => import('../views/home.vue')
const Items = () => import('../views/items.vue')
const ItemDetail = () => import('../views/item-detail.vue')
const Recommend = () => import('../views/recommend.vue')
const TravelPlan = () => import('../views/travel-plan.vue')
const Forum = () => import('../views/forum.vue')
const ForumDetail = () => import('../views/forum-detail.vue')
const Collections = () => import('../views/collections.vue')
const Profile = () => import('../views/profile.vue')
const About = () => import('../views/about.vue')

const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/', name: 'home', component: Home },
    { path: '/login', name: 'login', component: Login, meta: { guestOnly: true } },
    { path: '/register', name: 'register', component: Register, meta: { guestOnly: true } },
    { path: '/items', name: 'items', component: Items },
    { path: '/items/:id', name: 'item-detail', component: ItemDetail, props: true },
    { path: '/recommend', name: 'recommend', component: Recommend, meta: { requiresAuth: true } },
    { path: '/travel-plan', name: 'travel-plan', component: TravelPlan },
    { path: '/forum', name: 'forum', component: Forum },
    { path: '/forum/:id', name: 'forum-detail', component: ForumDetail, props: true },
    { path: '/collections', name: 'collections', component: Collections, meta: { requiresAuth: true } },
    { path: '/profile', name: 'profile', component: Profile, meta: { requiresAuth: true } },
    { path: '/about', name: 'about', component: About },
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ],
  scrollBehavior() { return { top: 0 } }
})

router.beforeEach((to, from, next) => {
  const user = useUserStore()
  if (to.meta.requiresAuth && !user.isAuthed) {
    next({ name: 'login', query: { redirect: to.fullPath } })
  } else if (to.meta.guestOnly && user.isAuthed) {
    next({ name: 'home' })
  } else {
    next()
  }
})

export default router
