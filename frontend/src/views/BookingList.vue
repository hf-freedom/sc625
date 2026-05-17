<template>
  <div>
    <h2 style="margin-bottom: 20px;">预约列表</h2>
    
    <el-card style="margin-bottom: 20px;">
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center;">
          <span>筛选条件</span>
          <el-button type="text" @click="resetFilter">重置</el-button>
        </div>
      </template>
      <el-row :gutter="20">
        <el-col :span="6">
          <el-select v-model="filterRoomId" placeholder="选择会议室" style="width: 100%" clearable>
            <el-option label="全部会议室" :value="null" />
            <el-option
              v-for="room in allRooms"
              :key="room.id"
              :label="room.name"
              :value="room.id"
            />
          </el-select>
        </el-col>
        <el-col :span="6">
          <el-date-picker
            v-model="filterDate"
            type="date"
            placeholder="选择日期"
            format="YYYY-MM-DD"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </el-col>
        <el-col :span="6">
          <el-select v-model="filterStatus" placeholder="选择状态" style="width: 100%" clearable>
            <el-option label="全部状态" :value="null" />
            <el-option label="已锁定" value="CONFIRMED" />
            <el-option label="已取消" value="CANCELLED" />
            <el-option label="已调整" value="RELOCATED" />
          </el-select>
        </el-col>
        <el-col :span="4">
          <el-radio-group v-model="viewMode">
            <el-radio-button label="list">列表视图</el-radio-button>
            <el-radio-button label="timeline">时间线视图</el-radio-button>
          </el-radio-group>
        </el-col>
        <el-col :span="2" style="text-align: right;">
          <el-button type="danger" @click="openForceBookingDialog">
            <i class="el-icon-s-tools" style="margin-right: 4px;"></i>管理员强制预约
          </el-button>
        </el-col>
      </el-row>
    </el-card>

    <el-card v-if="viewMode === 'list'">
      <el-table :data="filteredBookings" style="width: 100%" row-key="id">
        <el-table-column prop="title" label="会议标题" width="150" />
        <el-table-column prop="roomName" label="会议室" width="130">
          <template #default="scope">
            <el-tag type="info" size="small">{{ scope.row.roomName }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="organizer" label="组织者" width="100" />
        <el-table-column prop="attendeeCount" label="人数" width="70" align="center" />
        <el-table-column label="锁定时间段" min-width="280">
          <template #default="scope">
            <div style="display: flex; align-items: center;">
              <el-tag :type="scope.row.status === 'CONFIRMED' ? 'success' : 'info'" size="small">
                {{ scope.row.status === 'CONFIRMED' ? '已锁定' : scope.row.status === 'CANCELLED' ? '已释放' : '已调整' }}
              </el-tag>
              <span style="margin-left: 8px; font-size: 12px; color: #606266;">
                {{ formatDateTime(scope.row.startTime) }} - {{ formatDateTime(scope.row.endTime) }}
              </span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="priority" label="优先级" width="90">
          <template #default="scope">
            <el-tag :type="getPriorityType(scope.row.priority)" size="small">{{ getPriorityText(scope.row.priority) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="scope">
            <el-tag :type="getStatusType(scope.row.status)" size="small">{{ getStatusText(scope.row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="scope">
            <el-button type="primary" size="small" @click="editBooking(scope.row)" v-if="scope.row.status === 'CONFIRMED'">修改</el-button>
            <el-button type="warning" size="small" @click="openRelocateDialog(scope.row)" v-if="scope.row.status === 'CONFIRMED'">调整会议室</el-button>
            <el-button type="danger" size="small" @click="cancelBooking(scope.row)" v-if="scope.row.status === 'CONFIRMED'">取消</el-button>
            <el-button type="info" size="small" @click="viewDetail(scope.row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="filteredBookings.length === 0" description="暂无预约记录" />
    </el-card>

    <el-card v-if="viewMode === 'timeline'">
      <template #header>
        <span>会议室时间段锁定记录</span>
      </template>
      <div v-for="room in roomsWithBookings" :key="room.id" style="margin-bottom: 30px;">
        <h3 style="margin-bottom: 15px; padding: 10px; background: #f5f7fa; border-radius: 4px;">
          <i class="el-icon-office-building" style="margin-right: 8px;"></i>
          {{ room.name }} ({{ room.location }}) - 容量: {{ room.capacity }}人
        </h3>
        <el-timeline>
          <el-timeline-item
            v-for="(booking, index) in getRoomBookings(room.id)"
            :key="booking.id"
            :timestamp="`${formatDateTime(booking.startTime)} - ${formatDateTime(booking.endTime)}`"
            placement="top"
            :type="booking.status === 'CONFIRMED' ? 'success' : booking.status === 'CANCELLED' ? 'danger' : 'warning'"
            :color="booking.status === 'CONFIRMED' ? '#67c23a' : booking.status === 'CANCELLED' ? '#f56c6c' : '#e6a23c'"
          >
            <el-card :shadow="booking.status === 'CONFIRMED' ? 'hover' : 'never'">
              <div style="display: flex; justify-content: space-between; align-items: start;">
                <div>
                  <h4 style="margin-bottom: 8px;">
                    <el-tag :type="getPriorityType(booking.priority)" size="small" style="margin-right: 8px;">
                      {{ getPriorityText(booking.priority) }}
                    </el-tag>
                    {{ booking.title }}
                  </h4>
                  <p style="margin: 4px 0; color: #606266;">
                    <i class="el-icon-user" style="margin-right: 4px;"></i>
                    组织者: {{ booking.organizer }} | 
                    <i class="el-icon-user-solid" style="margin-right: 4px; margin-left: 10px;"></i>
                    参会人数: {{ booking.attendeeCount }}人
                  </p>
                  <p style="margin: 4px 0;">
                    <el-tag :type="getStatusType(booking.status)" size="small">
                      {{ booking.status === 'CONFIRMED' ? '🔒 时间段已锁定' : booking.status === 'CANCELLED' ? '🔓 时间段已释放' : '🔄 已调整会议室' }}
                    </el-tag>
                  </p>
                </div>
                <div style="display: flex; flex-direction: column; gap: 5px;">
                  <el-button type="primary" size="mini" @click="editBooking(booking)" v-if="booking.status === 'CONFIRMED'">修改时间</el-button>
                  <el-button type="warning" size="mini" @click="openRelocateDialog(booking)" v-if="booking.status === 'CONFIRMED'">调整会议室</el-button>
                  <el-button type="danger" size="mini" @click="cancelBooking(booking)" v-if="booking.status === 'CONFIRMED'">释放资源</el-button>
                </div>
              </div>
            </el-card>
          </el-timeline-item>
          <el-timeline-item v-if="getRoomBookings(room.id).length === 0" type="info" timestamp="暂无预约">
            <el-empty description="该会议室今日暂无锁定时间段" :image-size="80" />
          </el-timeline-item>
        </el-timeline>
      </div>
    </el-card>

    <el-dialog v-model="showEditDialog" title="修改预约时间" width="550px">
      <el-form :model="editForm" label-width="100px">
        <el-form-item label="会议标题">
          <el-input v-model="editForm.title" disabled />
        </el-form-item>
        <el-form-item label="当前会议室">
          <el-input v-model="editForm.roomName" disabled />
        </el-form-item>
        <el-form-item label="新开始时间" required>
          <el-date-picker
            v-model="editForm.startTime"
            type="datetime"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="新结束时间" required>
          <el-date-picker
            v-model="editForm.endTime"
            type="datetime"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showEditDialog = false">取消</el-button>
        <el-button type="primary" @click="submitEdit">保存修改</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showDetailDialog" title="预约详情" width="500px">
      <el-descriptions :column="1" border v-if="currentBooking">
        <el-descriptions-item label="会议标题">{{ currentBooking.title }}</el-descriptions-item>
        <el-descriptions-item label="会议室">
          <el-tag type="info">{{ currentBooking.roomName }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="组织者">{{ currentBooking.organizer }}</el-descriptions-item>
        <el-descriptions-item label="参会人数">{{ currentBooking.attendeeCount }}人</el-descriptions-item>
        <el-descriptions-item label="优先级">
          <el-tag :type="getPriorityType(currentBooking.priority)">{{ getPriorityText(currentBooking.priority) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="锁定时间段">
          <div style="color: #67c23a; font-weight: bold;">
            {{ formatDateTime(currentBooking.startTime) }} - {{ formatDateTime(currentBooking.endTime) }}
          </div>
        </el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="getStatusType(currentBooking.status)">{{ getStatusText(currentBooking.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ formatDateTime(currentBooking.createdAt) }}</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="showDetailDialog = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showRelocateDialog" title="管理员调整会议室" width="550px">
      <el-alert
        title="管理员特权：将冲突会议自动调整到其他可用会议室，或强制取消无可用空间的会议"
        type="warning"
        :closable="false"
        style="margin-bottom: 20px;"
      />
      <el-form :model="relocateForm" label-width="100px">
        <el-form-item label="当前会议">
          <el-input v-model="relocateForm.title" disabled />
        </el-form-item>
        <el-form-item label="原会议室">
          <el-input v-model="relocateForm.roomName" disabled />
        </el-form-item>
        <el-form-item label="时间段">
          <span>{{ formatDateTime(relocateForm.startTime) }} - {{ formatDateTime(relocateForm.endTime) }}</span>
        </el-form-item>
        <el-form-item label="选择新会议室" required>
          <el-select v-model="relocateForm.newRoomId" placeholder="请选择新会议室" style="width: 100%" @change="checkNewRoomConflict">
            <el-option
              v-for="room in availableRooms"
              :key="room.id"
              :label="`${room.name} (${room.capacity}人) - ${room.location}`"
              :value="room.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-if="relocateForm.hasConflict">
          <el-alert
            title="⚠️ 该时间段存在冲突！执行调整后，以下会议将被重新安排或取消："
            type="error"
            :closable="false"
          >
            <ul style="margin-top: 10px;">
              <li v-for="conflict in conflictBookings" :key="conflict.id">
                {{ conflict.title }} ({{ conflict.roomName }}) - {{ formatDateTime(conflict.startTime) }}
              </li>
            </ul>
          </el-alert>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showRelocateDialog = false">取消</el-button>
        <el-button type="warning" @click="confirmRelocate">确认调整</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showForceBookingDialog" title="管理员强制预约" width="600px">
      <el-alert
        title="管理员特权：此操作将强制占用选定的会议室时间段，自动调整或取消所有冲突的会议"
        type="error"
        :closable="false"
        style="margin-bottom: 20px;"
      />
      <el-form :model="forceBookingForm" label-width="100px">
        <el-form-item label="会议标题" required>
          <el-input v-model="forceBookingForm.title" placeholder="请输入会议标题" />
        </el-form-item>
        <el-form-item label="组织者" required>
          <el-input v-model="forceBookingForm.organizer" placeholder="请输入组织者" />
        </el-form-item>
        <el-form-item label="参会人数" required>
          <el-input-number v-model="forceBookingForm.attendeeCount" :min="1" :max="100" />
        </el-form-item>
        <el-form-item label="选择会议室" required>
          <el-select v-model="forceBookingForm.roomId" placeholder="请选择会议室" style="width: 100%" @change="checkForceBookingConflict">
            <el-option
              v-for="room in allRooms"
              :key="room.id"
              :label="`${room.name} (${room.capacity}人) - ${room.location}`"
              :value="room.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="开始时间" required>
          <el-date-picker
            v-model="forceBookingForm.startTime"
            type="datetime"
            placeholder="选择开始时间"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
            @change="checkForceBookingConflict"
          />
        </el-form-item>
        <el-form-item label="结束时间" required>
          <el-date-picker
            v-model="forceBookingForm.endTime"
            type="datetime"
            placeholder="选择结束时间"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
            @change="checkForceBookingConflict"
          />
        </el-form-item>
        <el-form-item v-if="forceBookingConflicts.length > 0">
          <el-alert
            :title="`⚠️ 检测到 ${forceBookingConflicts.length} 个冲突会议，将被自动调整或取消：`"
            type="error"
            :closable="false"
          >
            <ul style="margin-top: 10px;">
              <li v-for="conflict in forceBookingConflicts" :key="conflict.id">
                {{ conflict.title }} ({{ conflict.roomName }}) - {{ formatDateTime(conflict.startTime) }}
              </li>
            </ul>
          </el-alert>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showForceBookingDialog = false">取消</el-button>
        <el-button type="danger" @click="confirmForceBooking">确认强制预约</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script>
import request from '../api'

export default {
  name: 'BookingList',
  data() {
    return {
      bookings: [],
      allRooms: [],
      showEditDialog: false,
      showDetailDialog: false,
      showRelocateDialog: false,
      showForceBookingDialog: false,
      currentBooking: null,
      availableRooms: [],
      conflictBookings: [],
      forceBookingConflicts: [],
      relocateForm: {
        id: null,
        title: '',
        roomName: '',
        startTime: '',
        endTime: '',
        newRoomId: null,
        hasConflict: false
      },
      forceBookingForm: {
        title: '',
        organizer: '',
        attendeeCount: 5,
        roomId: null,
        startTime: '',
        endTime: ''
      },
      editForm: {
        id: null,
        title: '',
        roomName: '',
        startTime: '',
        endTime: ''
      },
      filterRoomId: null,
      filterDate: null,
      filterStatus: null,
      viewMode: 'timeline'
    }
  },
  computed: {
    filteredBookings() {
      let result = [...this.bookings]
      
      if (this.filterRoomId) {
        result = result.filter(b => b.roomId === this.filterRoomId)
      }
      
      if (this.filterDate) {
        result = result.filter(b => b.startTime && b.startTime.startsWith(this.filterDate))
      }
      
      if (this.filterStatus) {
        result = result.filter(b => b.status === this.filterStatus)
      }
      
      return result.sort((a, b) => new Date(a.startTime) - new Date(b.startTime))
    },
    roomsWithBookings() {
      const roomIds = [...new Set(this.filteredBookings.map(b => b.roomId))]
      const rooms = roomIds.map(id => this.allRooms.find(r => r.id === id)).filter(Boolean)
      
      if (rooms.length === 0 && this.allRooms.length > 0) {
        return this.allRooms
      }
      return rooms
    }
  },
  mounted() {
    this.loadBookings()
    this.loadRooms()
  },
  methods: {
    async loadRooms() {
      try {
        const response = await request.get('/rooms')
        if (response.data.code === 200) {
          this.allRooms = response.data.data
        }
      } catch (error) {
        console.error('加载会议室失败')
      }
    },
    async loadBookings() {
      try {
        const response = await request.get('/bookings')
        if (response.data.code === 200) {
          this.bookings = response.data.data
        }
      } catch (error) {
        this.$message.error('加载失败')
      }
    },
    getRoomBookings(roomId) {
      return this.filteredBookings.filter(b => b.roomId === roomId)
    },
    resetFilter() {
      this.filterRoomId = null
      this.filterDate = null
      this.filterStatus = null
    },
    formatDateTime(time) {
      if (!time) return ''
      return time.replace('T', ' ').substring(0, 16)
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
      const map = { 'CONFIRMED': '已锁定', 'CANCELLED': '已取消', 'RELOCATED': '已调整', 'COMPLETED': '已完成' }
      return map[status] || status
    },
    viewDetail(booking) {
      this.currentBooking = booking
      this.showDetailDialog = true
    },
    editBooking(booking) {
      this.editForm = {
        id: booking.id,
        title: booking.title,
        roomName: booking.roomName,
        startTime: booking.startTime,
        endTime: booking.endTime
      }
      this.showEditDialog = true
    },
    async submitEdit() {
      try {
        const response = await request.put(`/bookings/${this.editForm.id}`, {
          startTime: this.editForm.startTime,
          endTime: this.editForm.endTime
        })
        if (response.data.code === 200) {
          this.$message.success('修改成功，时间段已重新锁定')
          this.showEditDialog = false
          this.loadBookings()
        } else {
          this.$message.error(response.data.message)
        }
      } catch (error) {
        this.$message.error('修改失败，可能存在时间冲突')
      }
    },
    async cancelBooking(booking) {
      try {
        await this.$confirm('确定取消此会议？会议室资源将被释放，参会人员将收到通知', '提示', {
          confirmButtonText: '确定释放',
          cancelButtonText: '取消',
          type: 'warning'
        })
        const response = await request.delete(`/bookings/${booking.id}`)
        if (response.data.code === 200) {
          this.$message.success('已取消，时间段已释放，通知已发送')
          this.loadBookings()
        }
      } catch {
      }
    },
    async openRelocateDialog(booking) {
      this.relocateForm = {
        id: booking.id,
        title: booking.title,
        roomName: booking.roomName,
        startTime: booking.startTime,
        endTime: booking.endTime,
        newRoomId: null,
        hasConflict: false
      }
      this.conflictBookings = []
      
      try {
        const response = await request.get(`/bookings/${booking.id}/relocate-options`)
        if (response.data.code === 200) {
          this.availableRooms = response.data.data
        }
      } catch (error) {
        this.availableRooms = this.allRooms.filter(r => r.capacity >= booking.attendeeCount)
      }
      
      this.showRelocateDialog = true
    },
    async checkNewRoomConflict() {
      if (!this.relocateForm.newRoomId || !this.relocateForm.startTime || !this.relocateForm.endTime) {
        this.relocateForm.hasConflict = false
        this.conflictBookings = []
        return
      }
      
      const start = new Date(this.relocateForm.startTime)
      const end = new Date(this.relocateForm.endTime)
      
      this.conflictBookings = this.bookings.filter(b => 
        b.roomId === this.relocateForm.newRoomId &&
        b.status === 'CONFIRMED' &&
        b.id !== this.relocateForm.id &&
        !(new Date(b.endTime) <= start || new Date(b.startTime) >= end)
      )
      
      this.relocateForm.hasConflict = this.conflictBookings.length > 0
    },
    async confirmRelocate() {
      if (!this.relocateForm.newRoomId) {
        this.$message.warning('请选择新会议室')
        return
      }
      
      try {
        const response = await request.put(`/admin/relocate/${this.relocateForm.id}?newRoomId=${this.relocateForm.newRoomId}`)
        if (response.data.code === 200) {
          this.$message.success('会议室调整成功，冲突已自动处理')
          this.showRelocateDialog = false
          this.loadBookings()
        } else {
          this.$message.error(response.data.message)
        }
      } catch (error) {
        this.$message.error('调整失败，请重试')
      }
    },
    openForceBookingDialog() {
      this.forceBookingForm = {
        title: '',
        organizer: '管理员',
        attendeeCount: 5,
        roomId: null,
        startTime: '',
        endTime: ''
      }
      this.forceBookingConflicts = []
      this.showForceBookingDialog = true
    },
    checkForceBookingConflict() {
      if (!this.forceBookingForm.roomId || !this.forceBookingForm.startTime || !this.forceBookingForm.endTime) {
        this.forceBookingConflicts = []
        return
      }
      
      const start = new Date(this.forceBookingForm.startTime)
      const end = new Date(this.forceBookingForm.endTime)
      
      this.forceBookingConflicts = this.bookings.filter(b => 
        b.roomId === this.forceBookingForm.roomId &&
        b.status === 'CONFIRMED' &&
        !(new Date(b.endTime) <= start || new Date(b.startTime) >= end)
      )
    },
    async confirmForceBooking() {
      if (!this.forceBookingForm.title || !this.forceBookingForm.organizer || 
          !this.forceBookingForm.roomId || !this.forceBookingForm.startTime || !this.forceBookingForm.endTime) {
        this.$message.warning('请填写完整信息')
        return
      }
      
      try {
        const response = await request.post('/admin/force-adjust', this.forceBookingForm)
        if (response.data.code === 200) {
          this.$message.success(`强制预约成功！已处理 ${this.forceBookingConflicts.length} 个冲突会议`)
          this.showForceBookingDialog = false
          this.loadBookings()
        } else {
          this.$message.error(response.data.message)
        }
      } catch (error) {
        this.$message.error('强制预约失败，请重试')
      }
    }
  }
}
</script>
