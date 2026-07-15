<template>
  <div class="docs-page">
    <!-- 左側分類樹 -->
    <aside class="cat-aside">
      <div class="cat-head">
        <span><el-icon class="head-icon"><FolderOpened /></el-icon>分類</span>
        <el-button link type="primary" :icon="Plus" @click="openAddCategory">新增</el-button>
      </div>
      <el-tree :data="categoryTree" node-key="id" :props="{ label: 'name' }"
               highlight-current :current-node-key="filter.categoryId"
               :expand-on-click-node="false" default-expand-all
               @node-click="onCategoryClick">
        <template #default="{ data }">
          <div class="cat-node">
            <span>{{ data.name }}</span>
            <span v-if="data.id" class="cat-ops" @click.stop>
              <el-button link size="small" :icon="Edit" @click="openRename(data)" />
              <el-button link size="small" :icon="Delete" @click="removeCategory(data)" />
            </span>
          </div>
        </template>
      </el-tree>
    </aside>

    <section class="docs-main">
      <!-- 篩選與上傳 -->
      <div class="toolbar">
        <el-input v-model="filter.filename" placeholder="檔名關鍵字" clearable style="width: 220px"
                  :prefix-icon="Search" @change="load(0)" />
        <el-select v-model="filter.tag" placeholder="標籤" clearable style="width: 160px"
                   @change="load(0)">
          <el-option v-for="t in allTags" :key="t" :label="t" :value="t" />
        </el-select>
        <span class="spacer" />
        <el-button type="primary" :icon="Upload" @click="uploadVisible = true">上傳文件</el-button>
      </div>

      <el-table :data="pageData.items" v-loading="loading" stripe>
        <el-table-column label="檔名" min-width="220">
          <template #default="{ row }">
            <el-link type="primary" @click="preview = row">{{ row.filename }}</el-link>
          </template>
        </el-table-column>
        <el-table-column label="分類" width="120">
          <template #default="{ row }">{{ row.categoryName || '—' }}</template>
        </el-table-column>
        <el-table-column label="標籤" min-width="140">
          <template #default="{ row }">
            <el-tag v-for="t in row.tags" :key="t" size="small" type="info" class="mr4">{{ t }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="大小" width="90">
          <template #default="{ row }">{{ formatSize(row.sizeBytes) }}</template>
        </el-table-column>
        <el-table-column prop="uploader" label="上傳者" width="100" />
        <el-table-column label="版本" width="70" align="center">
          <template #default="{ row }">v{{ row.currentVersion }}</template>
        </el-table-column>
        <el-table-column label="更新時間" width="160">
          <template #default="{ row }">{{ formatTime(row.updatedAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="preview = row">預覽</el-button>
            <el-button link type="primary" @click="downloadFile(row.id, null, row.filename)">下載</el-button>
            <el-button link type="primary" @click="versionsDoc = row">版本</el-button>
            <el-button link type="danger" @click="removeDoc(row)">刪除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="pager" background layout="total, prev, pager, next"
                     :total="Number(pageData.total)"
                     :page-size="size" :current-page="page + 1"
                     @current-change="(p) => load(p - 1)" />
    </section>

    <UploadDialog v-if="uploadVisible" :categories="categories" :all-tags="allTags"
                  :default-category="filter.categoryId"
                  @close="uploadVisible = false" @uploaded="onUploaded" />
    <VersionsDialog v-if="versionsDoc" :doc="versionsDoc"
                    @close="versionsDoc = null" @changed="load(page)" />
    <PdfPreview v-if="preview" :doc="preview" @close="preview = null" />
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Edit, Delete, Upload, Search, FolderOpened } from '@element-plus/icons-vue'
import {
  listDocuments, deleteDocument, listCategories, createCategory, renameCategory,
  deleteCategory, listTags, downloadFile, formatSize, formatTime
} from '../api/dms'
import UploadDialog from '../components/UploadDialog.vue'
import VersionsDialog from '../components/VersionsDialog.vue'
import PdfPreview from '../components/PdfPreview.vue'

const categories = ref([])
const allTags = ref([])
const pageData = ref({ total: 0, items: [] })
const page = ref(0)
const size = 10
const loading = ref(false)
const filter = reactive({ categoryId: null, tag: null, filename: '' })
const uploadVisible = ref(false)
const versionsDoc = ref(null)
const preview = ref(null)

const categoryTree = computed(() => {
  const byParent = {}
  for (const c of categories.value) {
    const key = c.parentId || ''
    ;(byParent[key] ||= []).push({ ...c })
  }
  const build = (parentKey) =>
    (byParent[parentKey] || []).map((n) => ({ ...n, children: build(n.id) }))
  return [{ id: null, name: '全部文件', children: [] }, ...build('')]
})

onMounted(refreshAll)

async function refreshAll() {
  ;[categories.value, allTags.value] = await Promise.all([listCategories(), listTags()])
  await load(0)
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

function onCategoryClick(node) {
  filter.categoryId = node.id
  load(0)
}

async function onUploaded() {
  uploadVisible.value = false
  allTags.value = await listTags()
  await load(0)
}

async function removeDoc(row) {
  await ElMessageBox.confirm(`確定刪除「${row.filename}」？`, '刪除文件', { type: 'warning' })
  await deleteDocument(row.id)
  ElMessage.success('已刪除')
  await load(page.value)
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
  await load(0)
  ElMessage.success('已刪除分類')
}
</script>

<style scoped>
.docs-page {
  display: flex; gap: 20px; align-items: flex-start;
  max-width: 1440px; margin: 0 auto;
}

.cat-aside {
  width: 240px; flex-shrink: 0;
  background: #fff; border: 1px solid var(--eg-card-border);
  border-radius: 12px; padding: 16px 12px;
  box-shadow: 0 1px 4px rgba(7, 63, 45, 0.05);
}
.cat-head {
  display: flex; align-items: center; justify-content: space-between;
  font-weight: 600; color: var(--eg-green-ink);
  margin: 0 4px 10px;
}
.cat-head .head-icon { margin-right: 6px; color: var(--eg-green); vertical-align: -2px; }
.cat-node { display: flex; align-items: center; justify-content: space-between; flex: 1;
  padding-right: 4px; }
.cat-node .cat-ops { display: none; }
.cat-node:hover .cat-ops { display: inline-flex; }

.docs-main {
  flex: 1; min-width: 0;
  background: #fff; border: 1px solid var(--eg-card-border);
  border-radius: 12px; padding: 20px;
  box-shadow: 0 1px 4px rgba(7, 63, 45, 0.05);
}
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.toolbar .spacer { flex: 1; }
.pager { margin-top: 16px; justify-content: flex-end; }
.mr4 { margin-right: 4px; }
</style>
