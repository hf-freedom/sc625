<template>
  <div>
    <h2 style="margin-bottom: 20px;">会议室管理</h2>
    
    <el-card style="margin-bottom: 20px;">
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center;">
          <span>快捷操作</span>
        </div>
      </template>
      <el-button type="danger" @click="goToForceBooking">
        <i class="el-icon-s-tools" style="margin-right: 4px;"></i>管理员强制预约
      </el-button>
      <el-button type="primary" @click="loadRooms" style="margin-left: 10px;">
        <i class="el-icon-refresh" style="margin-right: 4px;"></i>刷新
      </el-button>
    </el-card>

    <el-card>
      <template #header>
        <span>会议室列表</span>
      </template>
      <el-table :data="rooms" style="width: 100%">
        <el-table-column prop="name" label="会议室名称" />
        <el-table-column prop="capacity" label="容纳人数" />
        <el-table-column prop="location" label="位置" />
        <el-table-column label="今日使用情况" min-width="200">
          <template #default="scope">
            <el-progress 
              :percentage="getRoomUsagePercentage(scope.row.id)" 
              :status="getRoomUsagePercentage(scope.row.id) > 80 ? 'exception' : ''"
            />
            <span style="margin-left: 10px; font-size: 12px;">
              {{ getRoomTodayBookings(scope.row.id).length }} 个会议
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200">
          <template #default="scope">
            <el-button type="primary" size="small" @click="viewRoomBookings(scope.row)">查看预约</el-button>
            <el-button type="warning" size="small" @click="quickBook(scope.row)">快速预约</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="showBookingsDialog" :title="`${currentRoom?.name} - 今日预约`" width="700px">
      <el-timeline>
        <el-timeline-item
          v-for="booking in roomBookings"
          :key="booking.id"
          :timestamp="`${formatTime(booking.startTime)} - ${formatTime(booking.endTime)}`"
          placement="top"
          :type="booking.status === 'CONFIRMED' ? 'success' : 'info'"
        >
          <el-card shadow="hover">
            <h4>{{ booking.title }}</h4>
            <p style="margin: 5px 0;">组织者: {{ booking.organizer }} | 参会人数: {{ booking.attendeeCount }}人</p>
            <div style="display: flex; gap: 10px; margin-top: 10px;">
              <el-tag :type="getPriorityType(booking.priority)" size="small">
                {{ getPriorityText(booking.priority) }}
              </el-tag>
              <el-tag :type="getStatusType(booking.status)" size="small">
                {{ getStatusText(booking.status) }}
              </el-tag>
            </div>
            <div style="display: flex; gap: 5px; margin-top: 10px;" v-if="booking.status === 'CONFIRMED'">
              <el-button type="warning" size="mini" @click="adjustBooking(booking)">调整会议室</el-button>
              <el-button type="danger" size="mini" @click="cancelBooking(booking)">取消</el-button>
            </div>
          </el-card>
        </el-timeline-item>
        <el-empty v-if="roomBookings.length === 0" description="今日暂无预约" />
      </el-timeline>
      <template #footer>
        <el-button @click="showBookingsDialog = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showQuickBookDialog" title="快速预约" width="550px">
      <el-alert
        :title="`正在为 ${currentRoom?.name} (${currentRoom?.capacity}人) 预约`"
        type="info"
        :closable="false"
        style="margin-bottom: 20px;"
      />
      <el-form :model="quickBookingForm" label-width="100px">
        <el-form-item label="会议标题" required>
          <el-input v-model="quickBookingForm.title" placeholder="请输入会议标题" />
        </el-form-item>
        <el-form-item label="组织者" required>
          <el-input v-model="quickBookingForm.organizer" placeholder="请输入组织者" />
        </el-form-item>
        <el-form-item label="参会人数" required>
          <el-input-number v-model="quickBookingForm.attendeeCount" :min="1" :max="currentRoom?.capacity || 100" />
        </el-form-item>
        <el-form-item label="开始时间" required>
          <el-date-picker
            v-model="quickBookingForm.startTime"
            type="datetime"
            placeholder="选择开始时间"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
            @change="checkQuickBookingConflict"
          />
        </el-form-item>
        <el-form-item label="结束时间" required>
          <el-date-picker
            v-model="quickBookingForm.endTime"
            type="datetime"
            placeholder="选择结束时间"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
            @change="checkQuickBookingConflict"
          />
        </el-form-item>
        <el-form-item v-if="quickBookingConflict">
          <el-alert
            title="⚠️ 该时间段已有预约，请选择其他时间或使用管理员强制预约"
            type="error"
            :closable="false"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showQuickBookDialog = false">取消</el-button>
        <el-button type="primary" @click="submitQuickBooking" :disabled="quickBookingConflict">
          确认预约
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script>
import request from '../api'

export default {
  name: 'RoomList',
  data() {
    return {
      rooms: [],
      allBookings: [],
      showBookingsDialog: false,
      showQuickBookDialog: false,
      currentRoom: null,
      roomBookings: [],
      quickBookingForm: {
        title: '',
        organizer: '',
        attendeeCount: 5,
        startTime: '',
        endTime: ''
      },
      quickBookingConflict: false
    }
  },
  mounted() {
    this.loadRooms()
    this.loadBookings()
  },
  methods: {
    async loadRooms() {
      try {
        const response = await request.get('/rooms')
        if (response.data.code === 200) {
          this.rooms = response.data.data
        }
      } catch (error) {
        this.$message.error('加载失败')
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
    getRoomTodayBookings(roomId) {
      const today = new Date().toISOString().split('T')[0]
      return this.allBookings.filter(b => 
        b.roomId === roomId && 
        b.status === 'CONFIRMED' &&
        b.startTime.startsWith(today)
      ).sort((a, b) => new Date(a.startTime) - new Date(b.startTime))
    },
    getRoomUsagePercentage(roomId) {
      const bookings = this.getRoomTodayBookings(roomId)
      let totalMinutes = 0
      const workStart = 8 * 60
      const workEnd = 20 * 60
      const totalWorkMinutes = workEnd - workStart
      
      bookings.forEach(b => {
        const start = new Date(b.startTime)
        const end = new Date(b.endTime)
        const minutes = (end - start) / (1000 * 60)
        totalMinutes += minutes
      })
      
      return Math.min(100, Math.round((totalMinutes / totalWorkMinutes) * 100))
    },
    viewRoomBookings(room) {
      this.currentRoom = room
      this.roomBookings = this.getRoomTodayBookings(room.id)
      this.showBookingsDialog = true
    },
    quickBook(room) {
      this.currentRoom = room
      this.quickBookingForm = {
        title: '',
        organizer: '',
        attendeeCount: 5,
        startTime: '',
        endTime: ''
      }
      this.quickBookingConflict = false
      this.showQuickBookDialog = true
    },
    checkQuickBookingConflict() {
      if (!this.quickBookingForm.startTime || !this.quickBookingForm.endTime || !this.currentRoom) {
        this.quickBookingConflict = false
        return
      }
      
      const start = new Date(this.quickBookingForm.startTime)
      const end = new Date(this.quickBookingForm.endTime)
      
      const conflicts = this.allBookings.filter(b => 
        b.roomId === this.currentRoom.id &&
        b.status === 'CONFIRMED' &&
        !(new Date(b.endTime) <= start || new Date(b.startTime) >= end)
      )
      
      this.quickBookingConflict = conflicts.length > 0
    },
    async submitQuickBooking() {
      if (!this.quickBookingForm.title || !this.quickBookingForm.organizer ||
          !this.quickBookingForm.startTime || !this.quickBookingForm.endTime) {
        this.$message.warning('请填写完整信息')
        return
      }
      
      if (this.quickBookingConflict) {
        this.$message.error('该时间段有冲突，请调整时间')
        return
      }
      
      try {
        const response = await request.post('/bookings', {
          ...this.quickBookingForm,
          roomId: this.currentRoom.id
        })
        if (response.data.code === 200) {
          this.$message.success('预约成功')
          this.showQuickBookDialog = false
          this.loadBookings()
        } else {
          this.$message.error(response.data.message)
        }
      } catch (error) {
        this.$message.error('预约失败，请重试')
      }
    },
    adjustBooking(booking) {
      this.showBookingsDialog = false
      this.$message.info('请前往预约列表页面进行调整操作')
    },
    async cancelBooking(booking) {
      try {
        await this.$confirm('确定取消此会议？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        })
        const response = await request.delete(`/bookings/${booking.id}`)
        if (response.data.code === 200) {
          this.$message.success('已取消')
          this.loadBookings()
          this.roomBookings = this.getRoomTodayBookings(this.currentRoom.id)
        }
      } catch {
      }
    },
    goToForceBooking() {
      this.$router.push('/bookings')
      setTimeout(() => {
        window.dispatchEvent(new CustomEvent('openForceBooking'))
      }, 300)
    },
    formatTime(time) {
      return time ? time.replace('T', ' ').substring(11, 16) : ''
    },
    getPriorityType(priority) {
      const map = { 'NORMAL': 'info', 'IMPORTANT': 'warning', 'CRITICAL': 'danger' }
      return map[priority] || 'info'
    },
    getPriorityText(priority) {
      const map = { 'NORMAL': '普通', 'IMPORTANT': '重要', 'CRITICAL': '紧急' }
      return map[priority] || priority
    },
    getStatusType(status) {
      const map = { 'CONFIRMED': 'success', 'CANCELLED': 'danger', 'RELOCATED': 'warning', 'COMPLETED': 'info' }
      return map[status] || 'info'
    },
    getStatusText(status) {
      const map = { 'CONFIRMED': '已确认', 'CANCELLED': '已取消', 'RELOCATED': '已调整', 'COMPLETED': '已完成' }
      return map[status] || status
    }
  }
}
</script>
