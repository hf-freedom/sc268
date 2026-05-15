<template>
  <div class="app">
    <el-container>
      <el-header>
        <h1>餐厅排队叫号系统</h1>
        <el-tag :type="isPeakHour ? 'danger' : 'success'">
          {{ isPeakHour ? '高峰期' : '平峰期' }}
        </el-tag>
      </el-header>
      
      <el-main>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-card class="take-number-card">
              <template #header>
                <span>顾客取号</span>
              </template>
              <el-form :model="takeNumberForm" label-width="80px">
                <el-form-item label="姓名">
                  <el-input v-model="takeNumberForm.name" />
                </el-form-item>
                <el-form-item label="手机号">
                  <el-input v-model="takeNumberForm.phone" />
                </el-form-item>
                <el-form-item label="人数">
                  <el-input-number v-model="takeNumberForm.peopleCount" :min="1" :max="20" />
                </el-form-item>
                <el-form-item label="预约">
                  <el-switch v-model="takeNumberForm.isReservation" />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" @click="takeNumber" :loading="takingNumber">
                    取号
                  </el-button>
                </el-form-item>
              </el-form>
            </el-card>

            <el-card class="delayed-queue-card" style="margin-top: 20px;">
              <template #header>
                <div class="card-header">
                  <span>过号延迟队列</span>
                  <el-tag size="small" type="info">需延迟{{ minDelayMinutes }}分钟才能恢复</el-tag>
                </div>
              </template>
              <el-table :data="delayedQueue" border size="small">
                <el-table-column prop="queueNumber" label="号数" width="80" />
                <el-table-column prop="name" label="姓名" width="100" />
                <el-table-column prop="peopleCount" label="人数" width="80" />
                <el-table-column label="原位置" width="80" align="center">
                  <template #default="{ row }">
                    <el-tag v-if="row.originalPosition" size="small" type="warning">#{{ row.originalPosition }}</el-tag>
                    <span v-else>-</span>
                  </template>
                </el-table-column>
                <el-table-column label="已延迟" width="90" align="center">
                  <template #default="{ row }">
                    <span :class="{ 'text-warning': !canRestore(row.delayedTime) }">
                      {{ getElapsedMinutes(row.delayedTime) }}分钟
                    </span>
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="120">
                  <template #default="{ row }">
                    <el-tooltip v-if="!canRestore(row.delayedTime)" :content="`还需等待${getRemainingMinutes(row.delayedTime)}分钟`" placement="top">
                      <el-button size="small" type="primary" disabled>
                        恢复排队
                      </el-button>
                    </el-tooltip>
                    <el-tooltip v-else content="恢复后将排在队列末尾" placement="top">
                      <el-button size="small" type="primary" @click="restoreCustomer(row.id)">
                        恢复排队
                      </el-button>
                    </el-tooltip>
                  </template>
                </el-table-column>
              </el-table>
            </el-card>
          </el-col>

          <el-col :span="16">
            <el-card class="tables-card">
              <template #header>
                <div class="card-header">
                  <span>桌台状态</span>
                  <div>
                    <el-button size="small" type="warning" @click="openMergeDialog">
                      合并桌台
                    </el-button>
                    <el-button size="small" @click="loadStatus" style="margin-left: 8px;">
                      刷新
                    </el-button>
                  </div>
                </div>
              </template>
              <div class="tables-grid">
                <div
                  v-for="table in tables"
                  :key="table.id"
                  class="table-item"
                  :class="{
                    available: table.available,
                    occupied: !table.available,
                    overtime: table.overtimeWarning,
                    warning: !table.available && getRemainingMinutes(table) <= 15 && !table.overtimeWarning,
                    merged: table.merged
                  }"
                >
                  <div class="table-name">{{ table.name }}</div>
                  <div class="table-type">{{ table.tableType.desc }}</div>
                  <div class="table-capacity">容量: {{ table.capacity }}人</div>
                  <div class="table-status">
                    <span v-if="table.merged && !table.name.startsWith('合并桌')">已合并</span>
                    <span v-else>{{ table.available ? '空闲' : '用餐中' }}</span>
                  </div>
                  <div v-if="!table.available && table.seatedTime" class="dining-time">
                    <span :class="getTimeClass(table)">
                      {{ formatDiningTime(table) }}
                    </span>
                  </div>
                  <div v-if="table.overtimeWarning" class="overtime-badge">已超时!</div>
                  <div v-if="!table.available && !table.overtimeWarning && getRemainingMinutes(table) <= 15 && table.seatedTime" class="warning-badge">
                    还剩 {{ getRemainingMinutes(table) }} 分钟
                  </div>
                  <div class="table-actions">
                    <el-button v-if="!table.available" size="small" type="success" @click="finishDining(table.id)">
                      结账
                    </el-button>
                    <el-button v-if="table.merged && table.available && table.name.startsWith('合并桌')" size="small" type="danger" @click="splitTable(table.id)">
                      拆分
                    </el-button>
                  </div>
                </div>
              </div>
            </el-card>

            <el-tabs v-model="activeQueueTab" style="margin-top: 20px;">
              <el-tab-pane
                v-for="type in tableTypes"
                :key="type"
                :label="tableTypeLabels[type] + ' (' + (queues[type]?.length || 0) + ')'"
                :name="type"
              >
                <el-card>
                  <template #header>
                    <div class="card-header">
                      <span>{{ tableTypeLabels[type] }}队列</span>
                      <el-button 
                        size="small" 
                        type="primary" 
                        @click="callNext(type)"
                        :disabled="!hasWaitingCustomer(queues[type])"
                      >
                        叫下一位
                      </el-button>
                    </div>
                  </template>
                  <el-table :data="queues[type] || []" border>
                    <el-table-column prop="queueNumber" label="号数" width="100" />
                    <el-table-column prop="name" label="姓名" width="120" />
                    <el-table-column prop="peopleCount" label="人数" width="80" />
                    <el-table-column label="预约" width="80">
                      <template #default="{ row }">
                        <el-tag v-if="row.isReservation" type="warning" size="small">预约</el-tag>
                      </template>
                    </el-table-column>
                    <el-table-column label="状态" width="100">
                      <template #default="{ row }">
                        <el-tag :type="row.status === 'CALLED' ? 'primary' : 'info'" size="small">
                          {{ row.status === 'CALLED' ? '已叫号' : '等待中' }}
                        </el-tag>
                      </template>
                    </el-table-column>
                    <el-table-column label="操作">
                      <template #default="{ row }">
                        <el-button size="small" type="success" @click="seatedCustomer(row)">
                          {{ row.status === 'CALLED' ? '确认入座' : '入座' }}
                        </el-button>
                        <el-button v-if="row.status !== 'CALLED'" size="small" type="warning" @click="skipCustomer(row.id)">
                          过号
                        </el-button>
                        <el-button v-if="row.status === 'CALLED'" size="small" type="info" @click="skipCustomer(row.id)">
                          顾客未到
                        </el-button>
                      </template>
                    </el-table-column>
                  </el-table>
                </el-card>
              </el-tab-pane>
            </el-tabs>
          </el-col>
        </el-row>
      </el-main>
    </el-container>

    <el-dialog v-model="showSeatDialog" title="顾客入座" width="400px">
      <el-form label-width="80px">
        <el-form-item label="选择桌台">
          <el-select v-model="selectedTableId" placeholder="请选择桌台">
            <el-option
              v-for="table in availableTables"
              :key="table.id"
              :label="table.name + ' (' + table.tableType.desc + ')'"
              :value="table.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showSeatDialog = false">取消</el-button>
        <el-button type="primary" @click="confirmSeated">确认入座</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showMergeDialog" title="合并桌台" width="500px">
      <div style="margin-bottom: 16px;">
        <el-tag type="info">请选择2张或以上空闲且未被合并的桌台进行合并</el-tag>
      </div>
      <div class="merge-table-grid">
        <div
          v-for="table in tables.filter(t => t.available && !t.merged)"
          :key="table.id"
          class="merge-table-item"
          :class="{ selected: selectedMergeTableIds.includes(table.id) }"
          @click="toggleMergeTable(table.id)"
        >
          <div class="merge-table-name">{{ table.name }}</div>
          <div class="merge-table-capacity">{{ table.capacity }}人</div>
          <el-checkbox :model-value="selectedMergeTableIds.includes(table.id)" />
        </div>
      </div>
      <div v-if="selectedMergeTableIds.length > 0" style="margin-top: 16px; padding: 12px; background: #f0f9eb; border-radius: 4px;">
        <strong>合并后总容量: {{ calculateTotalCapacity() }}人</strong>
      </div>
      <template #footer>
        <el-button @click="showMergeDialog = false; selectedMergeTableIds = []">取消</el-button>
        <el-button type="primary" @click="confirmMerge" :disabled="selectedMergeTableIds.length < 2">
          确认合并
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import axios from 'axios'

const takeNumberForm = ref({
  name: '',
  phone: '',
  peopleCount: 2,
  isReservation: false
})
const takingNumber = ref(false)

const tables = ref([])
const queues = ref({})
const delayedQueue = ref([])
const isPeakHour = ref(false)
const activeQueueTab = ref('SMALL')
const minDelayMinutes = ref(5)
const currentTime = ref(new Date())

const tableTypes = ['SMALL', 'MEDIUM', 'LARGE', 'EXTRA_LARGE']
const tableTypeLabels = {
  SMALL: '小桌',
  MEDIUM: '中桌',
  LARGE: '大桌',
  EXTRA_LARGE: '特大桌'
}

const showSeatDialog = ref(false)
const selectedTableId = ref('')
const selectedCustomer = ref(null)
const showMergeDialog = ref(false)
const selectedMergeTableIds = ref([])

const availableTables = ref([])

onMounted(() => {
  loadStatus()
  setInterval(loadStatus, 10000)
  setInterval(() => currentTime.value = new Date(), 1000)
})

async function loadStatus() {
  try {
    const res = await axios.get('/api/status')
    if (res.data.code === 200) {
      tables.value = res.data.data.tables
      queues.value = res.data.data.queues
      delayedQueue.value = res.data.data.delayedQueue
      isPeakHour.value = res.data.data.isPeakHour
      minDelayMinutes.value = res.data.data.minDelayMinutes || 5
    }
  } catch (e) {
    console.error(e)
  }
}

function getElapsedMinutes(delayedTime) {
  if (!delayedTime) return 0
  const diff = currentTime.value - new Date(delayedTime)
  return Math.floor(diff / 60000)
}

function getRemainingMinutes(delayedTime) {
  const elapsed = getElapsedMinutes(delayedTime)
  return Math.max(0, minDelayMinutes.value - elapsed)
}

function canRestore(delayedTime) {
  return getElapsedMinutes(delayedTime) >= minDelayMinutes.value
}

function getDiningMinutes(table) {
  if (!table.seatedTime) return 0
  const diff = currentTime.value - new Date(table.seatedTime)
  return Math.floor(diff / 60000)
}

function getRemainingMinutes(table) {
  if (!table.seatedTime) return table.estimatedDiningMinutes || 60
  const elapsed = getDiningMinutes(table)
  const estimated = table.estimatedDiningMinutes || 60
  return Math.max(0, estimated - elapsed)
}

function formatDiningTime(table) {
  const minutes = getDiningMinutes(table)
  const hours = Math.floor(minutes / 60)
  const mins = minutes % 60
  if (hours > 0) {
    return `${hours}小时${mins}分`
  }
  return `${mins}分钟`
}

function getTimeClass(table) {
  const remaining = getRemainingMinutes(table)
  if (remaining <= 0) return 'time-overtime'
  if (remaining <= 15) return 'time-warning'
  return 'time-normal'
}

async function takeNumber() {
  if (!takeNumberForm.value.name || !takeNumberForm.value.phone) {
    ElMessage.warning('请填写姓名和手机号')
    return
  }

  takingNumber.value = true
  try {
    const res = await axios.post('/api/take-number', takeNumberForm.value)
    if (res.data.code === 200) {
      ElMessage.success('取号成功! 您的号码: ' + res.data.data.queueNumber)
      takeNumberForm.value.name = ''
      takeNumberForm.value.phone = ''
      takeNumberForm.value.peopleCount = 2
      takeNumberForm.value.isReservation = false
      loadStatus()
    } else {
      ElMessage.error(res.data.message)
    }
  } catch (e) {
    ElMessage.error('取号失败: ' + e.message)
  } finally {
    takingNumber.value = false
  }
}

async function callNext(tableType) {
  try {
    const res = await axios.post(`/api/call-next/${tableType}`)
    if (res.data.code === 200 && res.data.data) {
      ElMessage.success('请 ' + res.data.data.queueNumber + ' 号顾客到前台就座!')
      loadStatus()
    } else {
      ElMessage.info('当前队列没有等待的顾客')
    }
  } catch (e) {
    ElMessage.error('叫号失败')
  }
}

function hasWaitingCustomer(queue) {
  if (!queue || queue.length === 0) return false
  return queue.some(c => c.status === 'WAITING')
}

function seatedCustomer(customer) {
  selectedCustomer.value = customer
  availableTables.value = tables.value.filter(t => t.available && t.tableType === customer.tableType)
  if (availableTables.value.length === 0) {
    ElMessage.warning('没有可用的桌台')
    return
  }
  selectedTableId.value = availableTables.value[0].id
  showSeatDialog.value = true
}

async function confirmSeated() {
  if (!selectedTableId.value) {
    ElMessage.warning('请选择桌台')
    return
  }

  try {
    await axios.post('/api/seated', {
      customerId: selectedCustomer.value.id,
      tableId: selectedTableId.value
    })
    ElMessage.success('顾客入座成功!')
    showSeatDialog.value = false
    loadStatus()
  } catch (e) {
    ElMessage.error('入座失败')
  }
}

async function skipCustomer(customerId) {
  try {
    await axios.post(`/api/skipped/${customerId}`)
    ElMessage.success('已标记过号, 顾客进入延迟队列')
    loadStatus()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

async function restoreCustomer(customerId) {
  try {
    await axios.post(`/api/restore/${customerId}`)
    ElMessage.success('已恢复排队，将排在当前队列末尾')
    loadStatus()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

async function finishDining(tableId) {
  try {
    await axios.post(`/api/finish/${tableId}`)
    ElMessage.success('顾客结账完成, 桌台已释放')
    loadStatus()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

function openMergeDialog() {
  selectedMergeTableIds.value = []
  showMergeDialog.value = true
}

function toggleMergeTable(tableId) {
  const index = selectedMergeTableIds.value.indexOf(tableId)
  if (index > -1) {
    selectedMergeTableIds.value.splice(index, 1)
  } else {
    selectedMergeTableIds.value.push(tableId)
  }
}

function calculateTotalCapacity() {
  return selectedMergeTableIds.value.reduce((total, tableId) => {
    const table = tables.value.find(t => t.id === tableId)
    return total + (table ? table.capacity : 0)
  }, 0)
}

async function confirmMerge() {
  if (selectedMergeTableIds.value.length < 2) {
    ElMessage.warning('请至少选择2张桌台进行合并')
    return
  }

  try {
    const res = await axios.post('/api/tables/merge', selectedMergeTableIds.value)
    if (res.data.code === 200) {
      ElMessage.success('桌台合并成功！')
      showMergeDialog.value = false
      selectedMergeTableIds.value = []
      loadStatus()
    } else {
      ElMessage.error(res.data.message)
    }
  } catch (e) {
    ElMessage.error('合并失败: ' + e.message)
  }
}

async function splitTable(tableId) {
  try {
    const res = await axios.post(`/api/tables/split/${tableId}`)
    if (res.data.code === 200) {
      ElMessage.success('桌台拆分成功！')
      loadStatus()
    } else {
      ElMessage.error(res.data.message)
    }
  } catch (e) {
    ElMessage.error('拆分失败: ' + e.message)
  }
}
</script>

<style scoped>
.app {
  min-height: 100vh;
  background: #f5f7fa;
}

.el-header {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 40px;
}

.el-header h1 {
  font-size: 24px;
  margin: 0;
}

.el-main {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.tables-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(120px, 1fr));
  gap: 15px;
}

.table-item {
  border: 2px solid #e4e7ed;
  border-radius: 8px;
  padding: 15px;
  text-align: center;
  transition: all 0.3s;
}

.table-item.available {
  border-color: #67c23a;
  background: #f0f9eb;
}

.table-item.occupied {
  border-color: #e6a23c;
  background: #fdf6ec;
}

.table-item.overtime {
  border-color: #f56c6c;
  background: #fef0f0;
  animation: pulse 1s infinite;
}

@keyframes pulse {
  0%, 100% { box-shadow: 0 0 0 0 rgba(245, 108, 108, 0.4); }
  50% { box-shadow: 0 0 0 10px rgba(245, 108, 108, 0); }
}

.table-name {
  font-size: 18px;
  font-weight: bold;
  margin-bottom: 5px;
}

.table-type {
  font-size: 12px;
  color: #909399;
  margin-bottom: 5px;
}

.table-capacity {
  font-size: 12px;
  margin-bottom: 5px;
}

.table-status {
  font-size: 14px;
  font-weight: bold;
  margin-bottom: 10px;
}

.available .table-status { color: #67c23a; }
.occupied .table-status { color: #e6a23c; }

.overtime-badge {
  background: #f56c6c;
  color: white;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 12px;
  font-weight: bold;
  display: inline-block;
  margin-bottom: 10px;
}

.table-actions {
  margin-top: 10px;
}

.take-number-card,
.delayed-queue-card,
.tables-card {
  height: 100%;
}

.text-warning {
  color: #e6a23c;
  font-weight: bold;
}

.table-item.merged {
  border-color: #909399;
  background: #f4f4f5;
}

.table-item.warning {
  border-color: #e6a23c;
  background: #fdf6ec;
}

.merged .table-status {
  color: #909399;
}

.dining-time {
  font-size: 13px;
  margin-bottom: 8px;
  padding: 4px 8px;
  border-radius: 4px;
  display: inline-block;
}

.time-normal {
  color: #909399;
}

.time-warning {
  color: #e6a23c;
  font-weight: bold;
}

.time-overtime {
  color: #f56c6c;
  font-weight: bold;
}

.warning-badge {
  background: #e6a23c;
  color: white;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 12px;
  font-weight: bold;
  display: inline-block;
  margin-bottom: 10px;
}

.merge-table-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(100px, 1fr));
  gap: 12px;
}

.merge-table-item {
  border: 2px solid #e4e7ed;
  border-radius: 8px;
  padding: 12px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s;
}

.merge-table-item:hover {
  border-color: #409eff;
}

.merge-table-item.selected {
  border-color: #409eff;
  background: #ecf5ff;
}

.merge-table-name {
  font-size: 16px;
  font-weight: bold;
  margin-bottom: 4px;
}

.merge-table-capacity {
  font-size: 12px;
  color: #606266;
  margin-bottom: 8px;
}
</style>
