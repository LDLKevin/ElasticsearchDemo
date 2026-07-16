<template>
  <div class="search-page">
    <!-- 頁首 -->
    <div class="page-head">
      <div class="titles">
        <div class="t">全文搜尋</div>
        <div class="s">搜尋文件內文與檔名，支援分類與標籤篩選</div>
      </div>
    </div>

    <div class="search-panel eg-card">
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

    <div v-for="h in result?.hits || []" :key="h.id" class="hit eg-card">
      <div class="hit-head">
        <span class="file-icon"><el-icon :size="15"><Document /></el-icon></span>
        <span class="name" @click="preview = h">{{ h.filename }}</span>
        <span v-if="h.categoryName" class="cat-pill">{{ h.categoryName }}</span>
        <span v-for="t in h.tags" :key="t" class="tag-pill">{{ t }}</span>
        <span class="score">相關度 {{ h.score?.toFixed(2) }}</span>
      </div>
      <!-- 後端 highlight 已做 HTML encode，只保留 <mark> -->
      <div class="snippet" v-html="h.snippet || '（無內文摘要）'"></div>
      <div class="hit-meta">
        <el-icon><User /></el-icon>{{ h.uploader }}
        <el-icon class="ml12"><Clock /></el-icon>{{ formatTime(h.uploadedAt) }}
        <span class="ops">
          <a @click="preview = h">預覽</a>
          <a @click="downloadFile(h.id, null, h.filename)">下載</a>
        </span>
      </div>
    </div>

    <el-empty v-if="result && result.hits.length === 0" description="沒有符合的結果" />

    <el-pagination v-if="result && result.total > size" class="pager" background
                   layout="prev, pager, next" :total="Number(result.total)" :page-size="size"
                   :current-page="page + 1" @current-change="(p) => doSearch(p - 1)" />

    <FilePreview v-if="preview" :doc="preview" @close="preview = null" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { search, listCategories, listTags, downloadFile, formatTime } from '../api/dms'
import FilePreview from '../components/FilePreview.vue'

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

.search-panel { padding: 18px; margin-bottom: 20px; }

.bar { display: flex; gap: 12px; }
.bar .el-input { flex: 1; }
.filters { display: flex; gap: 12px; margin-top: 12px; }

.meta { color: var(--eg-text-secondary); font-size: 13px; margin-bottom: 10px; }
.meta b { color: var(--eg-primary); }

.hit {
  padding: 16px 18px; margin-bottom: 12px;
  transition: box-shadow 0.2s;
}
.hit:hover { box-shadow: 0 6px 18px rgba(12, 53, 42, 0.10); }

.hit-head { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; flex-wrap: wrap; }
.file-icon {
  width: 30px; height: 30px; border-radius: 7px; flex-shrink: 0;
  background: var(--eg-accent-bg); color: var(--eg-primary);
  display: inline-flex; align-items: center; justify-content: center;
}
.hit-head .name { font-weight: 500; color: var(--eg-ink); cursor: pointer; }
.hit-head .name:hover { color: var(--eg-primary); }
.hit-head .score { margin-left: auto; color: var(--eg-text-muted); font-size: 12px; }

.cat-pill {
  display: inline-flex; align-items: center; height: 20px; padding: 0 8px;
  border: 1px solid var(--eg-tag-border); border-radius: 10px;
  color: var(--eg-tag-text); font-size: 12px;
}
.tag-pill {
  display: inline-flex; align-items: center; height: 20px; padding: 0 8px;
  background: var(--eg-accent-bg); border-radius: 10px;
  color: var(--eg-tag-text); font-size: 12px;
}

.snippet { line-height: 1.8; color: var(--eg-text-secondary); font-size: 14px; }
.snippet :deep(mark) {
  background: #ffe58f;
  color: inherit;
  padding: 0 3px; border-radius: 3px;
}

.hit-meta {
  margin-top: 10px; font-size: 12px; color: var(--eg-text-muted);
  display: flex; align-items: center; gap: 4px;
}
.hit-meta .ml12 { margin-left: 12px; }
.hit-meta .ops { margin-left: auto; display: inline-flex; gap: 14px; }
.hit-meta .ops a { color: var(--eg-primary); font-size: 13px; font-weight: 500; cursor: pointer; }
.hit-meta .ops a:hover { color: var(--eg-primary-hover); }

.pager { margin-top: 16px; justify-content: center; }
</style>
