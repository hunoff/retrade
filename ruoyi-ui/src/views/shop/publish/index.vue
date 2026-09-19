<template>
  <div class="rt-container">
    <section class="rt-card">
      <h1 class="rt-card__title">发布商品</h1>
      <p class="rt-card__sub">填写商品信息，发布后进入平台审核 / 上架流程</p>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="rt-form">
        <el-form-item label="商品标题" prop="title">
          <el-input
            v-model="form.title"
            maxlength="100"
            show-word-limit
            placeholder="一句话说清卖的是什么"
          />
        </el-form-item>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="商品类目" prop="categoryValue">
              <el-cascader
                v-model="form.categoryValue"
                :options="categoryOptions"
                :props="cascaderProps"
                placeholder="请选择二级类目"
                clearable
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="成色" prop="conditionLevel">
              <el-radio-group v-model="form.conditionLevel">
                <el-radio-button
                  v-for="opt in conditionOptions"
                  :key="opt.value"
                  :label="opt.value"
                >{{ opt.label }}</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="售价（元）" prop="price">
              <el-input-number
                v-model="form.price"
                :min="0.01"
                :precision="2"
                :step="1"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="原价（元，选填）" prop="originalPrice">
              <el-input-number
                v-model="form.originalPrice"
                :min="0"
                :precision="2"
                :step="1"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="库存" prop="stock">
          <el-input-number v-model="form.stock" :min="1" :max="9999" :step="1" />
          <span class="rt-form__hint">二手多为 1 件</span>
        </el-form-item>

        <el-form-item label="商品详情" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="5"
            maxlength="2000"
            show-word-limit
            placeholder="描述品牌、型号、入手渠道、瑕疵等"
          />
        </el-form-item>

        <el-form-item label="商品图片（最多 9 张，单张 ≤5MB）">
          <el-upload
            v-model:file-list="imageFileList"
            list-type="picture-card"
            :auto-upload="false"
            :limit="9"
            accept="image/*"
            :on-exceed="onExceed"
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="onSubmit">发布商品</el-button>
          <el-button @click="router.push('/')">取消</el-button>
        </el-form-item>
      </el-form>
    </section>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { listCategories, publishProduct, uploadProductImages } from '@/api/shop/product'
import useC2cUserStore from '@/store/modules/c2cUser'

const router = useRouter()
const c2cUser = useC2cUserStore()

const formRef = ref()
const submitting = ref(false)

const conditionOptions = [
  { value: 1, label: '全新' },
  { value: 2, label: '几乎全新' },
  { value: 3, label: '轻微使用' },
  { value: 4, label: '明显痕迹' },
  { value: 5, label: '老旧可用' }
]

const cascaderProps = {
  expandTrigger: 'hover',
  emitPath: true,
  value: 'id',
  label: 'name',
  children: 'children'
}

const form = reactive({
  title: '',
  categoryValue: [],
  conditionLevel: 3,
  price: 0.01,
  originalPrice: null,
  description: '',
  stock: 1
})

const categoryOptions = ref([])
const imageFileList = ref([])

const rules = {
  title: [{ required: true, message: '请填写商品标题', trigger: 'blur' }],
  categoryValue: [
    { type: 'array', required: true, message: '请选择商品类目', trigger: 'change' }
  ],
  conditionLevel: [{ required: true, message: '请选择成色', trigger: 'change' }],
  price: [{ required: true, message: '请填写售价', trigger: 'blur' }]
}

onMounted(async () => {
  try {
    const res = await listCategories()
    const tree = (res && res.data) || []
    categoryOptions.value = tree.map(toOption)
  } catch (e) {
    // 类目加载失败不阻塞发布，仅提示
    ElMessage.warning('类目加载失败，仍可继续发布')
  }
})

function toOption(node) {
  return {
    id: node.id,
    name: node.name,
    children: (node.children || []).map(toOption)
  }
}

function onExceed() {
  ElMessage.warning('最多上传 9 张图片')
}

async function onSubmit() {
  if (!c2cUser.token) {
    ElMessage.warning('请先登录')
    router.replace({ path: '/auth', query: { redirect: '/publish' } })
    return
  }
  await formRef.value.validate(async valid => {
    if (!valid) return
    if (!form.categoryValue || form.categoryValue.length === 0) {
      ElMessage.warning('请选择商品类目')
      return
    }
    submitting.value = true
    try {
      const categoryId = form.categoryValue[form.categoryValue.length - 1]
      const payload = {
        title: form.title.trim(),
        categoryId,
        conditionLevel: form.conditionLevel,
        price: form.price,
        description: form.description || null,
        stock: form.stock
      }
      if (form.originalPrice && form.originalPrice > 0) {
        payload.originalPrice = form.originalPrice
      }
      const res = await publishProduct(payload)
      const result = res.data || {}
      const productId = result.id
      const files = imageFileList.value.filter(f => f.raw).map(f => f.raw)
      if (productId && files.length > 0) {
        await uploadProductImages(productId, files)
      }
      ElMessage.success(result.message || '发布成功')
      router.push('/')
    } catch (e) {
      // 错误已由拦截器提示
    } finally {
      submitting.value = false
    }
  })
}
</script>

<style scoped lang="scss">
.rt-card {
  padding: var(--rt-space-5);
  background: var(--rt-bg-surface);
  border: 1px solid var(--rt-border);
  border-radius: var(--rt-radius-lg);

  &__title {
    margin: 0;
    font-family: var(--rt-font-family);
    font-size: var(--rt-font-size-lg);
    color: var(--rt-text-primary);
  }

  &__sub {
    margin: var(--rt-space-2) 0 var(--rt-space-5);
    font-size: var(--rt-font-size-sm);
    color: var(--rt-text-secondary);
  }
}

.rt-form {
  :deep(.el-radio-button__inner) {
    border-radius: var(--rt-radius-sm);
  }

  &__hint {
    margin-left: var(--rt-space-3);
    font-size: var(--rt-font-size-xs);
    color: var(--rt-text-tertiary);
  }
}
</style>
