<template>
  <el-card>
    <template #header>
      <div class="page-header">
        <span>出库批次策略配置</span>
      </div>
    </template>

    <div style="margin-bottom:16px">
      <div style="margin-bottom:8px">当前生效:
        <el-tag :type="modeTag(currentMode)" size="large">{{ modeText(currentMode) }}</el-tag>
      </div>
      <div style="color:#999;font-size:13px;margin-bottom:12px">{{ modeDesc[currentMode] }}</div>
      <el-radio-group v-model="pendingMode" style="margin-right:12px">
        <el-radio-button value="strict">严格 FIFO</el-radio-button>
        <el-radio-button value="loose">宽松模式</el-radio-button>
        <el-radio-button value="fefo">FEFO 效期优先</el-radio-button>
      </el-radio-group>
      <el-button type="primary" :disabled="pendingMode === currentMode" @click="applyMode">应用</el-button>
    </div>

    <el-divider />

    <div style="font-weight:bold;margin-bottom:8px">配置历史</div>
    <el-table :data="configs" border stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="mode" label="模式" width="160">
        <template #default="{row}">
          <el-tag :type="modeTag(row.mode)">{{ modeText(row.mode) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="active" label="是否生效" width="100">
        <template #default="{row}">
          <el-tag :type="row.active==='Y'?'success':'info'">{{ row.active==='Y'?'是':'否' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170" />
    </el-table>
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getFifoConfig, listFifoConfigs, switchFifoMode } from '@/api/fifo'

const loading = ref(false)
const currentMode = ref('loose')
const pendingMode = ref('loose')
const configs = ref([])

const modeText = m => ({ strict: '严格 FIFO', loose: '宽松模式', fefo: 'FEFO 效期优先' }[m] || m)
const modeTag = m => ({ strict: 'danger', loose: 'success', fefo: 'warning' }[m] || 'info')
const modeDesc = {
  strict: '严格模式：按批次号升序扣减，先入库的批次必须先出，满足批次追溯合规要求',
  loose: '宽松模式：优先扣减可用量大的批次，减少拣货次数与动线，同量再按批次先后',
  fefo: 'FEFO：按效期升序扣减，先到期的先出，无效期的批次排最后'
}

const loadData = async () => {
  loading.value = true
  try {
    const [cfgRes, listRes] = await Promise.all([getFifoConfig(), listFifoConfigs()])
    currentMode.value = cfgRes.data?.mode || 'loose'
    pendingMode.value = currentMode.value
    configs.value = listRes.data || []
  } finally {
    loading.value = false
  }
}

const applyMode = async () => {
  await switchFifoMode(pendingMode.value)
  ElMessage.success(`已切换为${modeText(pendingMode.value)}`)
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.page-header { display:flex; align-items:center; justify-content:space-between; }
</style>
