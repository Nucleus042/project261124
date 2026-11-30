<template>
  <router-link :to="`/books/${book.id}`" class="book-card">
    <BookCover :book="book" />
    <div class="book-meta">
      <div class="book-title line-clamp-2">{{ book.title }}</div>
      <div class="book-author">{{ book.author }}</div>
      <div class="book-foot">
        <span class="score">
          <el-icon><StarFilled /></el-icon>
          {{ Number(book.avgScore || 0).toFixed(1) }}
        </span>
        <span class="muted tiny">{{ book.reviewCount || 0 }} 评</span>
      </div>
    </div>
  </router-link>
</template>

<script setup lang="ts">
import BookCover from './BookCover.vue'
import type { Book } from '@/types'

defineProps<{ book: Book }>()
</script>

<style scoped>
.book-card {
  display: flex;
  flex-direction: column;
  gap: 10px;
  transition: transform 0.2s ease;
}

.book-card:hover {
  transform: translateY(-4px);
}

.book-meta {
  padding: 0 2px;
}

.book-title {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 14px;
  line-height: 1.4;
  min-height: 40px;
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
  margin-top: 6px;
}

.score {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  color: var(--accent);
  font-size: 12px;
  font-weight: 600;
}
</style>