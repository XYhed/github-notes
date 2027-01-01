<script setup>
import { computed } from 'vue'
import MediaPlaceholder from '@/components/MediaPlaceholder.vue'
import { copyText, recordShare, targetUrl } from '@/utils/share'
import { action } from '@/utils/message'

const props = defineProps({
  shop: { type: Object, required: true },
  showTags: { type: Boolean, default: true }
})

const tags = computed(() => {
  const value = props.shop.tags
  const list = Array.isArray(value) ? value : String(value || '').split(',')
  return list.filter(Boolean).slice(0, 2)
})

async function share() {
  const id = props.shop.id
  const copied = await copyText(targetUrl(1, id))
  const count = await recordShare(1, id)
  if (count != null) props.shop.shareCount = count
  action(copied ? '链接已复制，分享成功' : '分享已记录', 'success', 'share')
}
</script>

<template>
  <router-link :to="`/shops/${shop.id}`" class="shop-card">
    <div class="cover">
      <img v-if="shop.cover" :src="shop.cover" :alt="shop.name" decoding="async" />
      <MediaPlaceholder v-else text="暂未上传实图" />
    </div>
    <div class="body">
      <h3 class="line-clamp-1">{{ shop.name }}</h3>
      <div class="muted line-clamp-1">
        {{ shop.region }} · {{ shop.businessHours || '营业时间待补充' }}
        <span v-if="shop.openNow === true || shop.openNow === false" class="open-tag" :class="shop.openNow ? 'open' : 'closed'">
          {{ shop.openNow ? '营业中' : '已打烊' }}
        </span>
      </div>
      <div class="meta-row">
        <span class="price">¥{{ shop.avgPrice }}<small>/人</small></span>
        <span class="score">★ {{ shop.score || '暂无' }}</span>
        <button type="button" class="share-count" title="分享店铺" @click.prevent.stop="share">
          <el-icon><Share /></el-icon>{{ shop.shareCount || 0 }}
        </button>
      </div>
      <div v-if="showTags" class="chip-row tag-row">
        <span v-for="tag in tags" :key="tag" class="tag">{{ tag }}</span>
        <span class="tag gray">{{ shop.scoreCount || 0 }} 条评价</span>
      </div>
    </div>
  </router-link>
</template>

<style scoped>
.tag-row {
  margin-top: 9px;
  flex-wrap: nowrap;
  overflow: hidden;
  height: 24px;
  gap: 6px;
}

.tag-row .tag {
  padding: 3px 8px;
  font-size: 13px;
}

small {
  font-size: 13px;
  font-weight: 400;
  color: var(--muted);
}

.open-tag {
  margin-left: 6px;
  padding: 1px 7px;
  border-radius: 6px;
  font-size: 12px;
  line-height: 18px;
  white-space: nowrap;
}

.open-tag.open {
  background: #e8f7ee;
  color: #1f8b4c;
}

.open-tag.closed {
  background: #f1f1f1;
  color: #8a8a8a;
}

.share-count {
  margin-left: auto;
  display: inline-flex;
  align-items: center;
  gap: 3px;
  font-size: 13px;
  color: var(--muted);
  padding: 0;
  border: 0;
  background: transparent;
  font-family: inherit;
  cursor: pointer;
  transition: color .2s;
}

.share-count:hover {
  color: var(--brand);
}
</style>
