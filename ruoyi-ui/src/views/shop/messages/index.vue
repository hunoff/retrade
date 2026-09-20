<template>
  <div class="rt-container rt-msg">
    <section class="rt-msg__panel">
      <!-- 会话列表 -->
      <aside class="rt-msg__list">
        <div class="rt-msg__list-head">
          <h1 class="rt-msg__title">消息</h1>
          <span class="rt-muted">{{ conversations.length }} 个会话</span>
        </div>

        <div v-if="listLoading && conversations.length === 0" class="rt-state">加载中…</div>
        <div v-else-if="listError" class="rt-state">
          <span>加载失败</span>
          <el-button link type="primary" @click="loadConversations">重试</el-button>
        </div>
        <EmptyState v-else-if="conversations.length === 0" title="还没有消息" desc="去商品详情页「联系卖家」发起私信吧" />

        <ul v-else class="rt-conv">
          <li
            v-for="c in conversations"
            :key="c.id"
            class="rt-conv__item"
            :class="{ 'is-active': activeId === c.id }"
            @click="openConv(c)"
          >
            <img class="rt-conv__avatar" :src="c.peerAvatar" :alt="c.peerNickname" @error="onImgError" />
            <div class="rt-conv__body">
              <div class="rt-conv__name">{{ c.peerNickname || '用户' + c.peerId }}</div>
              <div class="rt-conv__last">{{ c.lastMsg || '暂无消息' }}</div>
            </div>
            <span v-if="c.unreadCount" class="rt-conv__badge">{{ c.unreadCount > 99 ? '99+' : c.unreadCount }}</span>
          </li>
        </ul>
      </aside>

      <!-- 聊天区 -->
      <div class="rt-msg__chat">
        <template v-if="activeConv">
          <header class="rt-chat__head">
            <img class="rt-chat__avatar" :src="activeConv.peerAvatar" :alt="activeConv.peerNickname" @error="onImgError" />
            <div>
              <div class="rt-chat__name">{{ activeConv.peerNickname || '用户' + activeConv.peerId }}</div>
              <div class="rt-chat__credit" v-if="activeConv.peerCreditScore != null">信用分 {{ activeConv.peerCreditScore }}</div>
            </div>
          </header>

          <div ref="scrollEl" class="rt-chat__body">
            <div v-if="historyLoading" class="rt-state">消息加载中…</div>
            <EmptyState v-else-if="messages.length === 0" title="开始聊天" desc="发送第一条消息，和卖家聊聊商品吧" />
            <div
              v-for="m in messages"
              :key="m.id"
              class="rt-bubble"
              :class="m.senderId === activeConv.peerId ? 'is-theirs' : 'is-mine'"
            >
              <div class="rt-bubble__text">{{ m.content }}</div>
              <div class="rt-bubble__time">{{ formatTime(m.createdAt) }}</div>
            </div>
          </div>

          <footer class="rt-chat__input">
            <el-input
              v-model="draft"
              placeholder="输入消息，回车发送"
              :disabled="sending"
              @keyup.enter="send"
            />
            <el-button type="primary" :loading="sending" @click="send">发送</el-button>
          </footer>
        </template>

        <EmptyState v-else title="选择一个会话" desc="从左侧选择会话开始聊天" />
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import EmptyState from '@/components/EmptyState.vue'
import {
  listConversations,
  getHistory,
  sendMessage
} from '@/api/shop/message'

const route = useRoute()

const conversations = ref([])
const listLoading = ref(false)
const listError = ref(false)

const activeConv = ref(null)
const activeId = ref(null)
const messages = ref([])
const historyLoading = ref(false)
const draft = ref('')
const sending = ref(false)
const scrollEl = ref(null)

function formatTime(t) {
  if (!t) return ''
  const d = new Date(t)
  if (Number.isNaN(d.getTime())) return ''
  const pad = (n) => String(n).padStart(2, '0')
  const now = new Date()
  const sameDay = d.toDateString() === now.toDateString()
  return sameDay
    ? `${pad(d.getHours())}:${pad(d.getMinutes())}`
    : `${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}
function onImgError(e) {
  e.target.style.visibility = 'hidden'
}

async function loadConversations() {
  listLoading.value = true
  listError.value = false
  try {
    const res = await listConversations({ page: 1, size: 50 })
    const data = (res && res.data) || {}
    conversations.value = data.list || []
    // 若 URL 指定会话，自动打开
    const want = route.query.conv
    if (want) {
      const hit = conversations.value.find(c => String(c.id) === String(want))
      openConv(hit || { id: Number(want) })
    }
  } catch (e) {
    listError.value = true
  } finally {
    listLoading.value = false
  }
}

function openConv(c) {
  if (!c || c.id == null) return
  activeId.value = c.id
  activeConv.value = c
  loadHistory(c.id)
}

async function loadHistory(id) {
  historyLoading.value = true
  try {
    const res = await getHistory(id, { page: 1, size: 50 })
    const data = (res && res.data) || {}
    // 后端按时间倒序返回时，转成正序展示
    const list = (data.list || []).slice()
    list.sort((a, b) => new Date(a.createdAt) - new Date(b.createdAt))
    messages.value = list
    scrollBottom()
  } catch (e) {
    messages.value = []
  } finally {
    historyLoading.value = false
  }
}

async function send() {
  const content = draft.value.trim()
  if (!content || !activeConv.value) return
  sending.value = true
  try {
    const res = await sendMessage(activeConv.value.id, { content })
    const msg = (res && res.data) || {}
    messages.value.push(msg)
    draft.value = ''
    scrollBottom()
    // 轻量刷新会话列表的最后一条
    refreshConvPreview(activeConv.value.id, content)
  } catch (e) {
    // 拦截器已提示
  } finally {
    sending.value = false
  }
}

function refreshConvPreview(id, text) {
  const c = conversations.value.find(x => x.id === id)
  if (c) {
    c.lastMsg = text
    c.lastAt = new Date().toISOString()
  }
}

function scrollBottom() {
  nextTick(() => {
    if (scrollEl.value) scrollEl.value.scrollTop = scrollEl.value.scrollHeight
  })
}

watch(() => route.query.conv, (v) => {
  if (v && conversations.value.length) {
    const hit = conversations.value.find(c => String(c.id) === String(v))
    if (hit) openConv(hit)
  }
})

onMounted(loadConversations)
</script>

<style scoped lang="scss">
.rt-msg {
  padding-top: var(--rt-space-5);
  padding-bottom: var(--rt-space-7);
}

.rt-msg__panel {
  display: grid;
  grid-template-columns: 300px minmax(0, 1fr);
  height: calc(100vh - var(--rt-nav-height) - var(--rt-space-7) - var(--rt-space-5));
  min-height: 480px;
  background: var(--rt-bg-surface);
  border: 1px solid var(--rt-border);
  border-radius: var(--rt-radius-lg);
  overflow: hidden;
}

/* 会话列表 */
.rt-msg__list {
  display: flex;
  flex-direction: column;
  border-right: 1px solid var(--rt-border);
  min-height: 0;

  &-head {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    padding: var(--rt-space-4);
    border-bottom: 1px solid var(--rt-border);
  }
}

.rt-msg__title {
  margin: 0;
  font-family: var(--rt-font-family);
  font-size: var(--rt-font-size-lg);
  color: var(--rt-text-primary);
}

.rt-muted {
  font-size: var(--rt-font-size-xs);
  color: var(--rt-text-tertiary);
}

.rt-state {
  padding: var(--rt-space-7) var(--rt-space-4);
  text-align: center;
  font-size: var(--rt-font-size-sm);
  color: var(--rt-text-tertiary);
}

.rt-conv {
  list-style: none;
  margin: 0;
  padding: 0;
  overflow-y: auto;
  flex: 1;
  min-height: 0;

  &__item {
    display: flex;
    align-items: center;
    gap: var(--rt-space-3);
    padding: var(--rt-space-3) var(--rt-space-4);
    cursor: pointer;
    border-bottom: 1px solid var(--rt-border);

    &:hover {
      background: var(--rt-bg-surface-muted);
    }

    &.is-active {
      background: var(--rt-color-primary-bg);
    }
  }

  &__avatar {
    width: 44px;
    height: 44px;
    border-radius: var(--rt-radius-pill);
    object-fit: cover;
    background: var(--rt-bg-surface-muted);
  }

  &__body {
    flex: 1;
    min-width: 0;
  }

  &__name {
    font-size: var(--rt-font-size-md);
    font-weight: 500;
    color: var(--rt-text-primary);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__last {
    margin-top: 2px;
    font-size: var(--rt-font-size-xs);
    color: var(--rt-text-tertiary);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__badge {
    flex: 0 0 auto;
    min-width: 18px;
    height: 18px;
    padding: 0 5px;
    font-size: var(--rt-font-size-xs);
    line-height: 18px;
    text-align: center;
    color: var(--rt-text-inverse);
    background: var(--rt-color-danger);
    border-radius: var(--rt-radius-pill);
  }
}

/* 聊天区 */
.rt-msg__chat {
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.rt-chat__head {
  display: flex;
  align-items: center;
  gap: var(--rt-space-3);
  padding: var(--rt-space-3) var(--rt-space-4);
  border-bottom: 1px solid var(--rt-border);

  &__avatar {
    width: 40px;
    height: 40px;
    border-radius: var(--rt-radius-pill);
    object-fit: cover;
    background: var(--rt-bg-surface-muted);
  }

  &__name {
    font-size: var(--rt-font-size-md);
    font-weight: 600;
    color: var(--rt-text-primary);
  }

  &__credit {
    font-size: var(--rt-font-size-xs);
    color: var(--rt-color-success);
  }
}

.rt-chat__body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: var(--rt-space-4);
  display: flex;
  flex-direction: column;
  gap: var(--rt-space-3);
  background: var(--rt-bg-page);
}

.rt-bubble {
  display: flex;
  flex-direction: column;
  max-width: 72%;

  &__text {
    padding: var(--rt-space-2) var(--rt-space-3);
    font-size: var(--rt-font-size-md);
    line-height: var(--rt-line-height);
    border-radius: var(--rt-radius-md);
    word-break: break-word;
    white-space: pre-wrap;
  }

  &__time {
    margin-top: 2px;
    font-size: var(--rt-font-size-xs);
    color: var(--rt-text-tertiary);
  }

  &.is-mine {
    align-self: flex-end;
    align-items: flex-end;

    .rt-bubble__text {
      color: var(--rt-text-inverse);
      background: var(--rt-color-primary);
    }
  }

  &.is-theirs {
    align-self: flex-start;
    align-items: flex-start;

    .rt-bubble__text {
      color: var(--rt-text-primary);
      background: var(--rt-bg-surface);
      border: 1px solid var(--rt-border);
    }
  }
}

.rt-chat__input {
  display: flex;
  gap: var(--rt-space-2);
  padding: var(--rt-space-3) var(--rt-space-4);
  border-top: 1px solid var(--rt-border);
}

@media (max-width: 760px) {
  .rt-msg__panel {
    grid-template-columns: 1fr;
  }
  .rt-msg__list {
    display: none;
  }
}
</style>
