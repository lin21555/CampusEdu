<template>
  <div>
    <PageHeader
      title="课程分类管理"
      subtitle="管理课程的两级分类（最多支持两级）"
    >
      <el-button type="primary" :icon="Plus" @click="onAdd(null)">新增一级分类</el-button>
    </PageHeader>

    <div class="category-card">
      <el-skeleton v-if="loading" :rows="5" animated />
      <el-tree
        v-else
        ref="treeRef"
        :data="treeData"
        node-key="id"
        :props="{ label: 'name', children: 'children' }"
        empty-text="暂无分类，点击右上角新增"
        class="category-tree"
        :render-after-expand="false"
      >
        <template #default="{ node, data }">
          <div class="category-node">
            <div class="category-node-left">
              <el-icon class="category-node-icon"><Folder v-if="data.parentId === 0" /><FolderOpened v-else /></el-icon>
              <span class="category-node-name" :class="{ 'is-disabled': data.status === 0 }">{{ data.name }}</span>
              <el-tag v-if="data.status === 0" size="small" type="info" effect="plain" round>已禁用</el-tag>
            </div>
            <div class="category-node-actions">
              <el-button
                v-if="data.parentId === 0"
                size="small"
                text
                :icon="Plus"
                @click.stop="onAdd(data)"
              >新增子类</el-button>
              <el-button
                size="small"
                text
                :icon="Edit"
                @click.stop="onEdit(data)"
              >编辑</el-button>
              <el-button
                size="small"
                text
                :icon="data.status === 0 ? CircleCheck : CircleClose"
                @click.stop="onToggle(data)"
              >{{ data.status === 0 ? '启用' : '禁用' }}</el-button>
              <el-button
                size="small"
                text
                type="danger"
                :icon="Delete"
                @click.stop="onDelete(data)"
              >删除</el-button>
            </div>
          </div>
        </template>
      </el-tree>
    </div>

    <!-- 新增 / 编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogMode === 'add' ? '新增分类' : '编辑分类'"
      width="420px"
      @closed="onDialogClosed"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="父分类">
          <el-input :value="parentName" disabled />
        </el-form-item>
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入分类名" maxlength="20" show-word-limit />
        </el-form-item>
        <el-form-item label="排序" prop="sort">
          <el-input-number v-model="form.sort" :min="0" :max="999" />
          <span class="form-hint">数字越小越靠前</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="onSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Edit, Delete, Folder, FolderOpened, CircleCheck, CircleClose } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import { categoryApi } from '@/api/course'

const treeRef = ref(null)
const treeData = ref([])
const loading = ref(false)

const dialogVisible = ref(false)
const dialogMode = ref('add') // 'add' | 'edit'
const submitting = ref(false)
const parentName = ref('一级分类')
const parentId = ref(0)
const formRef = ref(null)
const form = reactive({ id: null, name: '', sort: 0 })
const rules = {
  name: [{ required: true, message: '请输入分类名', trigger: 'blur' }]
}

async function loadTree() {
  loading.value = true
  try {
    treeData.value = await categoryApi.tree()
  } finally {
    loading.value = false
  }
}

function onAdd(parent) {
  dialogMode.value = 'add'
  if (parent) {
    parentId.value = parent.id
    parentName.value = parent.name
  } else {
    parentId.value = 0
    parentName.value = '一级分类'
  }
  form.id = null
  form.name = ''
  form.sort = 0
  dialogVisible.value = true
}

function onEdit(node) {
  dialogMode.value = 'edit'
  parentId.value = node.parentId
  parentName.value = node.parentId === 0 ? '一级分类' : '子分类'
  form.id = node.id
  form.name = node.name
  form.sort = node.sort || 0
  dialogVisible.value = true
}

async function onToggle(node) {
  const newStatus = node.status === 0 ? 1 : 0
  try {
    await ElMessageBox.confirm(
      `确定要${newStatus === 1 ? '启用' : '禁用'}「${node.name}」吗？`,
      '提示',
      { type: 'warning' }
    )
  } catch (e) { return }
  await categoryApi.toggleStatus(node.id, newStatus)
  ElMessage.success(newStatus === 1 ? '已启用' : '已禁用')
  loadTree()
}

async function onDelete(node) {
  try {
    await ElMessageBox.confirm(
      `确定要删除「${node.name}」吗？${node.parentId === 0 ? '（一级分类有子分类时会失败）' : ''}`,
      '提示',
      { type: 'warning' }
    )
  } catch (e) { return }
  try {
    await categoryApi.remove(node.id)
    ElMessage.success('删除成功')
    loadTree()
  } catch (e) {
    // 错误已由 request 拦截器弹
  }
}

async function onSubmit() {
  await formRef.value.validate()
  submitting.value = true
  try {
    if (dialogMode.value === 'add') {
      await categoryApi.add({
        parentId: parentId.value,
        name: form.name,
        sort: form.sort
      })
      ElMessage.success('新增成功')
    } else {
      await categoryApi.update({
        id: form.id,
        name: form.name,
        sort: form.sort
      })
      ElMessage.success('更新成功')
    }
    dialogVisible.value = false
    loadTree()
  } catch (e) {
    // 错误已弹
  } finally {
    submitting.value = false
  }
}

function onDialogClosed() {
  formRef.value?.resetFields()
}

onMounted(loadTree)
</script>

<style lang="scss" scoped>
.category-card {
  background: $color-bg-card;
  border: 1px solid $color-border-base;
  border-radius: $radius-base;
  padding: $space-2;
  min-height: 400px;
}

.category-tree :deep(.el-tree-node__content) {
  height: 36px;
}

.category-node {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-right: $space-4;
  font-size: $font-size-base;
}

.category-node-left {
  display: flex;
  align-items: center;
  gap: $space-2;
}

.category-node-icon {
  color: $color-text-secondary;
  font-size: $font-size-lg;
}

.category-node-name {
  color: $color-text-primary;
  &.is-disabled {
    color: $color-text-placeholder;
  }
}

.category-node-actions {
  display: flex;
  align-items: center;
  gap: $space-1;
  opacity: 0;
  transition: opacity $duration-base $ease-out;
}

.category-tree :deep(.el-tree-node__content:hover) .category-node-actions {
  opacity: 1;
}

.form-hint {
  margin-left: $space-2;
  color: $color-text-secondary;
  font-size: $font-size-xs;
}
</style>
