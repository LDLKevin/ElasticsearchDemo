<template>
  <div class="search-page">
    <div class="bar">
      <el-input v-model="q" size="large" placeholder="輸入關鍵字搜尋文件內文與檔名…" clearable
                @keyup.enter="doSearch(0)">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-model="categoryId" placeholder="分類" clearable style="width: 180px"
                 @change="doSearch(0)">
        <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-select v-model="tags" multiple placeholder="標籤" clearable style="width: 220px"
                 @change="doSearch(0)">
        <el-option v-for="t in allTags" :key="t" :label="t" :value="t" />
      </el-select>
      <el-button type="primary" size="large" @click="doSearch(0)">搜尋</el-button>
    </div>

    <div v-if="result" class="meta">共 {{ result.total }} 筆結果</div>

    <el-card v-for="h in result?.hits || []" :key="h.id" class="hit" shadow="hover">
      <div class="hit-head">
        <span class="name">{{ h.filename }}</span>
        <el-tag v-if="h.categoryName" size="small">{{ h.categoryName }}</el-tag>
        <el-tag v-for="t in h.tags" :key="t" size="small" type="info">{{ t }}</el-tag>
        <span class="score">score {{ h.score?.toFixed(2) }}</span>
      </div>
      <!-- 後端 highlight 已做 HTML encode，只保留 <mark> -->
      <div class="snippet" v-html="h.snippet || '（無內文摘要）'"></div>
      <div class="hit-meta">
        {{ h.uploader }}　{{ formatTime(h.uploadedAt) }}
        <span class="ops">
          <el-button link type="primary" @click="preview = h">預覽</el-button>
          <el-button link type="primary" @click="downloadFile(h.id, null, h.filename)">下載</el-button>
        </span>
      </div>
    </el-card>

    <el-empty v-if="result && result.hits.length === 0" description="沒有符合的結果" />

    <el-pagination v-if="result && result.total > size" class="pager"
                   layout="prev, pager, next" :total="Number(result.total)" :page-size="size"
                   :current-page="page + 1" @current-change="(p) => doSearch(p - 1)" />

    <PdfPreview v-if="preview" :doc="preview" @close="preview = null" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { search, listCategories, listTags, downloadFile, formatTime } from '../api/dms'
import PdfPreview from '../components/PdfPreview.vue'

const q = ref('')
const categoryId = ref(null)
const tags = ref([])
const categories = ref([])
const allTags = ref([])
const result = ref(null)
const page = ref(0)
const size = 10
const preview = ref(null)

onMounted(async () => {
  categories.value = await listCategories()
  allTags.value = await listTags()
})

async function doSearch(p) {
  if (!q.value.trim()) return
  page.value = p
  result.value = await search({
    q: q.value.trim(),
    page: p,
    size,
    categoryId: categoryId.value || undefined,
    tags: tags.value.length ? tags.value : undefined
  })
}
</script>

<style scoped>
.search-page { max-width: 900px; margin: 0 auto; }
.bar { display: flex; gap: 12px; margin-bottom: 16px; }
.bar .el-input { flex: 1; }
.meta { color: var(--el-text-color-secondary); font-size: 13px; margin-bottom: 8px; }
.hit { margin-bottom: 12px; }
.hit-head { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.hit-head .name { font-weight: 600; }
.hit-head .score { margin-left: auto; color: var(--el-text-color-secondary); font-size: 12px; }
.snippet { line-height: 1.7; color: var(--el-text-color-regular); }
.snippet :deep(mark) { background: #ffe58f; padding: 0 2px; border-radius: 2px; }
.hit-meta { margin-top: 8px; font-size: 12px; color: var(--el-text-color-secondary);
  display: flex; align-items: center; }
.hit-meta .ops { margin-left: auto; }
.pager { margin-top: 16px; justify-content: center; }
</style>
