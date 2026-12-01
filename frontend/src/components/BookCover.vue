<template>
  <div class="book-cover" :style="styleObj">
    <img
      v-if="book.cover && !imgError"
      :src="book.cover"
      :alt="book.title"
      loading="lazy"
      @error="imgError = true"
    />
    <div
      v-else
      class="cover-fallback"
      :class="{ compact }"
      :style="{ background: coverGradient(book.title) }"
    >
      <div class="spine-crease" aria-hidden="true"></div>
      <template v-if="compact">
        <span class="compact-char">{{ firstChar(book.title) }}</span>
      </template>
      <template v-else>
        <div class="inner-frame" aria-hidden="true"></div>
        <div class="title-slip">
          <span class="cover-title">{{ book.title }}</span>
          <span class="slip-seal" aria-hidden="true"></span>
        </div>
        <span class="cover-author">{{ book.author || '佚名' }}</span>
      </template>
    </div>
    <div class="cover-sheen" aria-hidden="true"></div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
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

const imgError = ref(false)

watch(
  () => props.book.cover,
  () => {
    imgError.value = false
  }
)

const compact = computed(() => !props.width.endsWith('%') && parseInt(props.width, 10) <= 80)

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
  box-shadow: var(--shadow-book);
  flex-shrink: 0;
}

.book-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.cover-sheen {
  position: absolute;
  inset: 0;
  pointer-events: none;
  background: linear-gradient(125deg, rgba(255, 255, 255, 0.14) 0%, transparent 40%, rgba(0, 0, 0, 0.12) 100%);
}

.cover-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  align-items: center;
  padding: 14px 12px 11px;
  color: #f7f2e6;
  text-align: center;
  position: relative;
  overflow: hidden;
}

/* 左侧精装书脊压痕 */
.spine-crease {
  position: absolute;
  top: 0;
  bottom: 0;
  left: 0;
  width: 12%;
  max-width: 14px;
  background: linear-gradient(
    90deg,
    rgba(0, 0, 0, 0.24) 0%,
    rgba(255, 255, 255, 0.16) 55%,
    rgba(0, 0, 0, 0.14) 85%,
    transparent 100%
  );
  pointer-events: none;
}

/* 烫金细线内框 */
.inner-frame {
  position: absolute;
  inset: 7px 7px 7px 11px;
  border: 1px solid rgba(247, 240, 224, 0.28);
  border-radius: 4px;
  pointer-events: none;
}

/* 传统宣纸竖排题签条 */
.title-slip {
  position: relative;
  z-index: 1;
  background: linear-gradient(180deg, rgba(251, 247, 238, 0.94), rgba(242, 234, 218, 0.92));
  color: #24221d;
  padding: 9px 7px 7px;
  border-radius: 3px;
  border: 1px solid rgba(184, 152, 98, 0.45);
  box-shadow: 0 3px 10px rgba(0, 0, 0, 0.18);
  margin: auto 0;
  max-height: 72%;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 5px;
}

.cover-title {
  font-family: var(--font-serif);
  font-size: 13.5px;
  font-weight: 600;
  line-height: 1.35;
  letter-spacing: 0.08em;
  writing-mode: vertical-rl;
  text-orientation: upright;
  max-height: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
}

.slip-seal {
  width: 6px;
  height: 6px;
  border-radius: 1.5px;
  background: #b6493b;
  opacity: 0.85;
  flex-shrink: 0;
}

.cover-author {
  position: relative;
  z-index: 1;
  font-size: 10.5px;
  color: rgba(250, 245, 234, 0.86);
  letter-spacing: 0.1em;
  max-width: 88%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  padding-left: 6px;
}

.cover-fallback.compact {
  justify-content: center;
  align-items: center;
  padding: 0;
}

.cover-fallback.compact .spine-crease {
  width: 5px;
}

.compact-char {
  position: relative;
  z-index: 1;
  font-family: var(--font-serif);
  font-size: 18px;
  font-weight: 600;
  opacity: 0.95;
  padding-left: 2px;
}
</style>
