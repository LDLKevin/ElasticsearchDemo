<template>
  <div class="search-page">
    <div class="search-panel">
      <div class="panel-title">
        <el-icon :size="18"><Search /></el-icon>
        <span>全文搜尋</span>
        <span class="panel-sub">搜尋文件內文與檔名</span>
      </div>
      <div class="bar">
        <el-input v-model="q" size="large" placeholder="輸入關鍵字搜尋文件內文與檔名…" clearable
                  @keyup.enter="doSearch(0)">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button type="primary" size="large" @click="doSearch(0)">搜尋</el-button>
      </div>
      <div class="filters">
        <el-select v-model="categoryId" placeholder="分類" clearable style="width: 180px"
                   @change="doSearch(0)">
          <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
        <el-select v-model="tags" multiple collapse-tags placeholder="標籤" clearable
                   style="width: 240px" @change="doSearch(0)">
          <el-option v-for="t in allTags" :key="t" :label="t" :value="t" />
        </el-select>
      </div>
    </div>

    <div v-if="result" class="meta">共 <b>{{ result.total }}</b> 筆結果</div>

    <div v-for="h in result?.hits || []" :key="h.id" class="hit">
      <div class="hit-head">
        <span class="name" @click="preview = h">{{ h.filename }}</span>
        <el-tag v-if="h.categoryName" size="small" effect="light">{{ h.categoryName }}</el-tag>
        <el-tag v-for="t in h.tags" :key="t" size="small" type="info" effect="plain">{{ t }}</el-tag>
        <span class="score">相關度 {{ h.score?.toFixed(2) }}</span>
      </div>
      <!-- 後端 highlight 已做 HTML encode，只保留 <mark> -->
      <div class="snippet" v-html="h.snippet || '（無內文摘要）'"></div>
      <div class="hit-meta">
        <el-icon><User /></el-icon>{{ h.uploader }}
        <el-icon class="ml12"><Clock /></el-icon>{{ formatTime(h.uploadedAt) }}
        <span class="ops">
          <el-button link type="primary" @click="preview = h">預覽</el-button>
          <el-button link type="primary" @click="downloadFile(h.id, null, h.filename)">下載</el-button>
        </span>
      </div>
    </div>

    <el-empty v-if="result && result.hits.length === 0" description="沒有符合的結果" />

    <el-pagination v-if="result && result.total > size" class="pager" background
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
.search-page { max-width: 920px; margin: 0 auto; }

.search-panel {
  background: #fff; border: 1px solid var(--eg-card-border);
  border-radius: 12px; padding: 20px;
  box-shadow: 0 1px 4px rgba(7, 63, 45, 0.05);
  margin-bottom: 20px;
}
.panel-title {
  display: flex; align-items: center; gap: 8px;
  font-size: 16px; font-weight: 700; color: var(--eg-green-ink);
  margin-bottom: 14px;
}
.panel-title .el-icon { color: var(--eg-green); }
.panel-sub { font-size: 12px; font-weight: 400; color: var(--el-text-color-secondary); }

.bar { display: flex; gap: 12px; }
.bar .el-input { flex: 1; }
.filters { display: flex; gap: 12px; margin-top: 12px; }

.meta { color: var(--el-text-color-secondary); font-size: 13px; margin-bottom: 10px; }
.meta b { color: var(--eg-green-dark); }

.hit {
  background: #fff; border: 1px solid var(--eg-card-border);
  border-left: 3px solid transparent;
  border-radius: 10px; padding: 16px 18px;
  margin-bottom: 12px;
  transition: box-shadow 0.2s, border-left-color 0.2s;
}
.hit:hover {
  box-shadow: 0 6px 18px rgba(7, 63, 45, 0.1);
  border-left-color: var(--eg-green);
}
.hit-head { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; flex-wrap: wrap; }
.hit-head .name {
  font-weight: 600; color: var(--eg-green-dark); cursor: pointer;
}
.hit-head .name:hover { text-decoration: underline; }
.hit-head .score { margin-left: auto; color: var(--el-text-color-secondary); font-size: 12px; }
.snippet { line-height: 1.8; color: var(--el-text-color-regular); font-size: 14px; }
.snippet :deep(mark) {
  background: #ffe58f;
  color: inherit;
  padding: 0 3px; border-radius: 3px;
}
.hit-meta {
  margin-top: 10px; font-size: 12px; color: var(--el-text-color-secondary);
  display: flex; align-items: center; gap: 4px;
}
.hit-meta .ml12 { margin-left: 12px; }
.hit-meta .ops { margin-left: auto; }
.pager { margin-top: 16px; justify-content: center; }
</style>
