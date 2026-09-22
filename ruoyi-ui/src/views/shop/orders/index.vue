<template>
  <div class="rt-container rt-orders">
    <section class="rt-card">
      <div class="rt-card__head">
        <h1 class="rt-card__title">我的订单</h1>
        <span class="rt-muted">共 {{ total }} 笔</span>
      </div>

      <!-- 状态筛选 Tab -->
      <div class="rt-tabs">
        <button
          v-for="t in tabs"
          :key="t.value"
          type="button"
          class="rt-tab"
          :class="{ 'is-active': activeStatus === t.value }"
          @click="selectTab(t.value)"
        >{{ t.label }}</button>
      </div>

      <div v-if="loading && orders.length === 0" class="rt-state">加载中…</div>
      <div v-else-if="loadError" class="rt-state">
        <span>订单加载失败</span>
        <el-button link type="primary" @click="loadOrders(true)">重试</el-button>
      </div>
      <EmptyState v-else-if="orders.length === 0" title="暂无订单" :desc="emptyDesc" />

      <template v-else>
        <ul class="rt-order-list">
          <li v-for="o in orders" :key="o.id" class="rt-order">
            <div class="rt-order__top">
              <span class="rt-order__no">订单号 {{ o.orderNo }}</span>
              <span class="rt-order__role" :class="o.role === 'buyer' ? 'is-buyer' : 'is-seller'">
                {{ o.role === 'buyer' ? '我买的' : '我卖的' }}
              </span>
              <span class="rt-order__status" :class="statusClass(o.status)">{{ statusText(o.status) }}</span>
              <span class="rt-order__time">{{ formatTime(o.createdAt) }}</span>
            </div>

            <div class="rt-order__body" @click="goDetail(o.productId)">
              <img class="rt-order__cover" :src="o.itemCover" :alt="o.itemTitle" @error="onImgError" />
              <div class="rt-order__info">
                <div class="rt-order__title">{{ o.itemTitle || '商品已下架' }}</div>
                <div class="rt-order__sub">
                  <span v-if="o.itemPrice != null">单价 ¥{{ formatPrice(o.itemPrice) }}</span>
                  <span v-if="o.itemQuantity">× {{ o.itemQuantity }}</span>
                </div>
              </div>
              <div class="rt-order__amount">
                <span>实付</span><b>¥{{ formatPrice(o.amount) }}</b>
              </div>
            </div>

            <div class="rt-order__actions">
              <!-- 买家：待付款 -->
              <el-button
                v-if="o.role === 'buyer' && o.status === 0"
                size="small" type="primary"
                :loading="paying === o.id"
                @click="onPay(o)"
              >去支付</el-button>
              <el-button
                v-if="o.role === 'buyer' && o.status === 0"
                size="small" type="danger" plain
                :loading="acting === o.id"
                @click="onCancel(o)"
              >取消订单</el-button>
              <!-- 买家：待收货 -->
              <el-button
                v-if="o.role === 'buyer' && o.status === 2"
                size="small" type="primary"
                :loading="acting === o.id"
                @click="onConfirm(o)"
              >确认收货</el-button>
              <!-- 卖家：待发货 -->
              <el-button
                v-if="o.role === 'seller' && o.status === 1"
                size="small" type="primary"
                :loading="acting === o.id"
                @click="onShip(o)"
              >发货</el-button>
              <span class="rt-order__hint">{{ actionHint(o) }}</span>
            </div>
          </li>
        </ul>

        <div v-if="hasMore" class="rt-more">
          <el-button :loading="loading" @click="loadMore">加载更多</el-button>
        </div>
      </template>
    </section>

    <!-- 发货弹窗 -->
    <el-dialog v-model="shipVisible" title="填写物流信息" width="420px">
      <el-form label-width="80px">
        <el-form-item label="物流公司">
          <el-input v-model="shipForm.company" placeholder="如 顺丰 / 中通 / 圆通" />
        </el-form-item>
        <el-form-item label="运单号">
          <el-input v-model="shipForm.trackingNo" placeholder="请输入运单号" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="shipVisible = false">取消</el-button>
        <el-button type="primary" :loading="acting" @click="submitShip">确认发货</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import EmptyState from '@/components/EmptyState.vue'
import { listMyOrders, cancelOrder, confirmReceive, shipOrder } from '@/api/shop/order'
import { payOrder } from '@/api/shop/payment'

const router = useRouter()

// status: 0待付款 1待发货 2待收货 3已完成 4已取消 5退款中 6已关闭
const tabs = [
  { label: '全部', value: '' },
  { label: '待付款', value: 0 },
  { label: '待发货', value: 1 },
  { label: '待收货', value: 2 },
  { label: '已完成', value: 3 },
  { label: '退款/售后', value: 5 }
]
const activeStatus = ref('')

const PAGE_SIZE = 10
const orders = ref([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const loadError = ref(false)
const acting = ref(null) // 正在操作的订单 id
const paying = ref(null) // 正在支付的订单 id

const hasMore = computed(() => orders.value.length < total.value)
const emptyDesc = computed(() => {
  if (activeStatus.value === '') return '还没有任何订单，去首页逛逛吧'
  const t = tabs.find(x => x.value === activeStatus.value)
  return `没有「${t ? t.label : ''}」状态的订单`
})

const shipVisible = ref(false)
const shipForm = ref({ company: '', trackingNo: '' })
const shipTarget = ref(null)

function formatPrice(v) {
  const n = Number(v)
  return Number.isFinite(n) ? n.toFixed(2) : v
}
function formatTime(t) {
  if (!t) return ''
  const d = new Date(t)
  if (Number.isNaN(d.getTime())) return ''
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}
function statusText(s) {
  return ({
    0: '待付款', 1: '待发货', 2: '待收货', 3: '已完成',
    4: '已取消', 5: '退款中', 6: '已关闭'
  })[s] || '未知'
}
function statusClass(s) {
  return {
    0: 'is-wait', 1: 'is-pay', 2: 'is-ship', 3: 'is-done',
    4: 'is-cancel', 5: 'is-refund', 6: 'is-close'
  }[s] || ''
}
function actionHint(o) {
  if (o.role === 'buyer' && o.status === 0) return '请在 30 分钟内完成支付'
  if (o.role === 'buyer' && o.status === 5) return '售后处理中，请耐心等待'
  if (o.role === 'seller' && o.status === 5) return '买家发起售后，请及时处理'
  return ''
}
function onImgError(e) {
  e.target.style.visibility = 'hidden'
}

async function loadOrders(reset) {
  if (reset) {
    page.value = 1
    orders.value = []
    total.value = 0
  }
  loading.value = true
  loadError.value = false
  try {
    const params = { page: page.value, size: PAGE_SIZE }
    if (activeStatus.value !== '') params.status = activeStatus.value
    const res = await listMyOrders(params)
    const data = (res && res.data) || {}
    const list = data.list || []
    orders.value = reset ? list : orders.value.concat(list)
    total.value = data.total || 0
  } catch (e) {
    loadError.value = true
  } finally {
    loading.value = false
  }
}

function selectTab(v) {
  if (activeStatus.value === v) return
  activeStatus.value = v
  loadOrders(true)
}
function loadMore() {
  page.value += 1
  loadOrders(false)
}
function goDetail(id) {
  if (id) router.push(`/product/${id}`)
}

async function onCancel(o) {
  try {
    await ElMessageBox.confirm('确定取消这笔订单吗？', '提示', { type: 'warning' })
  } catch {
    return
  }
  acting.value = o.id
  try {
    await cancelOrder(o.id)
    ElMessage.success('已取消订单')
    loadOrders(true)
  } catch (e) {
    // 拦截器已提示
  } finally {
    acting.value = null
  }
}

async function onPay(o) {
  if (!o.paymentNo) {
    ElMessage.warning('找不到支付单号，请刷新后重试')
    return
  }
  paying.value = o.id
  try {
    await payOrder(o.paymentNo)
    ElMessage.success('支付成功，已通知卖家发货')
    loadOrders(true)
  } catch (e) {
    // 拦截器已提示
  } finally {
    paying.value = null
  }
}

async function onConfirm(o) {
  acting.value = o.id
  try {
    await confirmReceive(o.id)
    ElMessage.success('已确认收货')
    loadOrders(true)
  } catch (e) {
    // 拦截器已提示
  } finally {
    acting.value = null
  }
}

function onShip(o) {
  shipTarget.value = o
  shipForm.value = { company: '', trackingNo: '' }
  shipVisible.value = true
}
async function submitShip() {
  if (!shipForm.value.company.trim() || !shipForm.value.trackingNo.trim()) {
    ElMessage.warning('请填写物流公司与运单号')
    return
  }
  acting.value = shipTarget.value.id
  try {
    await shipOrder(shipTarget.value.id, { ...shipForm.value })
    ElMessage.success('已发货')
    shipVisible.value = false
    loadOrders(true)
  } catch (e) {
    // 拦截器已提示
  } finally {
    acting.value = null
  }
}

onMounted(() => loadOrders(true))
</script>

<style scoped lang="scss">
.rt-orders {
  padding-top: var(--rt-space-5);
  padding-bottom: var(--rt-space-7);
}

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

/* 状态 Tab */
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
    font-weight: 600;
  }
}

.rt-state {
  padding: var(--rt-space-7) 0;
  text-align: center;
  font-size: var(--rt-font-size-sm);
  color: var(--rt-text-tertiary);
}

/* 订单列表 */
.rt-order-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--rt-space-3);
}

.rt-order {
  overflow: hidden;
  border: 1px solid var(--rt-border);
  border-radius: var(--rt-radius-md);

  &__top {
    display: flex;
    align-items: center;
    gap: var(--rt-space-3);
    padding: var(--rt-space-2) var(--rt-space-3);
    background: var(--rt-bg-surface-muted);
    font-size: var(--rt-font-size-xs);
    color: var(--rt-text-tertiary);
  }

  &__no {
    color: var(--rt-text-secondary);
  }

  &__role {
    padding: 1px var(--rt-space-2);
    border-radius: var(--rt-radius-sm);

    &.is-buyer {
      color: var(--rt-color-info);
      background: #eaf3fc;
    }

    &.is-seller {
      color: var(--rt-color-success);
      background: #e7f5ef;
    }
  }

  &__status {
    margin-left: auto;
    font-weight: 600;

    &.is-wait { color: var(--rt-color-warning); }
    &.is-pay { color: var(--rt-color-info); }
    &.is-ship { color: var(--rt-color-primary); }
    &.is-done { color: var(--rt-color-success); }
    &.is-cancel, &.is-close { color: var(--rt-text-tertiary); }
    &.is-refund { color: var(--rt-color-danger); }
  }

  &__body {
    display: flex;
    align-items: center;
    gap: var(--rt-space-3);
    padding: var(--rt-space-3);
    cursor: pointer;
  }

  &__cover {
    width: 72px;
    height: 72px;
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
    display: flex;
    gap: var(--rt-space-3);
  }

  &__amount {
    flex: 0 0 auto;
    text-align: right;
    font-size: var(--rt-font-size-xs);
    color: var(--rt-text-tertiary);

    b {
      display: block;
      font-size: var(--rt-font-size-lg);
      color: var(--rt-color-primary);
    }
  }

  &__actions {
    display: flex;
    align-items: center;
    gap: var(--rt-space-2);
    padding: 0 var(--rt-space-3) var(--rt-space-3);
  }

  &__hint {
    font-size: var(--rt-font-size-xs);
    color: var(--rt-text-tertiary);
  }
}

.rt-more {
  margin-top: var(--rt-space-4);
  text-align: center;
}
</style>
