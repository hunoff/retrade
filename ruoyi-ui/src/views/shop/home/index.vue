<template>
  <div class="rt-container rt-home">
    <!-- 顶部：发现好物 + 搜索 -->
    <section class="rt-hero">
      <div class="rt-hero__intro">
        <h1 class="rt-hero__title">发现好物</h1>
        <p class="rt-hero__desc">校园二手交易平台，闲置流转更省心。</p>
      </div>
      <div class="rt-hero__search">
        <el-input
          v-model="keyword"
          size="large"
          placeholder="搜点什么，比如「手机」"
          clearable
          @keyup.enter="onSearch"
          @clear="onSearch"
        >
          <template #append>
            <el-button type="primary" @click="onSearch">搜索</el-button>
          </template>
        </el-input>
      </div>
    </section>

    <!-- 商品分类 -->
    <section class="rt-card">
      <div class="rt-card__head">
        <h2 class="rt-card__title">商品分类</h2>
        <span v-if="categoryLoading" class="rt-muted">加载中…</span>
      </div>

      <div v-if="categoryError" class="rt-error">
        <span>类目加载失败</span>
        <el-button link type="primary" @click="loadCategories">重试</el-button>
      </div>

      <div v-else class="rt-cats">
        <div class="rt-cat">
          <span class="rt-cat__label">全部</span>
          <div class="rt-cat__items">
            <button
              type="button"
              class="rt-chip"
              :class="{ 'is-active': activeCategoryId === null }"
              @click="selectCategory(null)"
            >全部商品</button>
          </div>
        </div>
        <div v-for="top in categories" :key="top.id" class="rt-cat">
          <span class="rt-cat__label">{{ top.name }}</span>
          <div class="rt-cat__items">
            <button
              v-for="child in top.children"
              :key="child.id"
              type="button"
              class="rt-chip"
              :class="{ 'is-active': activeCategoryId === child.id }"
              @click="selectCategory(child.id)"
            >{{ child.name }}</button>
          </div>
        </div>
      </div>
    </section>

    <!-- 最新发布 -->
    <section class="rt-card">
      <div class="rt-card__head">
        <h2 class="rt-card__title">{{ listTitle }}</h2>
        <span class="rt-muted">共 {{ total }} 件</span>
      </div>

      <div v-if="listLoading && products.length === 0" class="rt-loading">正在加载商品…</div>

      <div v-else-if="listError" class="rt-error">
        <span>商品加载失败</span>
        <el-button link type="primary" @click="loadProducts(true)">重试</el-button>
      </div>

      <EmptyState v-else-if="products.length === 0" title="还没有商品" :desc="emptyDesc" />

      <template v-else>
        <div class="rt-grid">
          <article
            v-for="p in products"
            :key="p.id"
            class="rt-product"
            @click="goDetail(p.id)"
          >
            <div class="rt-product__thumb">
              <img v-if="p.coverImage" :src="p.coverImage" :alt="p.title" loading="lazy" />
              <span v-else class="rt-product__ph">闲置</span>
            </div>
            <h3 class="rt-product__title" :title="p.title">{{ p.title }}</h3>
            <div class="rt-product__price"><span>¥</span>{{ formatPrice(p.price) }}</div>
            <div class="rt-product__meta">
              <span class="rt-tag">{{ p.conditionText || '—' }}</span>
              <span class="rt-seller">{{ sellerName(p) }}</span>
            </div>
          </article>
        </div>

        <div v-if="hasMore" class="rt-more">
          <el-button :loading="listLoading" @click="loadMore">加载更多</el-button>
        </div>
      </template>
    </section>

    <!-- 右下角常驻发布入口 -->
    <button class="rt-fab" type="button" @click="onFab" aria-label="发布商品">
      <span class="rt-fab__plus">+</span>
      <span class="rt-fab__text">发布</span>
    </button>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import EmptyState from '@/components/EmptyState.vue'
import { listCategories, listProducts } from '@/api/shop/product'
import useC2cUserStore from '@/store/modules/c2cUser'

const router = useRouter()
const c2cUser = useC2cUserStore()

// ---- 类目 ----
const categories = ref([])
const categoryLoading = ref(false)
const categoryError = ref(false)
const activeCategoryId = ref(null)

// ---- 商品列表 ----
const PAGE_SIZE = 12
const products = ref([])
const total = ref(0)
const page = ref(1)
const listLoading = ref(false)
const listError = ref(false)
const keyword = ref('')

const hasMore = computed(() => products.value.length < total.value)

const listTitle = computed(() => {
  const kw = keyword.value.trim()
  if (kw) return `搜索「${kw}」`
  const name = findCategoryName(activeCategoryId.value)
  return name ? `${name} · 在售` : '最新发布'
})

const emptyDesc = computed(() => {
  if (keyword.value.trim()) return `没有找到与「${keyword.value.trim()}」相关的商品`
  if (activeCategoryId.value) return '该分类下暂无在售商品，换个类目看看'
  return '换个类目看看，或点击右上角「免费发布」卖出你的第一件闲置'
})

function findCategoryName(id) {
  if (!id) return ''
  for (const top of categories.value) {
    for (const child of top.children || []) {
      if (child.id === id) return child.name
    }
  }
  return ''
}

function sellerName(p) {
  return (p.seller && p.seller.nickname) || '匿名'
}

function formatPrice(v) {
  const n = Number(v)
  return Number.isFinite(n) ? n.toFixed(2) : v
}

async function loadCategories() {
  categoryLoading.value = true
  categoryError.value = false
  try {
    const res = await listCategories()
    categories.value = (res && res.data) || []
  } catch (e) {
    categoryError.value = true
  } finally {
    categoryLoading.value = false
  }
}

async function loadProducts(reset) {
  if (reset) {
    page.value = 1
    products.value = []
    total.value = 0
  }
  listLoading.value = true
  listError.value = false
  try {
    const params = { page: page.value, size: PAGE_SIZE, sort: 'newest' }
    if (activeCategoryId.value) params.categoryId = activeCategoryId.value
    const kw = keyword.value.trim()
    if (kw) params.keyword = kw

    const res = await listProducts(params)
    const data = (res && res.data) || {}
    const list = data.list || []
    products.value = reset ? list : products.value.concat(list)
    total.value = data.total || 0
  } catch (e) {
    listError.value = true
  } finally {
    listLoading.value = false
  }
}

function selectCategory(id) {
  if (activeCategoryId.value === id) return
  activeCategoryId.value = id
  loadProducts(true)
}

function onSearch() {
  loadProducts(true)
}

function loadMore() {
  page.value += 1
  loadProducts(false)
}

function goDetail(id) {
  router.push(`/product/${id}`)
}

function onFab() {
  if (!c2cUser.token) {
    router.push({ path: '/auth', query: { redirect: '/publish' } })
    return
  }
  router.push('/publish')
}

onMounted(() => {
  loadCategories()
  loadProducts(true)
})
</script>

<style scoped lang="scss">
.rt-home {
  display: flex;
  flex-direction: column;
  gap: var(--rt-space-4);
  padding-top: var(--rt-space-5);
  padding-bottom: var(--rt-space-7);
}

/* ---- Hero ---- */
.rt-hero {
  display: flex;
  flex-wrap: wrap;
  gap: var(--rt-space-4);
  align-items: center;
  justify-content: space-between;
  padding: var(--rt-space-5);
  background: linear-gradient(120deg, var(--rt-color-primary-bg), var(--rt-bg-surface));
  border: 1px solid var(--rt-border);
  border-radius: var(--rt-radius-lg);

  &__title {
    margin: 0;
    font-family: var(--rt-font-family);
    font-size: var(--rt-font-size-2xl);
    line-height: var(--rt-line-height);
    color: var(--rt-text-primary);
  }

  &__desc {
    margin: var(--rt-space-2) 0 0;
    font-size: var(--rt-font-size-sm);
    color: var(--rt-text-secondary);
  }

  &__search {
    flex: 1 1 320px;
    max-width: 420px;
  }
}

/* ---- 通用卡片 ---- */
.rt-card {
  padding: var(--rt-space-5);
  background: var(--rt-bg-surface);
  border: 1px solid var(--rt-border);
  border-radius: var(--rt-radius-lg);

  &__head {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: var(--rt-space-3);
    margin-bottom: var(--rt-space-4);
  }

  &__title {
    margin: 0;
    font-family: var(--rt-font-family);
    font-size: var(--rt-font-size-lg);
    line-height: var(--rt-line-height);
    color: var(--rt-text-primary);
  }
}

.rt-muted {
  font-size: var(--rt-font-size-xs);
  color: var(--rt-text-tertiary);
}

/* ---- 类目 ---- */
.rt-cats {
  display: flex;
  flex-direction: column;
  gap: var(--rt-space-3);
}

.rt-cat {
  display: flex;
  gap: var(--rt-space-3);
  align-items: flex-start;

  &__label {
    flex: 0 0 60px;
    padding-top: 6px;
    font-size: var(--rt-font-size-sm);
    font-weight: 600;
    color: var(--rt-text-secondary);
  }

  &__items {
    display: flex;
    flex-wrap: wrap;
    gap: var(--rt-space-2);
  }
}

.rt-chip {
  padding: 6px var(--rt-space-3);
  font-family: var(--rt-font-family);
  font-size: var(--rt-font-size-sm);
  color: var(--rt-text-secondary);
  background: var(--rt-bg-surface-muted);
  border: 1px solid transparent;
  border-radius: var(--rt-radius-pill);
  cursor: pointer;
  transition: all 0.15s ease;

  &:hover {
    color: var(--rt-color-primary);
    border-color: var(--rt-color-primary);
  }

  &.is-active {
    color: var(--rt-text-inverse);
    background: var(--rt-color-primary);
    border-color: var(--rt-color-primary);
  }
}

/* ---- 商品网格 ---- */
.rt-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: var(--rt-space-4);
}

.rt-product {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: var(--rt-bg-surface);
  border: 1px solid var(--rt-border);
  border-radius: var(--rt-radius-md);
  cursor: pointer;
  transition: box-shadow 0.15s ease, transform 0.15s ease;

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 6px 18px rgba(0, 0, 0, 0.08);
  }

  &__thumb {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
    aspect-ratio: 4 / 3;
    overflow: hidden;
    background: var(--rt-bg-surface-muted);

    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }
  }

  &__ph {
    font-size: var(--rt-font-size-xs);
    letter-spacing: 2px;
    color: var(--rt-text-tertiary);
  }

  &__title {
    margin: var(--rt-space-3) var(--rt-space-3) 0;
    font-family: var(--rt-font-family);
    font-size: var(--rt-font-size-md);
    font-weight: 500;
    line-height: var(--rt-line-height);
    color: var(--rt-text-primary);
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
  }

  &__price {
    margin: var(--rt-space-2) var(--rt-space-3) 0;
    font-size: var(--rt-font-size-xl);
    font-weight: 700;
    color: var(--rt-color-primary);

    span {
      margin-right: 2px;
      font-size: var(--rt-font-size-sm);
      font-weight: 500;
    }
  }

  &__meta {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--rt-space-2);
    margin: var(--rt-space-2) var(--rt-space-3) var(--rt-space-3);
  }
}

.rt-tag {
  padding: 1px var(--rt-space-2);
  font-size: var(--rt-font-size-xs);
  color: var(--rt-color-primary);
  background: var(--rt-color-primary-bg);
  border-radius: var(--rt-radius-sm);
  white-space: nowrap;
}

.rt-seller {
  font-size: var(--rt-font-size-xs);
  color: var(--rt-text-tertiary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* ---- 状态 ---- */
.rt-loading {
  padding: var(--rt-space-7) 0;
  font-size: var(--rt-font-size-sm);
  color: var(--rt-text-tertiary);
  text-align: center;
}

.rt-error {
  display: flex;
  gap: var(--rt-space-2);
  align-items: center;
  justify-content: center;
  padding: var(--rt-space-6) 0;
  font-size: var(--rt-font-size-sm);
  color: var(--rt-text-secondary);
}

.rt-more {
  margin-top: var(--rt-space-5);
  text-align: center;
}

/* 右下角常驻发布入口 */
.rt-fab {
  position: fixed;
  right: 24px;
  bottom: 32px;
  z-index: 200;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  border: none;
  border-radius: 50%;
  background: var(--rt-color-primary);
  color: var(--rt-text-inverse);
  box-shadow: 0 8px 20px rgba(255, 80, 0, 0.35);
  cursor: pointer;
  transition: transform 0.15s ease;

  &:hover {
    transform: scale(1.06);
  }

  &__plus {
    font-size: 24px;
    line-height: 1;
    font-weight: 500;
  }

  &__text {
    font-size: 11px;
    margin-top: 1px;
  }

  @media (max-width: 640px) {
    right: 16px;
    bottom: 20px;
  }
}
</style>
