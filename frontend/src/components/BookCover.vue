<template>
  <div class="book-cover" :style="styleObj">
    <img v-if="book.cover" :src="book.cover" :alt="book.title" loading="lazy" />
    <div
      v-else
      class="cover-fallback"
      :class="{ compact }"
      :style="{ background: coverGradient(book.title) }"
    >
      <template v-if="compact">
        <span class="compact-char">{{ firstChar(book.title) }}</span>
      </template>
      <template v-else>
        <span class="cover-title">{{ book.title }}</span>
        <span class="cover-author">{{ book.author || '' }}</span>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { coverGradient, firstChar } from '@/utils/format'

const props = withDefaults(
  defineProps<{
    book: { title: string; author?: string; cover?: string }
    width?: string
    height?: string
    radius?: string
  }>(),
  { width: '100%', height: '', radius: '10px' }
)

const compact = computed(() => parseInt(props.width) <= 80)

const styleObj = computed(() => ({
  width: props.width,
  height: props.height || undefined,
  aspectRatio: props.height ? undefined : '5 / 7',
  borderRadius: props.radius
}))
</script>

<style scoped>
.book-cover {
  overflow: hidden;
  background: #e9e2d4;
  position: relative;
  box-shadow: 0 6px 16px rgba(60, 48, 32, 0.16);
}

.book-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.cover-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 12px 10px;
  color: #f7f2e6;
  text-align: center;
}

.cover-fallback.compact {
  justify-content: center;
  align-items: center;
  padding: 0;
}

.compact-char {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 17px;
  opacity: 0.92;
}

.cover-title {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 15px;
  line-height: 1.4;
  letter-spacing: 0.05em;
  writing-mode: vertical-rl;
  margin: 0 auto;
  max-height: 70%;
  overflow: hidden;
  text-overflow: ellipsis;
}

.cover-author {
  font-size: 10px;
  opacity: 0.8;
  letter-spacing: 0.1em;
}
</style>