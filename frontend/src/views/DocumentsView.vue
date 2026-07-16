<template>
  <div class="docs-page">
    <!-- 頁首 -->
    <div class="page-head">
      <div class="titles">
        <div class="t">文件管理</div>
        <div class="s">集中管理公司文件，支援版本控管與全文檢索</div>
      </div>
      <span class="spacer" />
      <el-button type="primary" :icon="Upload" @click="uploadVisible = true">上傳文件</el-button>
    </div>

    <!-- 統計卡片 -->
    <div class="stats">
      <div class="stat eg-card">
        <div class="label">全部文件</div>
        <div class="value">{{ stats ? stats.total : '—' }}</div>
      </div>
      <div class="stat eg-card">
        <div class="label">本週上傳</div>
        <div class="value">{{ stats ? stats.weekUploads : '—' }}</div>
      </div>
      <div class="stat eg-card">
        <div class="label">待重建索引</div>
        <div class="value">{{ stats ? stats.pendingIndex : '—' }}</div>
      </div>
    </div>

    <div class="body-row">
      <!-- 左側分類面板 -->
      <aside class="cat-panel eg-card">
        <div class="cat-head">
          <span>分類</span>
          <el-button link type="primary" :icon="Plus" @click="openAddCategory" />
        </div>
        <el-tree :data="categoryTree" node-key="id" :props="{ label: 'name' }"
                 highlight-current :current-node-key="filter.categoryId"
                 :expand-on-click-node="false" default-expand-all :indent="14"
                 @node-click="onCategoryClick">
          <template #default="{ data }">
            <div class="cat-node">
              <el-icon :size="13"><Folder /></el-icon>
              <span class="cat-name">{{ data.name }}</span>
              <span v-if="data.id" class="cat-ops" @click.stop>
                <el-button link size="small" :icon="Edit" @click="openRename(data)" />
                <el-button link size="small" :icon="Delete" @click="removeCategory(data)" />
              </span>
              <span class="cat-count">{{ data.count }}</span>
            </div>
          </template>
        </el-tree>
      </aside>

      <!-- 文件表格 -->
      <section class="table-card eg-card">
        <div class="toolbar">
          <el-input v-model="filter.filename" placeholder="檔名關鍵字" clearable class="kw"
                    :prefix-icon="Search" @change="load(0)" />
          <el-select v-model="filter.tag" placeholder="標籤" clearable class="tagsel"
                     @change="load(0)">
            <el-option v-for="t in allTags" :key="t" :label="t" :value="t" />
          </el-select>
          <span class="spacer" />
          <span class="total-hint">共 {{ pageData.total }} 份文件</span>
        </div>

        <el-table :data="pageData.items" v-loading="loading">
          <el-table-column label="檔名" min-width="240">
            <template #default="{ row }">
              <div class="file-cell">
                <span class="file-icon"><el-icon :size="15"><Document /></el-icon></span>
                <span class="file-text">
                  <span class="file-name" @click="preview = row">{{ row.filename }}</span>
                  <span class="file-ext">{{ extOf(row.filename) }}</span>
                </span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="分類" width="120">
            <template #default="{ row }">
              <span class="dim">{{ row.categoryName || '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="標籤" min-width="150">
            <template #default="{ row }">
              <span v-for="t in row.tags" :key="t" class="tag-pill">{{ t }}</span>
            </template>
          </el-table-column>
          <el-table-column label="大小" width="90" align="right">
            <template #default="{ row }">
              <span class="dim num">{{ formatSize(row.sizeBytes) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="上傳者" width="100">
            <template #default="{ row }"><span class="dim">{{ row.uploader }}</span></template>
          </el-table-column>
          <el-table-column label="版本" width="70" align="center">
            <template #default="{ row }">
              <span class="ver-pill">v{{ row.currentVersion }}</span>
            </template>
          </el-table-column>
          <el-table-column label="更新時間" width="160">
            <template #default="{ row }">
              <span class="dim num">{{ formatTime(row.updatedAt) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="200" fixed="right" align="right">
            <template #default="{ row }">
              <span class="ops">
                <a @click="preview = row">預覽</a>
                <a @click="downloadFile(row.id, null, row.filename)">下載</a>
                <a @click="versionsDoc = row">版本</a>
                <a class="danger" @click="removeDoc(row)">刪除</a>
              </span>
            </template>
          </el-table-column>
        </el-table>

        <div class="pager-row">
          <el-pagination background layout="total, prev, pager, next"
                         :total="Number(pageData.total)"
                         :page-size="size" :current-page="page + 1"
                         @current-change="(p) => load(p - 1)" />
        </div>
      </section>
    </div>

    <UploadDialog v-if="uploadVisible" :categories="categories" :all-tags="allTags"
                  :default-category="filter.categoryId"
                  @close="uploadVisible = false" @uploaded="onUploaded" />
    <VersionsDialog v-if="versionsDoc" :doc="versionsDoc"
                    @close="versionsDoc = null" @changed="load(page)" />
    <FilePreview v-if="preview" :doc="preview" @close="preview = null" />
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Edit, Delete, Upload, Search } from '@element-plus/icons-vue'
import {
  listDocuments, deleteDocument, listCategories, createCategory, renameCategory,
  deleteCategory, listTags, getDocStats, downloadFile, formatSize, formatTime
} from '../api/dms'
import UploadDialog from '../components/UploadDialog.vue'
import VersionsDialog from '../components/VersionsDialog.vue'
import FilePreview from '../components/FilePreview.vue'

const categories = ref([])
const allTags = ref([])
const stats = ref(null)
const pageData = ref({ total: 0, items: [] })
const page = ref(0)
const size = 10
const loading = ref(false)
const filter = reactive({ categoryId: null, tag: null, filename: '' })
const uploadVisible = ref(false)
const versionsDoc = ref(null)
const preview = ref(null)

const categoryTree = computed(() => {
  const counts = stats.value?.categoryCounts || {}
  const byParent = {}
  for (const c of categories.value) {
    const key = c.parentId || ''
    ;(byParent[key] ||= []).push({ ...c })
  }
  // 節點數量 = 自身 + 所有子孫分類的文件數
  const build = (parentKey) =>
    (byParent[parentKey] || []).map((n) => {
      const children = build(n.id)
      const count = (counts[n.id] || 0) + children.reduce((s, c) => s + c.count, 0)
      return { ...n, children, count }
    })
  const tree = build('')
  return [{ id: null, name: '全部文件', children: [], count: stats.value?.total ?? '' }, ...tree]
})

onMounted(refreshAll)

async function refreshAll() {
  ;[categories.value, allTags.value] = await Promise.all([listCategories(), listTags()])
  await Promise.all([load(0), loadStats()])
}

async function loadStats() {
  try {
    stats.value = await getDocStats()
  } catch {
    stats.value = null
  }
}

async function load(p) {
  page.value = p
  loading.value = true
  try {
    pageData.value = await listDocuments({
      page: p, size,
      categoryId: filter.categoryId || undefined,
      tag: filter.tag || undefined,
      filename: filter.filename || undefined
    })
  } finally {
    loading.value = false
  }
}

function extOf(filename) {
  const i = (filename || '').lastIndexOf('.')
  return i > 0 ? filename.slice(i + 1).toUpperCase() : ''
}

function onCategoryClick(node) {
  filter.categoryId = node.id
  load(0)
}

async function onUploaded() {
  uploadVisible.value = false
  allTags.value = await listTags()
  await Promise.all([load(0), loadStats()])
}

async function removeDoc(row) {
  await ElMessageBox.confirm(`確定刪除「${row.filename}」？`, '刪除文件', { type: 'warning' })
  await deleteDocument(row.id)
  ElMessage.success('已刪除')
  await Promise.all([load(page.value), loadStats()])
}

async function openAddCategory() {
  const parentId = filter.categoryId || null
  const { value } = await ElMessageBox.prompt(
    parentId ? '在目前選取的分類下新增子分類' : '新增最上層分類', '新增分類',
    { inputPlaceholder: '分類名稱' })
  if (!value?.trim()) return
  await createCategory(value.trim(), parentId)
  categories.value = await listCategories()
  ElMessage.success('已新增分類')
}

async function openRename(node) {
  const { value } = await ElMessageBox.prompt('輸入新名稱', '重新命名分類', { inputValue: node.name })
  if (!value?.trim()) return
  await renameCategory(node.id, value.trim())
  categories.value = await listCategories()
}

async function removeCategory(node) {
  await ElMessageBox.confirm(`確定刪除分類「${node.name}」？`, '刪除分類', { type: 'warning' })
  await deleteCategory(node.id)
  if (filter.categoryId === node.id) filter.categoryId = null
  categories.value = await listCategories()
  await Promise.all([load(0), loadStats()])
  ElMessage.success('已刪除分類')
}
</script>

<style scoped>
.docs-page { max-width: 1440px; margin: 0 auto; }

/* 統計卡片 */
.stats { display: flex; gap: 14px; margin-bottom: 18px; }
.stat { flex: 1; padding: 14px 18px; }
.stat .label { font-size: 12px; color: var(--eg-text-secondary); }
.stat .value { font-size: 24px; font-weight: 700; color: var(--eg-sidebar); margin-top: 2px; }

.body-row { display: flex; gap: 16px; align-items: flex-start; }

/* 分類面板 */
.cat-panel { width: 216px; flex-shrink: 0; padding: 14px; box-sizing: border-box; }
.cat-head {
  display: flex; align-items: center; justify-content: space-between;
  font-size: 13px; font-weight: 700; color: var(--eg-text-secondary);
  margin-bottom: 10px;
}
.cat-node {
  flex: 1; min-width: 0;
  display: flex; align-items: center; gap: 8px;
  font-size: 13px; padding-right: 4px;
}
.cat-node .el-icon { color: inherit; flex-shrink: 0; }
.cat-name { flex: 1; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.cat-count { font-size: 12px; color: var(--eg-text-muted); font-weight: 400; }
.cat-ops { display: none; }
.cat-node:hover .cat-ops { display: inline-flex; }
.cat-ops .el-button { margin: 0; padding: 2px; }

/* 表格卡片 */
.table-card { flex: 1; min-width: 0; overflow: hidden; }
.toolbar {
  display: flex; gap: 10px; align-items: center;
  padding: 14px 16px;
  border-bottom: 1px solid var(--eg-divider);
}
.toolbar .kw { width: 240px; }
.toolbar .tagsel { width: 150px; }
.spacer { flex: 1; }
.total-hint { font-size: 12px; color: var(--eg-text-muted); }

/* 檔名欄 */
.file-cell { display: flex; align-items: center; gap: 10px; min-width: 0; }
.file-icon {
  width: 30px; height: 30px; border-radius: 7px; flex-shrink: 0;
  background: var(--eg-accent-bg); color: var(--eg-primary);
  display: inline-flex; align-items: center; justify-content: center;
}
.file-text { min-width: 0; }
.file-name {
  display: block; font-weight: 500; color: var(--eg-ink);
  white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
  cursor: pointer;
}
.file-name:hover { color: var(--eg-primary); }
.file-ext { display: block; font-size: 11px; color: var(--eg-text-muted); letter-spacing: 1px; }

.dim { color: var(--eg-text-secondary); }
.num { font-variant-numeric: tabular-nums; }

.tag-pill {
  display: inline-flex; align-items: center; height: 20px;
  padding: 0 8px; margin-right: 4px;
  background: var(--eg-accent-bg); border-radius: 10px;
  color: var(--eg-tag-text); font-size: 12px;
}

.ver-pill {
  display: inline-block; padding: 1px 8px;
  border: 1px solid var(--eg-tag-border); border-radius: 10px;
  font-size: 12px; color: var(--eg-tag-text);
}

.ops { display: inline-flex; gap: 14px; white-space: nowrap; }
.ops a { color: var(--eg-primary); font-size: 13px; font-weight: 500; cursor: pointer; }
.ops a:hover { color: var(--eg-primary-hover); }
.ops a.danger { color: var(--eg-danger); }
.ops a.danger:hover { color: var(--eg-danger-hover); }

.pager-row { display: flex; justify-content: flex-end; padding: 12px 16px; }
</style>
