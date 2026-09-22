<template>
  <div class="rt-container rt-detail">
    <!-- 加载 / 异常 -->
    <section v-if="loading" class="rt-card rt-state">正在加载商品详情…</section>

    <section v-else-if="notFound" class="rt-card rt-state">
      <EmptyState title="商品不存在或已下架" desc="该商品可能已被卖家下架，回首页看看其他好物吧" />
      <div class="rt-state__actions">
        <el-button type="primary" @click="goHome">返回首页</el-button>
      </div>
    </section>

    <section v-else-if="error" class="rt-card rt-state">
      <EmptyState title="加载失败" desc="网络异常，请稍后重试" />
      <div class="rt-state__actions">
        <el-button type="primary" @click="loadDetail">重试</el-button>
      </div>
    </section>

    <template v-else>
      <!-- 上：图廊 + 信息 -->
      <section class="rt-detail__main">
        <!-- 图廊 -->
        <div class="rt-gallery">
          <div class="rt-gallery__main">
            <img v-if="activeImage" :src="activeImage" :alt="product.title" />
            <span v-else class="rt-gallery__ph">闲置好物</span>
          </div>
          <div v-if="images.length > 1" class="rt-gallery__thumbs">
            <button
              v-for="(img, i) in images"
              :key="i"
              type="button"
              class="rt-gallery__thumb"
              :class="{ 'is-active': activeImage === img }"
              @click="activeImage = img"
            >
              <img :src="img" :alt="`图${i + 1}`" loading="lazy" />
            </button>
          </div>
        </div>

        <!-- 信息 -->
        <div class="rt-info">
          <h1 class="rt-info__title">{{ product.title }}</h1>

          <div class="rt-info__price">
            <span class="rt-info__price-now"><i>¥</i>{{ formatPrice(product.price) }}</span>
            <span v-if="hasDiscount" class="rt-info__price-old">¥{{ formatPrice(product.originalPrice) }}</span>
            <span v-if="hasDiscount" class="rt-info__price-off">省 {{ formatPrice(subPrice) }}</span>
          </div>

          <ul class="rt-info__specs">
            <li><span>成色</span><b>{{ product.conditionText || '—' }}</b></li>
            <li><span>库存</span><b>{{ product.stock != null ? product.stock + ' 件' : '—' }}</b></li>
            <li v-if="categoryName"><span>分类</span><b>{{ categoryName }}</b></li>
            <li><span>浏览</span><b>{{ product.viewCount || 0 }}</b></li>
            <li><span>收藏</span><b>{{ product.favCount || 0 }}</b></li>
          </ul>

          <p class="rt-info__desc">{{ product.description || '卖家很懒，没有写更多描述～' }}</p>

          <div class="rt-info__actions">
            <el-button size="large" type="success" @click="openBuy">立即购买</el-button>
            <el-button
              size="large"
              :type="favored ? 'warning' : 'default'"
              :icon="favored ? StarFilled : Star"
              @click="toggleFav"
            >{{ favored ? '已收藏' : '收藏' }}</el-button>
            <el-button size="large" type="primary" @click="contactSeller">联系卖家</el-button>
          </div>
        </div>
      </section>

      <!-- 卖家卡片 -->
      <section v-if="seller" class="rt-card rt-seller">
        <img class="rt-seller__avatar" :src="seller.avatar" :alt="seller.nickname" @error="onAvatarError" />
        <div class="rt-seller__meta">
          <div class="rt-seller__name">{{ seller.nickname || '匿名用户' }}</div>
          <div class="rt-seller__credit">
            信用分 <b>{{ seller.creditScore != null ? seller.creditScore : '—' }}</b>
          </div>
        </div>
        <el-button class="rt-seller__btn" @click="contactSeller">私信</el-button>
      </section>

      <!-- 咨询 -->
      <section class="rt-card rt-qa">
        <div class="rt-card__head">
          <h2 class="rt-card__title">商品咨询</h2>
          <span class="rt-muted">{{ inquiries.length }} 条</span>
        </div>

        <div class="rt-qa__ask">
          <el-input
            v-model="askText"
            placeholder="有疑问？问问卖家（登录后可见回复）"
            :disabled="asking"
            maxlength="200"
            show-word-limit
            @keyup.enter="submitAsk"
          />
          <el-button type="primary" :loading="asking" @click="submitAsk">提问</el-button>
        </div>

        <div v-if="inquiryLoading" class="rt-muted rt-qa__hint">咨询加载中…</div>
        <EmptyState v-else-if="inquiries.length === 0" title="还没有咨询" desc="成为第一个提问的人吧" />
        <ul v-else class="rt-qa__list">
          <li v-for="q in inquiries" :key="q.id" class="rt-qa__item">
            <span class="rt-qa__q">Q：{{ q.content }}</span>
            <span class="rt-qa__time">{{ formatTime(q.createdAt) }}</span>
          </li>
        </ul>
      </section>

      <!-- 同类推荐 -->
      <section v-if="related.length" class="rt-card">
        <div class="rt-card__head"><h2 class="rt-card__title">同类推荐</h2></div>
        <div class="rt-grid">
          <article
            v-for="p in related"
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
              <span class="rt-seller-name">{{ sellerName(p) }}</span>
            </div>
          </article>
        </div>
      </section>
    </template>

    <!-- 结算 / 立即购买弹窗 -->
    <el-dialog v-model="buyVisible" title="确认订单" width="460px" :close-on-click-modal="false">
      <div class="rt-buy">
        <div class="rt-buy__product">
          <img v-if="activeImage" :src="activeImage" class="rt-buy__cover" :alt="product.title" />
          <div class="rt-buy__meta">
            <div class="rt-buy__title">{{ product.title }}</div>
            <div class="rt-buy__price">¥{{ formatPrice(product.price) }}</div>
          </div>
        </div>

        <div class="rt-buy__block">
          <div class="rt-buy__label">收货地址</div>
          <template v-if="!showAddrForm">
            <el-select v-model="selectedAddressId" placeholder="请选择收货地址" :loading="addressLoading" style="width:100%">
              <el-option v-for="a in addresses" :key="a.id" :label="addrText(a)" :value="a.id" />
            </el-select>
            <div class="rt-buy__row">
              <el-button link type="primary" @click="showAddrForm = true">+ 新增地址</el-button>
              <span v-if="addresses.length === 0 && !addressLoading" class="rt-buy__hint">还没有收货地址，先新增一个</span>
            </div>
          </template>
          <template v-else>
            <el-input v-model="addrForm.receiver" placeholder="收货人" />
            <el-input v-model="addrForm.phone" placeholder="手机号" />
            <div class="rt-buy__grid3">
              <el-input v-model="addrForm.province" placeholder="省" />
              <el-input v-model="addrForm.city" placeholder="市" />
              <el-input v-model="addrForm.district" placeholder="区/县" />
            </div>
            <el-input v-model="addrForm.detail" placeholder="详细地址" />
            <div class="rt-buy__row">
              <el-button size="small" @click="showAddrForm = false">取消</el-button>
              <el-button size="small" type="primary" :loading="addressSaving" @click="saveAddressAndUse">保存并使用</el-button>
            </div>
          </template>
        </div>

        <div class="rt-buy__block rt-buy__qty">
          <span class="rt-buy__label">购买数量</span>
          <el-input-number v-model="quantity" :min="1" :max="maxQty" />
          <span class="rt-buy__stock">库存 {{ product.stock != null ? product.stock : '—' }} 件</span>
        </div>

        <div class="rt-buy__total">
          <span>合计</span><b>¥{{ buyTotal }}</b>
        </div>
        <div class="rt-buy__note">当前为沙箱环境，提交订单后请在「我的订单」点击「去支付」完成担保托管，卖家发货后你可在「我的订单」确认收货。</div>
      </div>
      <template #footer>
        <el-button @click="buyVisible = false">取消</el-button>
        <el-button type="success" :loading="buying" @click="submitBuy">提交订单并支付</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Star, StarFilled } from '@element-plus/icons-vue'
import EmptyState from '@/components/EmptyState.vue'
import {
  getProduct,
  getRelated,
  listInquiries,
  postInquiry,
  favoriteProduct,
  unfavoriteProduct
} from '@/api/shop/product'
import { startConversation } from '@/api/shop/message'
import { listAddresses, createAddress } from '@/api/shop/user'
import { createOrder } from '@/api/shop/order'
import { getC2cToken } from '@/utils/auth-c2c'

const route = useRoute()
const router = useRouter()

const product = ref({})
const images = ref([])
const activeImage = ref('')
const seller = ref(null)
const categoryName = ref('')
const related = ref([])

const loading = ref(false)
const error = ref(false)
const notFound = ref(false)
const favored = ref(false)

const inquiries = ref([])
const inquiryLoading = ref(false)
const askText = ref('')
const asking = ref(false)

const hasDiscount = computed(() =>
  product.value.originalPrice != null &&
  Number(product.value.originalPrice) > Number(product.value.price || 0)
)
const subPrice = computed(() =>
  hasDiscount.value ? Number(product.value.originalPrice) - Number(product.value.price) : 0
)

function formatPrice(v) {
  const n = Number(v)
  return Number.isFinite(n) ? n.toFixed(2) : v
}
function sellerName(p) {
  return (p.seller && p.seller.nickname) || '匿名'
}
function formatTime(t) {
  if (!t) return ''
  const d = new Date(t)
  if (Number.isNaN(d.getTime())) return ''
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}
function onAvatarError(e) {
  e.target.style.visibility = 'hidden'
}

async function loadDetail() {
  const id = route.params.id
  loading.value = true
  error.value = false
  notFound.value = false
  try {
    const res = await getProduct(id)
    const data = (res && res.data) || {}
    if (!data.id) {
      notFound.value = true
      return
    }
    product.value = data
    images.value = (data.images && data.images.length ? data.images : (data.coverImage ? [data.coverImage] : []))
    activeImage.value = images.value[0] || ''
    seller.value = data.seller || null
    categoryName.value = data.category && data.category.name ? data.category.name : ''
    favored.value = false
    loadRelated(id)
    loadInquiries(id)
  } catch (e) {
    // 后端对「未上架/不存在」抛 A1004 之类业务码，统一视为已下架
    notFound.value = true
    error.value = false
  } finally {
    loading.value = false
  }
}

async function loadRelated(id) {
  try {
    const res = await getRelated(id)
    related.value = (res && res.data) || []
  } catch (e) {
    related.value = []
  }
}

async function loadInquiries(id) {
  inquiryLoading.value = true
  try {
    const res = await listInquiries(id)
    inquiries.value = (res && res.data) || []
  } catch (e) {
    inquiries.value = []
  } finally {
    inquiryLoading.value = false
  }
}

async function toggleFav() {
  const id = product.value.id
  if (!id) return
  try {
    if (favored.value) {
      await unfavoriteProduct(id)
      favored.value = false
      ElMessage.success('已取消收藏')
    } else {
      await favoriteProduct(id)
      favored.value = true
      ElMessage.success('收藏成功')
    }
  } catch (e) {
    // 未登录时拦截器会引导去登录，这里不重复提示
  }
}

async function submitAsk() {
  const content = askText.value.trim()
  if (!content) return
  asking.value = true
  try {
    await postInquiry(product.value.id, content)
    askText.value = ''
    ElMessage.success('咨询已提交')
    loadInquiries(product.value.id)
  } catch (e) {
    // 未登录 A0002 由拦截器处理
  } finally {
    asking.value = false
  }
}

async function contactSeller() {
  const peerId = seller.value && seller.value.id
  if (!peerId) return
  try {
    const res = await startConversation(peerId)
    const conv = (res && res.data) || {}
    router.push(conv.id ? `/messages?conv=${conv.id}` : '/messages')
  } catch (e) {
    // 未登录时拦截器会跳转登录
  }
}

function goDetail(id) {
  router.push(`/product/${id}`)
}
function goHome() {
  router.push('/')
}

/* ---- 立即购买 / 结算 ---- */
const buyVisible = ref(false)
const addresses = ref([])
const addressLoading = ref(false)
const addressSaving = ref(false)
const selectedAddressId = ref(null)
const showAddrForm = ref(false)
const addrForm = ref({ receiver: '', phone: '', province: '', city: '', district: '', detail: '', isDefault: 0 })
const quantity = ref(1)
const buying = ref(false)

const maxQty = computed(() => Math.max(1, Number(product.value.stock) || 1))
const buyTotal = computed(() => {
  const p = Number(product.value.price || 0)
  return (p * quantity.value).toFixed(2)
})

function addrText(a) {
  if (!a) return ''
  const def = a.isDefault === 1 ? '（默认）' : ''
  return `${a.receiver} ${a.phone} ${a.province}${a.city}${a.district}${a.detail}${def}`
}

function openBuy() {
  const token = getC2cToken()
  if (!token) {
    ElMessage.warning('请先登录后再购买')
    window.location.href = '/auth?redirect=' + encodeURIComponent(window.location.pathname + window.location.search)
    return
  }
  quantity.value = 1
  selectedAddressId.value = null
  showAddrForm.value = false
  addrForm.value = { receiver: '', phone: '', province: '', city: '', district: '', detail: '', isDefault: 0 }
  buyVisible.value = true
  loadAddresses()
}

async function loadAddresses() {
  addressLoading.value = true
  try {
    const res = await listAddresses()
    addresses.value = (res && res.data) || []
    const def = addresses.value.find(a => a.isDefault === 1) || addresses.value[0]
    selectedAddressId.value = def ? def.id : null
  } catch (e) {
    addresses.value = []
  } finally {
    addressLoading.value = false
  }
}

async function saveAddressAndUse() {
  const f = addrForm.value
  if (!f.receiver.trim() || !f.phone.trim() || !f.province.trim() || !f.city.trim() || !f.district.trim() || !f.detail.trim()) {
    ElMessage.warning('请填写完整的收货信息')
    return
  }
  addressSaving.value = true
  try {
    const res = await createAddress({ ...f })
    const addr = (res && res.data) || {}
    if (addr.id) {
      await loadAddresses()
      selectedAddressId.value = addr.id
      showAddrForm.value = false
      ElMessage.success('地址已保存')
    }
  } catch (e) {
    // 拦截器已提示
  } finally {
    addressSaving.value = false
  }
}

async function submitBuy() {
  const productId = product.value.id
  if (!productId) return
  if (!selectedAddressId.value) {
    ElMessage.warning('请选择或新增收货地址')
    return
  }
  if (quantity.value < 1) {
    ElMessage.warning('购买数量至少为 1')
    return
  }
  buying.value = true
  try {
    const idem = (window.crypto && crypto.randomUUID)
      ? crypto.randomUUID()
      : ('idem-' + Date.now() + '-' + Math.floor(Math.random() * 1e6))
    await createOrder({
      productId,
      quantity: quantity.value,
      addressId: selectedAddressId.value,
      idempotencyKey: idem
    })
    ElMessage.success('订单已提交，请在「我的订单」完成支付')
    buyVisible.value = false
    router.push('/orders')
  } catch (e) {
    // 拦截器已提示业务错误
  } finally {
    buying.value = false
  }
}

watch(() => route.params.id, () => {
  // 路由到另一商品时重新加载
  Object.assign(product.value, {})
  loadDetail()
})

onMounted(loadDetail)
</script>

<style scoped lang="scss">
.rt-detail {
  display: flex;
  flex-direction: column;
  gap: var(--rt-space-4);
  padding-top: var(--rt-space-5);
  padding-bottom: var(--rt-space-7);
}

.rt-state {
  padding: var(--rt-space-7) var(--rt-space-5);
  text-align: center;
  font-size: var(--rt-font-size-sm);
  color: var(--rt-text-tertiary);

  &__actions {
    margin-top: var(--rt-space-4);
  }
}

/* ---- 主区 ---- */
.rt-detail__main {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: var(--rt-space-5);
  padding: var(--rt-space-5);
  background: var(--rt-bg-surface);
  border: 1px solid var(--rt-border);
  border-radius: var(--rt-radius-lg);
}

/* 图廊 */
.rt-gallery {
  &__main {
    display: flex;
    align-items: center;
    justify-content: center;
    aspect-ratio: 1 / 1;
    overflow: hidden;
    background: var(--rt-bg-surface-muted);
    border-radius: var(--rt-radius-md);

    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }
  }

  &__ph {
    font-size: var(--rt-font-size-lg);
    letter-spacing: 4px;
    color: var(--rt-text-tertiary);
  }

  &__thumbs {
    display: flex;
    flex-wrap: wrap;
    gap: var(--rt-space-2);
    margin-top: var(--rt-space-3);
  }

  &__thumb {
    width: 64px;
    height: 64px;
    padding: 0;
    overflow: hidden;
    background: var(--rt-bg-surface-muted);
    border: 2px solid transparent;
    border-radius: var(--rt-radius-sm);
    cursor: pointer;

    img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }

    &.is-active {
      border-color: var(--rt-color-primary);
    }
  }
}

/* 信息 */
.rt-info {
  display: flex;
  flex-direction: column;
  min-width: 0;

  &__title {
    margin: 0;
    font-family: var(--rt-font-family);
    font-size: var(--rt-font-size-2xl);
    line-height: 1.4;
    color: var(--rt-text-primary);
  }

  &__price {
    display: flex;
    align-items: baseline;
    gap: var(--rt-space-2);
    margin-top: var(--rt-space-3);

    &-now {
      font-size: 30px;
      font-weight: 700;
      color: var(--rt-color-primary);

      i {
        margin-right: 2px;
        font-size: var(--rt-font-size-lg);
        font-weight: 500;
        font-style: normal;
      }
    }

    &-old {
      font-size: var(--rt-font-size-md);
      color: var(--rt-text-tertiary);
      text-decoration: line-through;
    }

    &-off {
      padding: 1px var(--rt-space-2);
      font-size: var(--rt-font-size-xs);
      color: var(--rt-color-danger);
      background: #fdeaea;
      border-radius: var(--rt-radius-sm);
    }
  }

  &__specs {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: var(--rt-space-2) var(--rt-space-4);
    margin: var(--rt-space-4) 0 0;
    padding: var(--rt-space-3) 0;
    list-style: none;
    border-top: 1px dashed var(--rt-border);
    border-bottom: 1px dashed var(--rt-border);

    li {
      display: flex;
      justify-content: space-between;
      font-size: var(--rt-font-size-sm);

      span {
        color: var(--rt-text-tertiary);
      }

      b {
        color: var(--rt-text-primary);
        font-weight: 500;
      }
    }
  }

  &__desc {
    margin: var(--rt-space-4) 0 0;
    font-size: var(--rt-font-size-md);
    line-height: var(--rt-line-height);
    color: var(--rt-text-secondary);
    white-space: pre-wrap;
  }

  &__actions {
    display: flex;
    gap: var(--rt-space-3);
    margin-top: var(--rt-space-5);
  }
}

/* 卖家卡片 */
.rt-seller {
  display: flex;
  align-items: center;
  gap: var(--rt-space-3);
  padding: var(--rt-space-4) var(--rt-space-5);

  &__avatar {
    width: 48px;
    height: 48px;
    border-radius: var(--rt-radius-pill);
    object-fit: cover;
    background: var(--rt-bg-surface-muted);
  }

  &__meta {
    flex: 1;
    min-width: 0;
  }

  &__name {
    font-size: var(--rt-font-size-md);
    font-weight: 600;
    color: var(--rt-text-primary);
  }

  &__credit {
    margin-top: 2px;
    font-size: var(--rt-font-size-xs);
    color: var(--rt-text-tertiary);

    b {
      color: var(--rt-color-success);
    }
  }

  &__btn {
    flex: 0 0 auto;
  }
}

/* 咨询 */
.rt-qa {
  &__ask {
    display: flex;
    gap: var(--rt-space-2);
    margin-bottom: var(--rt-space-4);
  }

  &__hint {
    padding: var(--rt-space-2) 0;
  }

  &__list {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: var(--rt-space-2);
  }

  &__item {
    display: flex;
    justify-content: space-between;
    gap: var(--rt-space-3);
    padding: var(--rt-space-3);
    background: var(--rt-bg-surface-muted);
    border-radius: var(--rt-radius-md);
  }

  &__q {
    font-size: var(--rt-font-size-sm);
    color: var(--rt-text-primary);
  }

  &__time {
    flex: 0 0 auto;
    font-size: var(--rt-font-size-xs);
    color: var(--rt-text-tertiary);
  }
}

/* 通用 */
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

/* 同类推荐网格 */
.rt-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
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

.rt-seller-name {
  font-size: var(--rt-font-size-xs);
  color: var(--rt-text-tertiary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 结算弹窗 */
.rt-buy {
  display: flex;
  flex-direction: column;
  gap: var(--rt-space-4);

  &__product {
    display: flex;
    align-items: center;
    gap: var(--rt-space-3);
    padding: var(--rt-space-3);
    background: var(--rt-bg-surface-muted);
    border-radius: var(--rt-radius-md);
  }

  &__cover {
    width: 56px;
    height: 56px;
    border-radius: var(--rt-radius-sm);
    object-fit: cover;
    background: var(--rt-bg-surface);
    flex: 0 0 auto;
  }

  &__title {
    font-size: var(--rt-font-size-md);
    color: var(--rt-text-primary);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__price {
    margin-top: 4px;
    font-size: var(--rt-font-size-lg);
    font-weight: 700;
    color: var(--rt-color-primary);
  }

  &__block {
    display: flex;
    flex-direction: column;
    gap: var(--rt-space-2);
  }

  &__label {
    font-size: var(--rt-font-size-sm);
    color: var(--rt-text-secondary);
    font-weight: 500;
  }

  &__row {
    display: flex;
    align-items: center;
    gap: var(--rt-space-2);
  }

  &__grid3 {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: var(--rt-space-2);
  }

  &__hint {
    font-size: var(--rt-font-size-xs);
    color: var(--rt-text-tertiary);
  }

  &__qty {
    flex-direction: row;
    align-items: center;
    gap: var(--rt-space-3);
  }

  &__stock {
    font-size: var(--rt-font-size-xs);
    color: var(--rt-text-tertiary);
  }

  &__total {
    display: flex;
    align-items: baseline;
    justify-content: flex-end;
    gap: var(--rt-space-2);
    font-size: var(--rt-font-size-sm);
    color: var(--rt-text-secondary);

    b {
      font-size: var(--rt-font-size-xl);
      color: var(--rt-color-primary);
    }
  }

  &__note {
    font-size: var(--rt-font-size-xs);
    line-height: 1.6;
    color: var(--rt-text-tertiary);
    background: var(--rt-bg-surface-muted);
    border-radius: var(--rt-radius-sm);
    padding: var(--rt-space-2) var(--rt-space-3);
  }
}

@media (max-width: 860px) {
  .rt-detail__main {
    grid-template-columns: 1fr;
  }
}
</style>
