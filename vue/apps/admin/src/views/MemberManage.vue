<template>
  <div class="member-manage-page">
    <h2 class="page-title">会员管理</h2>

    <!-- ═══ 数据看板 ═══ -->
    <div class="dashboard-cards">
      <el-card class="dashboard-card">
        <div class="card-content">
          <div class="card-icon" style="background: #e3f2fd; color: #1976d2;">
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/>
            </svg>
          </div>
          <div class="card-info">
            <span class="card-value">{{ dashboard.totalMembers || 0 }}</span>
            <span class="card-label">总会员数</span>
          </div>
        </div>
      </el-card>
      <el-card class="dashboard-card">
        <div class="card-content">
          <div class="card-icon" style="background: #fff3e0; color: #f57c00;">
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M12 2L2 7l10 5 10-5-10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/>
            </svg>
          </div>
          <div class="card-info">
            <span class="card-value">{{ dashboard.paidMembers || 0 }}</span>
            <span class="card-label">付费会员</span>
          </div>
        </div>
      </el-card>
      <el-card class="dashboard-card">
        <div class="card-content">
          <div class="card-icon" style="background: #e8f5e9; color: #388e3c;">
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="12" cy="12" r="10"/><path d="M16 8l-8 8"/><path d="M8 8l8 8"/>
            </svg>
          </div>
          <div class="card-info">
            <span class="card-value">{{ dashboard.totalPoints || 0 }}</span>
            <span class="card-label">总积分</span>
          </div>
        </div>
      </el-card>
    </div>

    <!-- ═══ 等级配置管理 ═══ -->
    <el-card class="section-card">
      <template #header>
        <div class="card-header">
          <span>等级配置管理</span>
        </div>
      </template>
      <el-table :data="levels" style="width: 100%">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="levelCode" label="等级代码" width="120" />
        <el-table-column prop="levelName" label="等级名称" width="120" />
        <el-table-column prop="minPoints" label="积分门槛" width="120" />
        <el-table-column prop="pointMultiplier" label="积分倍率" width="100" />
        <el-table-column prop="discountRate" label="折扣率" width="100" />
        <el-table-column prop="icon" label="图标" width="80">
          <template #default="{ row }">
            <span style="font-size: 24px;">{{ row.icon }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150">
          <template #default="{ row }">
            <el-button size="small" @click="editLevel(row)">编辑</el-button>
            <el-button size="small" @click="editLevelBenefits(row)">权益</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- ═══ 权益配置管理 ═══ -->
    <el-card class="section-card">
      <template #header>
        <div class="card-header">
          <span>权益配置管理</span>
        </div>
      </template>
      <el-table :data="benefits" style="width: 100%">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="benefitCode" label="权益代码" width="150" />
        <el-table-column prop="benefitName" label="权益名称" width="150" />
        <el-table-column prop="benefitType" label="类型" width="120">
          <template #default="{ row }">
            <el-tag :type="getBenefitTypeTag(row.benefitType)">{{ getBenefitTypeLabel(row.benefitType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" />
        <el-table-column prop="icon" label="图标" width="80">
          <template #default="{ row }">
            <span style="font-size: 24px;">{{ row.icon }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button size="small" @click="editBenefit(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- ═══ 编辑等级弹窗 ═══ -->
    <el-dialog v-model="showLevelDialog" title="编辑等级配置" width="500px">
      <el-form :model="editingLevel" label-width="100px">
        <el-form-item label="等级名称">
          <el-input v-model="editingLevel.levelName" />
        </el-form-item>
        <el-form-item label="积分门槛">
          <el-input-number v-model="editingLevel.minPoints" :min="0" />
        </el-form-item>
        <el-form-item label="积分倍率">
          <el-input-number v-model="editingLevel.pointMultiplier" :min="0.1" :step="0.1" />
        </el-form-item>
        <el-form-item label="折扣率">
          <el-input-number v-model="editingLevel.discountRate" :min="0.1" :max="1" :step="0.05" />
        </el-form-item>
        <el-form-item label="图标">
          <el-input v-model="editingLevel.icon" />
        </el-form-item>
        <el-form-item label="颜色">
          <el-input v-model="editingLevel.color" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="editingLevel.description" type="textarea" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showLevelDialog = false">取消</el-button>
        <el-button type="primary" @click="saveLevel">保存</el-button>
      </template>
    </el-dialog>

    <!-- ═══ 编辑权益弹窗 ═══ -->
    <el-dialog v-model="showBenefitDialog" title="编辑权益配置" width="500px">
      <el-form :model="editingBenefit" label-width="100px">
        <el-form-item label="权益名称">
          <el-input v-model="editingBenefit.benefitName" />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="editingBenefit.benefitType">
            <el-option label="AI服务" value="AI_SERVICE" />
            <el-option label="内容特权" value="CONTENT" />
            <el-option label="优惠券" value="COUPON" />
            <el-option label="生活福利" value="LIFESTYLE" />
          </el-select>
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="editingBenefit.description" type="textarea" />
        </el-form-item>
        <el-form-item label="图标">
          <el-input v-model="editingBenefit.icon" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showBenefitDialog = false">取消</el-button>
        <el-button type="primary" @click="saveBenefit">保存</el-button>
      </template>
    </el-dialog>

    <!-- ═══ 等级权益配置弹窗 ═══ -->
    <el-dialog v-model="showLevelBenefitDialog" title="等级权益配置" width="700px">
      <div class="level-benefit-header">
        <h3>{{ editingLevelForBenefit?.levelName }} - 权益配置</h3>
      </div>
      <el-table :data="levelBenefitsList" style="width: 100%">
        <el-table-column prop="benefitName" label="权益名称" />
        <el-table-column prop="benefitType" label="类型" width="100">
          <template #default="{ row }">
            <el-tag :type="getBenefitTypeTag(row.benefitType)">{{ getBenefitTypeLabel(row.benefitType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="限制次数" width="150">
          <template #default="{ row }">
            <el-input-number v-model="row.benefitLimit" :min="-1" size="small" />
          </template>
        </el-table-column>
        <el-table-column label="权益值" width="150">
          <template #default="{ row }">
            <el-input v-model="row.benefitValue" size="small" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80">
          <template #default="{ row, $index }">
            <el-button size="small" type="danger" @click="removeLevelBenefit($index)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="add-benefit-btn">
        <el-button @click="addLevelBenefit">添加权益</el-button>
      </div>
      <template #footer>
        <el-button @click="showLevelBenefitDialog = false">取消</el-button>
        <el-button type="primary" @click="saveLevelBenefits">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { 
  getAdminLevels, updateAdminLevel, 
  getAdminBenefits, updateAdminBenefit,
  getLevelBenefits, updateLevelBenefits,
  getMemberDashboard 
} from '@tourist/api/member'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const dashboard = ref({})
const levels = ref([])
const benefits = ref([])

const showLevelDialog = ref(false)
const showBenefitDialog = ref(false)
const showLevelBenefitDialog = ref(false)

const editingLevel = ref({})
const editingBenefit = ref({})
const editingLevelForBenefit = ref(null)
const levelBenefitsList = ref([])

function getBenefitTypeTag(type) {
  const map = {
    'AI_SERVICE': 'primary',
    'CONTENT': 'success',
    'COUPON': 'warning',
    'LIFESTYLE': 'info'
  }
  return map[type] || ''
}

function getBenefitTypeLabel(type) {
  const map = {
    'AI_SERVICE': 'AI服务',
    'CONTENT': '内容特权',
    'COUPON': '优惠券',
    'LIFESTYLE': '生活福利'
  }
  return map[type] || type
}

async function loadDashboard() {
  try {
    const res = await getMemberDashboard()
    dashboard.value = res.data || {}
  } catch (e) {
    console.error('获取看板数据失败', e)
  }
}

async function loadLevels() {
  try {
    const res = await getAdminLevels()
    levels.value = res.data || []
  } catch (e) {
    console.error('获取等级列表失败', e)
  }
}

async function loadBenefits() {
  try {
    const res = await getAdminBenefits()
    benefits.value = res.data || []
  } catch (e) {
    console.error('获取权益列表失败', e)
  }
}

function editLevel(level) {
  editingLevel.value = { ...level }
  showLevelDialog.value = true
}

async function saveLevel() {
  try {
    await updateAdminLevel(editingLevel.value.id, editingLevel.value)
    ElMessage.success('保存成功')
    showLevelDialog.value = false
    loadLevels()
  } catch (e) {
    ElMessage.error('保存失败')
  }
}

function editBenefit(benefit) {
  editingBenefit.value = { ...benefit }
  showBenefitDialog.value = true
}

async function saveBenefit() {
  try {
    await updateAdminBenefit(editingBenefit.value.id, editingBenefit.value)
    ElMessage.success('保存成功')
    showBenefitDialog.value = false
    loadBenefits()
  } catch (e) {
    ElMessage.error('保存失败')
  }
}

async function editLevelBenefits(level) {
  editingLevelForBenefit.value = level
  try {
    const res = await getLevelBenefits(level.id)
    levelBenefitsList.value = res.data || []
    showLevelBenefitDialog.value = true
  } catch (e) {
    ElMessage.error('获取等级权益失败')
  }
}

function addLevelBenefit() {
  levelBenefitsList.value.push({
    benefitId: null,
    benefitName: '',
    benefitType: '',
    benefitLimit: -1,
    benefitValue: ''
  })
}

function removeLevelBenefit(index) {
  levelBenefitsList.value.splice(index, 1)
}

async function saveLevelBenefits() {
  try {
    const data = levelBenefitsList.value.map(b => ({
      benefitId: b.benefitId,
      benefitLimit: b.benefitLimit,
      benefitValue: b.benefitValue
    }))
    await updateLevelBenefits(editingLevelForBenefit.value.id, data)
    ElMessage.success('保存成功')
    showLevelBenefitDialog.value = false
  } catch (e) {
    ElMessage.error('保存失败')
  }
}

onMounted(async () => {
  loading.value = true
  try {
    await Promise.all([
      loadDashboard(),
      loadLevels(),
      loadBenefits()
    ])
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.member-manage-page {
  padding: 20px;
}

.page-title {
  font-family: 'DM Serif Display', serif;
  font-size: 28px;
  color: #1A1614;
  margin-bottom: 24px;
}

.dashboard-cards {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
  margin-bottom: 24px;
}

.dashboard-card .card-content {
  display: flex;
  align-items: center;
  gap: 16px;
}

.dashboard-card .card-icon {
  width: 56px;
  height: 56px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.dashboard-card .card-info {
  display: flex;
  flex-direction: column;
}

.dashboard-card .card-value {
  font-family: 'DM Serif Display', serif;
  font-size: 32px;
  font-weight: 700;
  color: #1A1614;
}

.dashboard-card .card-label {
  font-size: 14px;
  color: #8A8580;
}

.section-card {
  margin-bottom: 24px;
}

.card-header {
  font-family: 'DM Serif Display', serif;
  font-size: 18px;
  font-weight: 600;
}

.level-benefit-header {
  margin-bottom: 16px;
}

.level-benefit-header h3 {
  font-family: 'DM Serif Display', serif;
  font-size: 18px;
  color: #1A1614;
}

.add-benefit-btn {
  margin-top: 16px;
  text-align: center;
}

@media (max-width: 768px) {
  .dashboard-cards {
    grid-template-columns: 1fr;
  }
}
</style>
