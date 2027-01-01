import { createRouter, createWebHistory } from 'vue-router'
import { FEATURES } from '@/constants/features'

// Hidden features resolve to a route-level redirect, so the view is never loaded.
const gated = (enabled, record) => enabled ? record : { path: record.path, redirect: '/dashboard' }

const routes = [
  { path: '/', redirect: '/dashboard' },
  {
    path: '/',
    component: () => import('@/components/AppShell.vue'),
    children: [
      { path: 'dashboard',          component: () => import('@/views/DashboardView.vue') },
      { path: 'dashboard/timeline', component: () => import('@/views/TimelineView.vue') },
      gated(FEATURES.memories, { path: 'memories',          component: () => import('@/views/MemoriesView.vue') }),
      gated(FEATURES.memories, { path: 'memories/:id',      component: () => import('@/views/MemoryDetailView.vue'), props: true }),
      gated(FEATURES.gallery,  { path: 'gallery',           component: () => import('@/views/GalleryView.vue') }),
      gated(FEATURES.gallery,  { path: 'gallery/:folderId', component: () => import('@/views/GalleryFolderView.vue'), props: true }),
      { path: 'trips',              component: () => import('@/views/TripsView.vue') },
      { path: 'trips/:id',          component: () => import('@/views/TripDetailView.vue'), props: true },
      { path: 'savings',            component: () => import('@/views/SavingsView.vue') },
      { path: 'profile',            component: () => import('@/views/ProfileView.vue') },
    ],
  },
]

const router = createRouter({ history: createWebHistory(), routes })

export default router
