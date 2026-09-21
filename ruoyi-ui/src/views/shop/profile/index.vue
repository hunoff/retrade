<template>
  <div class="rt-container rt-profile">
    <!-- 基础信息卡 -->
    <section class="rt-pcard rt-profile__head">
      <div class="rt-profile__avatar">
        <img v-if="profile.avatar" :src="profile.avatar" :alt="profile.nickname" @error="onImgError" />
        <span v-else>{{ avatarText }}</span>
      </div>
      <div class="rt-profile__info">
        <div class="rt-profile__name">
          {{ profile.nickname || profile.username || '我' }}
          <span class="rt-profile__role">{{ roleText }}</span>
        </div>
        <div class="rt-profile__meta">
          信用 ★ {{ profile.creditScore != null ? profile.creditScore : '—' }}
          <span class="rt-dot">·</span>加入于 {{ joinText }}
        </div>
        <div v-if="profile.intro" class="rt-profile__intro">{{ profile.intro }}</div>
      </div>
      <div class="rt-profile__actions">
        <el-button @click="openEditProfile">编辑资料</el-button>
        <el-button type="primary" @click="goPublish">发布商品</el-button>
      </div>
    </section>

    <!-- 统计 -->
    <section class="rt-profile__stats">
      <div class="rt-pcard rt-stat">
        <b>{{ statOnSale }}</b><span>在售</span>
      </div>
      <div class="rt-pcard rt-stat">
        <b>{{ statSold }}</b><span>已售</span>
      </div>
      <div class="rt-pcard rt-stat">
        <b>{{ statTotal }}</b><span>全部发布</span>
      </div>
    </section>

    <!-- Tab -->
    <section class="rt-pcard">
      <div class="rt-tabs">
        <button
          v-for="t in tabs"
          :key="t.value"
          type="button"
          class="rt-tab"
          :class="{ 'is-active': activeTab === t.value }"
          @click="activeTab = t.value"
        >{{ t.label }}</button>
      </div>

      <!-- 我发布的商品 -->
      <div v-if="activeTab === 'products'">
        <div class="rt-filters">
          <button
            v-for="f in filters"
            :key="f.value"
            type="button"
            class="rt-chip"
            :class="{ 'is-active': activeStatus === f.value }"
            @click="selectFilter(f.value)"
          >{{ f.label }}</button>
        </div>

        <div v-if="loading && products.length === 0" class="rt-state">加载中…</div>
        <div v-else-if="loadError" class="rt-state">
          <span>商品加载失败</span>
          <el-button link type="primary" @click="loadProducts(true)">重试</el-button>
        </div>
        <EmptyState
          v-else-if="products.length === 0"
          title="还没有发布过商品"
          desc="点击右下角「发布新商品」，卖出你的第一件闲置吧"
        />

        <template v-else>
          <div class="rt-grid">
            <article
              v-for="p in products"
              :key="p.id"
              class="rt-pcard rt-mine"
              @click="goDetail(p.id)"
            >
              <div class="rt-mine__thumb">
                <img v-if="p.coverImage" :src="p.coverImage" :alt="p.title" loading="lazy" @error="onImgError" />
                <span v-else class="rt-mine__ph">闲置</span>
              </div>
              <h3 class="rt-mine__title" :title="p.title">{{ p.title }}</h3>
              <div class="rt-mine__price"><span>¥</span>{{ formatPrice(p.price) }}</div>
              <div class="rt-mine__foot">
                <span class="rt-badge" :class="productStatus(p.status).cls">{{ productStatus(p.status).text }}</span>
                <span class="rt-mine__views">浏览 {{ p.viewCount || 0 }}</span>
              </div>
              <div class="rt-mine__ops" @click.stop>
                <el-button
                  v-if="p.status === 2 || p.status === 1"
                  size="small" plain type="danger"
                  :loading="acting === p.id"
                  @click="onOffShelf(p)"
                >下架</el-button>
                <el-button
                  v-if="p.status === 3"
                  size="small" type="primary"
                  :loading="acting === p.id"
                  @click="onRelist(p)"
                >上架</el-button>
                <el-button size="small" plain @click="onEdit(p)">编辑</el-button>
              </div>
            </article>

            <!-- 发布新商品 -->
            <div class="rt-pcard rt-mine rt-mine--add" @click="goPublish">
              <div class="rt-mine__plus">+</div>
              <div class="rt-mine__addtext">发布新商品</div>
            </div>
          </div>

          <div v-if="hasMore" class="rt-more">
            <el-button :loading="loading" @click="loadMore">加载更多</el-button>
          </div>
        </template>
      </div>

      <!-- 我的订单 -->
      <div v-else-if="activeTab === 'orders'">
        <div v-if="orderLoading && orders.length === 0" class="rt-state">加载中…</div>
        <EmptyState v-else-if="orders.length === 0" title="暂无订单" desc="还没有任何订单记录" />
        <ul v-else class="rt-olist">
          <li v-for="o in orders" :key="o.id" class="rt-oitem" @click="goDetail(o.productId)">
            <img class="rt-oitem__cover" :src="o.itemCover" :alt="o.itemTitle" @error="onImgError" />
            <div class="rt-oitem__info">
              <div class="rt-oitem__title">{{ o.itemTitle || '商品已下架' }}</div>
              <div class="rt-oitem__sub">¥{{ formatPrice(o.amount) }} · {{ o.role === 'buyer' ? '我买的' : '我卖的' }}</div>
            </div>
            <span class="rt-badge" :class="orderStatus(o.status).cls">{{ orderStatus(o.status).text }}</span>
          </li>
        </ul>
        <div class="rt-more">
          <el-button @click="goOrders">查看全部订单</el-button>
        </div>
      </div>
    </section>

    <!-- 编辑资料弹窗 -->
    <el-dialog v-model="profileVisible" title="编辑资料" width="440px">
      <div class="rt-edit">
        <div class="rt-edit__avatar">
          <img v-if="profileForm.avatar" :src="profileForm.avatar" :alt="profileForm.nickname" @error="onImgError" />
          <span v-else>{{ avatarText }}</span>
          <label class="rt-edit__upload">
            更换头像
            <input type="file" accept="image/*" hidden @change="onAvatarChange" />
          </label>
        </div>
        <el-form label-width="64px">
          <el-form-item label="昵称">
            <el-input v-model="profileForm.nickname" maxlength="20" placeholder="给自己起个昵称" />
          </el-form-item>
          <el-form-item label="简介">
            <el-input
              v-model="profileForm.intro"
              type="textarea"
              :rows="3"
              maxlength="120"
              placeholder="一句话介绍自己（选填）"
            />
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="profileVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingProfile" @click="saveProfile">保存</el-button>
      </template>
    </el-dialog>

    <!-- 编辑商品弹窗 -->
    <el-dialog v-model="editVisible" title="编辑商品" width="440px">
      <el-form label-width="72px">
        <el-form-item label="标题">
          <el-input v-model="editForm.title" maxlength="100" />
        </el-form-item>
        <el-form-item label="价格">
          <el-input v-model="editForm.price" type="number" min="0.01">
            <template #prepend>¥</template>
          </el-input>
        </el-form-item>
        <el-form-item label="原价">
          <el-input v-model="editForm.originalPrice" type="number" min="0">
            <template #prepend>¥</template>
          </el-input>
        </el-form-item>
        <el-form-item label="成色">
          <el-select v-model="editForm.conditionLevel" placeholder="选择成色">
            <el-option v-for="c in conditionOptions" :key="c.value" :label="c.label" :value="c.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="editForm.description" type="textarea" :rows="3" maxlength="2000" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingEdit" @click="saveEdit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import EmptyState from '@/components/EmptyState.vue'
import { getProfile, updateProfile, uploadAvatar } from '@/api/shop/user'
import { myProducts, getProduct, updateProduct, offShelfProduct, relistProduct } from '@/api/shop/product'
import { listMyOrders } from '@/api/shop/order'
import useC2cUserStore from '@/store/modules/c2cUser'
import { setC2cUser } from '@/utils/auth-c2c'

const router = useRouter()
const c2cUser = useC2cUserStore()

const ROLE_TEXT = { 0: '普通用户', 1: '商家', 2: '管理员' }
const roleText = computed(() => ROLE_TEXT[profile.value.role] || '普通用户')
const avatarText = computed(() => (profile.value.nickname || profile.value.username || '我').slice(0, 1).toUpperCase())

const profile = ref({})
const joinText = computed(() => {
  const t = profile.value.createdAt
  if (!t) return '—'
  const d = new Date(t)
  if (Number.isNaN(d.getTime())) return '—'
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
})

// 统计
const statOnSale = ref(0)
const statSold = ref(0)
const statTotal = ref(0)

// Tab
const tabs = [
  { label: '我发布的商品', value: 'products' },
  { label: '我的订单', value: 'orders' }
]
const activeTab = ref('products')

// 商品筛选
const filters = [
  { label: '全部', value: '' },
  { label: '在售', value: 2 },
  { label: '待审核', value: 1 },
  { label: '已下架', value: 3 },
  { label: '已售罄', value: 4 }
]
const activeStatus = ref('')

const PAGE_SIZE = 12
const products = ref([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const loadError = ref(false)
const acting = ref(null)
const hasMore = computed(() => products.value.length < total.value)

const PRODUCT_STATUS = {
  0: { text: '草稿', cls: 'is-draft' },
  1: { text: '待审核', cls: 'is-pending' },
  2: { text: '在售', cls: 'is-onsale' },
  3: { text: '已下架', cls: 'is-offshelf' },
  4: { text: '已售罄', cls: 'is-soldout' },
  5: { text: '已封禁', cls: 'is-banned' }
}
function productStatus(s) {
  return PRODUCT_STATUS[s] || { text: '未知', cls: '' }
}

// 订单
const orders = ref([])
const orderLoading = ref(false)

const conditionOptions = [
  { value: 1, label: '全新' },
  { value: 2, label: '几乎全新' },
  { value: 3, label: '轻微使用' },
  { value: 4, label: '明显使用' },
  { value: 5, label: '老旧磨损' }
]
const ORDER_STATUS = {
  0: { text: '待付款', cls: 'is-wait' }, 1: { text: '待发货', cls: 'is-pay' },
  2: { text: '待收货', cls: 'is-ship' }, 3: { text: '已完成', cls: 'is-done' },
  4: { text: '已取消', cls: 'is-cancel' }, 5: { text: '退款中', cls: 'is-refund' },
  6: { text: '已关闭', cls: 'is-close' }
}
function orderStatus(s) {
  return ORDER_STATUS[s] || { text: '未知', cls: '' }
}

// 编辑资料
const profileVisible = ref(false)
const savingProfile = ref(false)
const profileForm = reactive({ nickname: '', intro: '', avatar: '' })

// 编辑商品
const editVisible = ref(false)
const savingEdit = ref(false)
const editTarget = ref(null)
const editForm = reactive({ title: '', price: '', originalPrice: '', conditionLevel: 3, description: '' })

function formatPrice(v) {
  const n = Number(v)
  return Number.isFinite(n) ? n.toFixed(2) : v
}
function onImgError(e) {
  e.target.style.visibility = 'hidden'
}

async function loadProfile() {
  try {
    const res = await getProfile()
    profile.value = res.data || {}
  } catch (e) {
    // 拦截器已提示；未登录会在 onMounted 拦截跳转
  }
}

async function loadStats() {
  try {
    const [on, sold] = await Promise.all([
      myProducts({ status: 2, size: 1 }),
      myProducts({ status: 4, size: 1 })
    ])
    statOnSale.value = (on.data && on.data.total) || 0
    statSold.value = (sold.data && sold.data.total) || 0
  } catch (e) { /* 忽略 */ }
}

async function loadProducts(reset) {
  if (reset) {
    page.value = 1
    products.value = []
    total.value = 0
  }
  loading.value = true
  loadError.value = false
  try {
    const params = { page: page.value, size: PAGE_SIZE }
    if (activeStatus.value !== '') params.status = activeStatus.value
    const res = await myProducts(params)
    const data = (res && res.data) || {}
    const list = data.list || []
    products.value = reset ? list : products.value.concat(list)
    total.value = data.total || 0
    statTotal.value = data.total || 0
  } catch (e) {
    loadError.value = true
  } finally {
    loading.value = false
  }
}

async function loadOrders() {
  orderLoading.value = true
  try {
    const res = await listMyOrders({ page: 1, size: 5 })
    const data = (res && res.data) || {}
    orders.value = data.list || []
  } catch (e) { /* 忽略 */ }
  finally {
    orderLoading.value = false
  }
}

function selectFilter(v) {
  if (activeStatus.value === v) return
  activeStatus.value = v
  loadProducts(true)
}
function loadMore() {
  page.value += 1
  loadProducts(false)
}

function goPublish() {
  router.push('/publish')
}
function goDetail(id) {
  if (id) router.push(`/product/${id}`)
}
function goOrders() {
  router.push('/orders')
}

// 下架 / 上架
async function onOffShelf(p) {
  try {
    await ElMessageBox.confirm('确定下架这件商品吗？', '提示', { type: 'warning' })
  } catch {
    return
  }
  acting.value = p.id
  try {
    await offShelfProduct(p.id)
    ElMessage.success('已下架')
    loadProducts(true)
    loadStats()
  } catch (e) { /* 拦截器提示 */ }
  finally {
    acting.value = null
  }
}
async function onRelist(p) {
  acting.value = p.id
  try {
    await relistProduct(p.id)
    ElMessage.success('已重新上架')
    loadProducts(true)
    loadStats()
  } catch (e) { /* 拦截器提示 */ }
  finally {
    acting.value = null
  }
}

// 编辑商品
async function onEdit(p) {
  editTarget.value = p.id
  editForm.title = ''
  editForm.price = ''
  editForm.originalPrice = ''
  editForm.conditionLevel = 3
  editForm.description = ''
  try {
    const res = await getProduct(p.id)
    const d = (res && res.data) || {}
    editForm.title = d.title || ''
    editForm.price = d.price != null ? String(d.price) : ''
    editForm.originalPrice = d.originalPrice != null ? String(d.originalPrice) : ''
    editForm.conditionLevel = d.conditionLevel || 3
    editForm.description = d.description || ''
  } catch (e) { /* 用列表回显兜底 */ }
  editVisible.value = true
}
async function saveEdit() {
  if (!editForm.title.trim()) {
    ElMessage.warning('标题不能为空')
    return
  }
  const price = Number(editForm.price)
  if (!Number.isFinite(price) || price <= 0) {
    ElMessage.warning('价格须大于 0')
    return
  }
  savingEdit.value = true
  try {
    await updateProduct(editTarget.value, {
      title: editForm.title.trim(),
      price,
      originalPrice: editForm.originalPrice ? Number(editForm.originalPrice) : null,
      conditionLevel: editForm.conditionLevel,
      description: editForm.description || null
    })
    ElMessage.success('已保存')
    editVisible.value = false
    loadProducts(true)
  } catch (e) { /* 拦截器提示 */ }
  finally {
    savingEdit.value = false
  }
}

// 编辑资料
function openEditProfile() {
  profileForm.nickname = profile.value.nickname || ''
  profileForm.intro = profile.value.intro || ''
  profileForm.avatar = profile.value.avatar || ''
  profileVisible.value = true
}
async function onAvatarChange(e) {
  const file = e.target.files && e.target.files[0]
  if (!file) return
  try {
    const res = await uploadAvatar(file)
    profileForm.avatar = (res.data && res.data.url) || profileForm.avatar
    ElMessage.success('头像已上传')
  } catch (err) { /* 拦截器提示 */ }
  e.target.value = ''
}
async function saveProfile() {
  savingProfile.value = true
  try {
    await updateProfile({
      nickname: profileForm.nickname.trim(),
      intro: profileForm.intro.trim(),
      avatar: profileForm.avatar || null
    })
    profile.value.nickname = profileForm.nickname.trim()
    profile.value.intro = profileForm.intro.trim()
    profile.value.avatar = profileForm.avatar
    // 同步导航栏昵称
    setC2cUser({ account: c2cUser.account, nickname: profileForm.nickname.trim() })
    c2cUser.nickname = profileForm.nickname.trim()
    ElMessage.success('资料已更新')
    profileVisible.value = false
  } catch (e) { /* 拦截器提示 */ }
  finally {
    savingProfile.value = false
  }
}

onMounted(() => {
  if (!c2cUser.token) {
    router.replace({ path: '/auth', query: { redirect: '/profile' } })
    return
  }
  loadProfile()
  loadProducts(true)
  loadStats()
})
</script>

<style scoped lang="scss">
.rt-profile {
  display: flex;
  flex-direction: column;
  gap: var(--rt-space-4);
  padding-top: var(--rt-space-5);
  padding-bottom: var(--rt-space-7);
}

.rt-pcard {
  padding: var(--rt-space-5);
  background: var(--rt-bg-surface);
  border: 1px solid var(--rt-border);
  border-radius: var(--rt-radius-lg);
}

/* 基础信息卡 */
.rt-profile__head {
  display: flex;
  align-items: center;
  gap: var(--rt-space-4);

  @media (max-width: 640px) {
    flex-direction: column;
    align-items: flex-start;
  }
}

.rt-profile__avatar {
  flex: 0 0 auto;
  width: 64px;
  height: 64px;
  border-radius: 50%;
  overflow: hidden;
  background: var(--rt-color-primary);
  color: var(--rt-text-inverse);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--rt-font-size-xl);
  font-weight: 500;

  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }
}

.rt-profile__info {
  flex: 1;
  min-width: 0;
}

.rt-profile__name {
  font-size: var(--rt-font-size-xl);
  font-weight: 500;
  color: var(--rt-text-primary);
  display: flex;
  align-items: center;
  gap: var(--rt-space-2);
}

.rt-profile__role {
  padding: 1px var(--rt-space-2);
  font-size: var(--rt-font-size-xs);
  font-weight: 400;
  color: var(--rt-text-secondary);
  background: var(--rt-bg-surface-muted);
  border-radius: var(--rt-radius-sm);
}

.rt-profile__meta {
  margin-top: var(--rt-space-2);
  font-size: var(--rt-font-size-sm);
  color: var(--rt-text-tertiary);
}

.rt-dot {
  margin: 0 var(--rt-space-2);
}

.rt-profile__intro {
  margin-top: var(--rt-space-2);
  font-size: var(--rt-font-size-sm);
  color: var(--rt-text-secondary);
}

.rt-profile__actions {
  flex: 0 0 auto;
  display: flex;
  flex-direction: column;
  gap: var(--rt-space-2);

  @media (max-width: 640px) {
    flex-direction: row;
    width: 100%;
  }
}

/* 统计 */
.rt-profile__stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: var(--rt-space-4);
  padding: 0;
  background: transparent;
  border: none;
}

.rt-stat {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  padding: var(--rt-space-4);

  b {
    font-size: var(--rt-font-size-2xl);
    color: var(--rt-text-primary);
  }

  span {
    font-size: var(--rt-font-size-sm);
    color: var(--rt-text-tertiary);
  }
}

/* Tab */
.rt-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: var(--rt-space-2);
  margin-bottom: var(--rt-space-4);
  padding-bottom: var(--rt-space-4);
  border-bottom: 1px solid var(--rt-border);
}

.rt-tab {
  padding: 6px var(--rt-space-3);
  font-family: var(--rt-font-family);
  font-size: var(--rt-font-size-sm);
  color: var(--rt-text-secondary);
  background: transparent;
  border: 1px solid transparent;
  border-radius: var(--rt-radius-pill);
  cursor: pointer;

  &:hover {
    color: var(--rt-color-primary);
  }

  &.is-active {
    color: var(--rt-color-primary);
    background: var(--rt-color-primary-bg);
  }
}

.rt-filters {
  display: flex;
  flex-wrap: wrap;
  gap: var(--rt-space-2);
  margin-bottom: var(--rt-space-4);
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

  &.is-active {
    color: var(--rt-text-inverse);
    background: var(--rt-color-primary);
  }
}

.rt-state {
  padding: var(--rt-space-7) 0;
  text-align: center;
  font-size: var(--rt-font-size-sm);
  color: var(--rt-text-tertiary);
}

/* 商品网格（我发布的） */
.rt-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: var(--rt-space-4);
}

.rt-mine {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  cursor: pointer;
  transition: box-shadow 0.15s ease, transform 0.15s ease;

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 6px 18px rgba(0, 0, 0, 0.08);
  }

  &__thumb {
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

  &__foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--rt-space-2);
    margin: var(--rt-space-2) var(--rt-space-3) 0;
  }

  &__views {
    font-size: var(--rt-font-size-xs);
    color: var(--rt-text-tertiary);
  }

  &__ops {
    display: flex;
    gap: var(--rt-space-2);
    padding: var(--rt-space-3) var(--rt-space-3) var(--rt-space-3);
    flex-wrap: wrap;
  }

  &--add {
    align-items: center;
    justify-content: center;
    gap: var(--rt-space-2);
    border-style: dashed;
    color: var(--rt-text-tertiary);
    cursor: pointer;

    &:hover {
      transform: none;
      box-shadow: none;
      border-color: var(--rt-color-primary);
      color: var(--rt-color-primary);
    }
  }

  &__plus {
    font-size: 32px;
    line-height: 1;
    color: var(--rt-color-primary);
  }

  &__addtext {
    font-size: var(--rt-font-size-sm);
  }
}

/* 状态徽标（商品 / 订单共用） */
.rt-badge {
  padding: 1px var(--rt-space-2);
  font-size: var(--rt-font-size-xs);
  border-radius: var(--rt-radius-sm);
  white-space: nowrap;

  &.is-onsale, &.is-done { color: var(--rt-color-success); background: #e7f5ef; }
  &.is-pending, &.is-wait { color: var(--rt-color-warning); background: #fdf3e3; }
  &.is-pay, &.is-ship { color: var(--rt-color-info); background: #eaf3fc; }
  &.is-soldout, &.is-offshelf, &.is-draft, &.is-cancel, &.is-close { color: var(--rt-text-tertiary); background: var(--rt-bg-surface-muted); }
  &.is-banned, &.is-refund { color: var(--rt-color-danger); background: #fdeaea; }
}

/* 订单列表 */
.rt-olist {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--rt-space-3);
}

.rt-oitem {
  display: flex;
  align-items: center;
  gap: var(--rt-space-3);
  padding: var(--rt-space-3);
  border: 1px solid var(--rt-border);
  border-radius: var(--rt-radius-md);
  cursor: pointer;

  &__cover {
    width: 56px;
    height: 56px;
    border-radius: var(--rt-radius-sm);
    object-fit: cover;
    background: var(--rt-bg-surface-muted);
  }

  &__info {
    flex: 1;
    min-width: 0;
  }

  &__title {
    font-size: var(--rt-font-size-md);
    color: var(--rt-text-primary);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__sub {
    margin-top: 4px;
    font-size: var(--rt-font-size-xs);
    color: var(--rt-text-tertiary);
  }
}

.rt-more {
  margin-top: var(--rt-space-4);
  text-align: center;
}

/* 编辑资料弹窗 */
.rt-edit {
  &__avatar {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: var(--rt-space-2);
    margin-bottom: var(--rt-space-4);

    img {
      width: 64px;
      height: 64px;
      border-radius: 50%;
      object-fit: cover;
    }

    span {
      width: 64px;
      height: 64px;
      border-radius: 50%;
      background: var(--rt-color-primary);
      color: var(--rt-text-inverse);
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: var(--rt-font-size-xl);
    }
  }

  &__upload {
    font-size: var(--rt-font-size-sm);
    color: var(--rt-color-primary);
    cursor: pointer;
  }
}
</style>
