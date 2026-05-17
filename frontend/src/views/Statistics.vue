<template>
  <div>
    <h2 style="margin-bottom: 20px;">统计报表</h2>
    <el-row :gutter="20">
      <el-col :span="6">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>使用率</span>
            </div>
          </template>
          <div style="text-align: center; font-size: 32px; color: #409EFF;">
            {{ statistics.usageRate || 0 }}%
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>取消率</span>
            </div>
          </template>
          <div style="text-align: center; font-size: 32px; color: #E6A23C;">
            {{ statistics.cancellationRate || 0 }}%
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>总预约数</span>
            </div>
          </template>
          <div style="text-align: center; font-size: 32px; color: #67C23A;">
            {{ statistics.totalBookings || 0 }}
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>冲突调整次数</span>
            </div>
          </template>
          <div style="text-align: center; font-size: 32px; color: #F56C6C;">
            {{ statistics.conflictAdjustments || 0 }}
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card style="margin-top: 20px;">
      <template #header>
        <span>详细统计</span>
      </template>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="已取消会议">
          {{ statistics.cancelledBookings || 0 }}
        </el-descriptions-item>
        <el-descriptions-item label="总使用时长(分钟)">
          {{ statistics.totalUsageMinutes || 0 }}
        </el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card style="margin-top: 20px;">
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center;">
          <span>
            <i class="el-icon-alarm-clock" style="margin-right: 8px;"></i>
            系统提醒
            <el-badge :value="reminders.length" type="danger" style="margin-left: 10px;" v-if="reminders.length > 0"/>
          </span>
          <div>
            <el-button size="small" @click="refreshReminders">
              <i class="el-icon-refresh"></i> 刷新
            </el-button>
            <el-button size="small" type="danger" @click="clearReminders">清除全部</el-button>
          </div>
        </div>
      </template>

      <el-alert
        v-for="(reminder, index) in overtimeReminders"
        :key="'overtime-' + index"
        :title="reminder.title"
        type="error"
        style="margin-bottom: 15px;"
        show-icon
        closable
        @close="dismissReminder(reminder.bookingId)"
      >
        <template #default>
          <p>{{ reminder.message }}</p>
          <div style="margin-top: 8px; display: flex; gap: 10px;">
            <el-tag type="danger" size="small">
              <i class="el-icon-time" style="margin-right: 4px;"></i>
              超时 {{ reminder.overdueMinutes }} 分钟
            </el-tag>
            <el-tag type="info" size="small">
              <i class="el-icon-office-building" style="margin-right: 4px;"></i>
              {{ reminder.roomName }}
            </el-tag>
            <el-tag size="small">
              <i class="el-icon-user" style="margin-right: 4px;"></i>
              {{ reminder.organizer }}
            </el-tag>
          </div>
          <div style="margin-top: 8px; font-size: 12px; color: #909399;">
            触发时间: {{ reminder.timestamp }}
          </div>
        </template>
      </el-alert>

      <el-alert
        v-for="(reminder, index) in upcomingReminders"
        :key="'upcoming-' + index"
        :title="reminder.title"
        type="warning"
        style="margin-bottom: 15px;"
        show-icon
        closable
        @close="dismissReminder(reminder.bookingId)"
      >
        <template #default>
          <p>{{ reminder.message }}</p>
          <div style="margin-top: 8px; display: flex; gap: 10px;">
            <el-tag type="info" size="small">
              <i class="el-icon-office-building" style="margin-right: 4px;"></i>
              {{ reminder.roomName }}
            </el-tag>
            <el-tag size="small">
              <i class="el-icon-user" style="margin-right: 4px;"></i>
              {{ reminder.organizer }}
            </el-tag>
          </div>
          <div style="margin-top: 8px; font-size: 12px; color: #909399;">
            触发时间: {{ reminder.timestamp }}
          </div>
        </template>
      </el-alert>

      <el-empty v-if="reminders.length === 0" description="系统运行正常，暂无提醒">
        <template #image>
          <el-icon size="80" color="#67c23a">
            <SuccessFilled />
          </el-icon>
        </template>
      </el-empty>
    </el-card>

    <el-card style="margin-top: 20px;">
      <template #header>
        <span>
          <i class="el-icon-s-data" style="margin-right: 8px;"></i>
          今日会议状态概览
        </span>
      </template>
      <el-row :gutter="20">
        <el-col :span="8">
          <el-statistic title="进行中/待开始" :value="confirmedCount" style="text-align: center;">
            <template #suffix>
              <span style="font-size: 16px;">&nbsp;个会议</span>
            </template>
          </el-statistic>
        </el-col>
        <el-col :span="8">
          <el-statistic title="超时未释放" :value="overtimeCount" style="text-align: center;">
            <template #suffix>
              <span style="font-size: 16px; color: #f56c6c;">&nbsp;个</span>
            </template>
          </el-statistic>
        </el-col>
        <el-col :span="8">
          <el-statistic title="即将开始(30分钟内)" :value="upcomingCount" style="text-align: center;">
            <template #suffix>
              <span style="font-size: 16px; color: #e6a23c;">&nbsp;个</span>
            </template>
          </el-statistic>
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script>
import request from '../api'

export default {
  name: 'Statistics',
  data() {
    return {
      statistics: {},
      reminders: [],
      allBookings: []
    }
  },
  computed: {
    overtimeReminders() {
      return this.reminders.filter(r => r.type === 'OVERTIME')
    },
    upcomingReminders() {
      return this.reminders.filter(r => r.type === 'UPCOMING')
    },
    overtimeCount() {
      return this.overtimeReminders.length
    },
    upcomingCount() {
      return this.upcomingReminders.length
    },
    confirmedCount() {
      return this.allBookings.filter(b => b.status === 'CONFIRMED').length
    }
  },
  mounted() {
    this.loadStatistics()
    this.loadReminders()
    this.loadBookings()
    this.timer = setInterval(() => {
      this.loadReminders()
    }, 30000)
  },
  beforeUnmount() {
    clearInterval(this.timer)
  },
  methods: {
    async loadStatistics() {
      try {
        const response = await request.get('/statistics')
        if (response.data.code === 200) {
          this.statistics = response.data.data
        }
      } catch (error) {
        this.$message.error('加载统计数据失败')
      }
    },
    async loadBookings() {
      try {
        const response = await request.get('/bookings')
        if (response.data.code === 200) {
          this.allBookings = response.data.data
        }
      } catch (error) {
        console.error('加载预约失败')
      }
    },
    async loadReminders() {
      try {
        const response = await request.get('/reminders')
        if (response.data.code === 200) {
          this.reminders = response.data.data
          if (this.overtimeReminders.length > 0) {
            this.$message.warning(`检测到 ${this.overtimeReminders.length} 个超时未释放的会议`)
          }
        }
      } catch (error) {
        console.error('加载提醒失败')
      }
    },
    refreshReminders() {
      this.loadReminders()
      this.$message.success('已刷新提醒列表')
    },
    async clearReminders() {
      try {
        await this.$confirm('确定清除所有系统提醒？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        })
        await request.delete('/reminders')
        this.reminders = []
        this.$message.success('已清除所有提醒')
      } catch {
      }
    },
    async dismissReminder(bookingId) {
      try {
        await request.delete(`/reminders/booking/${bookingId}`)
        this.reminders = this.reminders.filter(r => r.bookingId !== bookingId)
        this.$message.success('已关闭该提醒')
      } catch (error) {
        this.$message.error('关闭提醒失败')
      }
    }
  }
}
</script>
