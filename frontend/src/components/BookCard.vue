<template>
  <router-link :to="`/books/${book.id}`" class="book-card">
    <div class="cover-stage">
      <BookCover :book="book" class="cover-obj" />
      <span v-if="rank" class="rank-badge" :class="rankClass">NO.{{ rank }}</span>
      <span v-else-if="book.categoryName" class="cat-badge">{{ book.categoryName }}</span>
    </div>
    <div class="book-meta">
      <div class="book-title line-clamp-2">{{ book.title }}</div>
      <div class="book-author">{{ book.author }}</div>
      <div class="book-foot">
        <span class="score">
          <el-icon><StarFilled /></el-icon>
          <span>{{ Number(book.avgScore || 0).toFixed(1) }}</span>
        </span>
        <span class="review-count">{{ book.reviewCount || 0 }} 评</span>
      </div>
    </div>
  </router-link>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import BookCover from './BookCover.vue'
import type { Book } from '@/types'

const props = defineProps<{ book: Book; rank?: number }>()

const rankClass = computed(() => {
  if (props.rank === 1) return 'gold'
  if (props.rank === 2) return 'silver'
  if (props.rank === 3) return 'bronze'
  return 'normal'
})
</script>

<style scoped>
.book-card {
  display: flex;
  flex-direction: column;
  gap: 11px;
  group: true;
}

.cover-stage {
  position: relative;
  perspective: 900px;
}

.cover-obj {
  transition: transform 0.28s cubic-bezier(0.22, 1, 0.36, 1), box-shadow 0.28s ease;
  transform-origin: left center;
}

.book-card:hover .cover-obj {
  transform: translateY(-6px) rotateY(-4deg);
  box-shadow: 0 18px 30px rgba(32, 24, 14, 0.22), 0 4px 10px rgba(32, 24, 14, 0.1);
}

.rank-badge {
  position: absolute;
  top: 8px;
  left: 8px;
  z-index: 3;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.06em;
  padding: 2px 7px;
  border-radius: 6px;
  color: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.22);
}

.rank-badge.gold {
  background: linear-gradient(135deg, #c9923b, #9c6c21);
}

.rank-badge.silver {
  background: linear-gradient(135deg, #79848d, #566068);
}

.rank-badge.bronze {
  background: linear-gradient(135deg, #a86c48, #7d4c30);
}

.rank-badge.normal {
  background: rgba(36, 34, 29, 0.72);
  backdrop-filter: blur(6px);
}

.cat-badge {
  position: absolute;
  right: 8px;
  bottom: 8px;
  z-index: 3;
  font-size: 10.5px;
  padding: 2px 7px;
  border-radius: 6px;
  background: rgba(255, 253, 249, 0.88);
  backdrop-filter: blur(6px);
  color: var(--ink-soft);
  border: 1px solid rgba(228, 219, 203, 0.8);
  opacity: 0;
  transform: translateY(4px);
  transition: all 0.2s ease;
}

.book-card:hover .cat-badge {
  opacity: 1;
  transform: translateY(0);
}

.book-meta {
  padding: 0 2px;
}

.book-title {
  font-family: var(--font-serif);
  font-size: 14.5px;
  font-weight: 600;
  line-height: 1.42;
  min-height: 41px;
  color: var(--ink);
  transition: color 0.18s ease;
}

.book-card:hover .book-title {
  color: var(--primary);
}

.book-author {
  font-size: 12px;
  color: var(--muted);
  margin-top: 2px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.book-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 7px;
  padding-top: 6px;
  border-top: 1px dashed rgba(228, 219, 203, 0.7);
}

.score {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  color: var(--accent);
  font-size: 12.5px;
  font-weight: 600;
}

.review-count {
  font-size: 11.5px;
  color: var(--muted);
}
</style>
