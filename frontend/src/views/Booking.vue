<template>
  <div>
    <h2 style="margin-bottom: 20px;">会议室预约</h2>
    <el-card>
      <el-form :model="bookingForm" :rules="rules" ref="bookingFormRef" label-width="120px">
        <el-form-item label="会议标题" prop="title">
          <el-input v-model="bookingForm.title" placeholder="请输入会议标题" />
        </el-form-item>
        <el-form-item label="组织者" prop="organizer">
          <el-input v-model="bookingForm.organizer" placeholder="请输入组织者姓名" />
        </el-form-item>
        <el-form-item label="参会人数" prop="attendeeCount">
          <el-input-number v-model="bookingForm.attendeeCount" :min="1" :max="100" @change="checkCapacity" />
        </el-form-item>
        <el-form-item label="选择会议室" prop="roomId">
          <el-select v-model="bookingForm.roomId" placeholder="请选择会议室" style="width: 100%" @change="onRoomChange">
            <el-option
              v-for="room in allRooms"
              :key="room.id"
              :label="`${room.name} (${room.capacity}人) - ${room.location}`"
              :value="room.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="开始时间" prop="startTime">
          <el-date-picker
            v-model="bookingForm.startTime"
            type="datetime"
            placeholder="选择开始时间"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
            @change="checkConflict"
          />
        </el-form-item>
        <el-form-item label="结束时间" prop="endTime">
          <el-date-picker
            v-model="bookingForm.endTime"
            type="datetime"
            placeholder="选择结束时间"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
            @change="checkConflict"
          />
        </el-form-item>
        <el-form-item label="会议优先级">
          <el-select v-model="bookingForm.priority" placeholder="选择优先级">
            <el-option label="普通" value="NORMAL" />
            <el-option label="重要" value="IMPORTANT" />
            <el-option label="紧急" value="CRITICAL" />
          </el-select>
        </el-form-item>
        <el-form-item label="参会人员">
          <el-input
            v-model="participantsInput"
            placeholder="多个参会人用逗号分隔"
            type="textarea"
            :rows="2"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="getRecommendations">智能推荐会议室</el-button>
          <el-button type="success" @click="submitBookingDirect" :disabled="hasConflict || !canSubmit">立即预约</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card style="margin-top: 20px;" v-if="conflictWarning">
      <el-alert
        :title="conflictWarning"
        type="error"
        show-icon
      />
    </el-card>

    <el-card style="margin-top: 20px;" v-if="selectedRoomInfo">
      <template #header>
        <span>{{ selectedRoomInfo.name }} - 今日已预约时段</span>
      </template>
      <el-timeline>
        <el-timeline-item
          v-for="(booking, index) in roomBookings"
          :key="index"
          :timestamp="`${formatTime(booking.startTime)} - ${formatTime(booking.endTime)}`"
          placement="top"
        >
          <el-card>
            <h4>{{ booking.title }}</h4>
            <p>组织者: {{ booking.organizer }} | 参会人数: {{ booking.attendeeCount }}人</p>
          </el-card>
        </el-timeline-item>
        <el-empty v-if="roomBookings.length === 0" description="今日暂无预约" />
      </el-timeline>
    </el-card>

    <el-card style="margin-top: 20px;" v-if="recommendedRooms.length > 0">
      <template #header>
        <span>推荐会议室（按容量匹配排序）</span>
      </template>
      <el-table :data="recommendedRooms" style="width: 100%">
        <el-table-column prop="name" label="会议室名称" />
        <el-table-column prop="capacity" label="容纳人数" />
        <el-table-column prop="location" label="位置" />
        <el-table-column label="操作">
          <template #default="scope">
            <el-button type="primary" size="small" @click="selectRecommendedRoom(scope.row)">选择并预约</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="showConfirmDialog" title="确认预订" width="500px">
      <p>您选择了 <strong>{{ selectedRoom?.name }}</strong> (容量: {{ selectedRoom?.capacity }}人)</p>
      <p>会议时间: {{ bookingForm.startTime }} 至 {{ bookingForm.endTime }}</p>
      <template #footer>
        <el-button @click="showConfirmDialog = false">取消</el-button>
        <el-button type="primary" @click="submitBooking">确认预订</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script>
import request from '../api'

export default {
  name: 'Booking',
  data() {
    return {
      bookingForm: {
        title: '',
        organizer: '',
        attendeeCount: 5,
        roomId: null,
        startTime: '',
        endTime: '',
        priority: 'NORMAL',
        participants: []
      },
      participantsInput: '',
      allRooms: [],
      recommendedRooms: [],
      selectedRoom: null,
      selectedRoomInfo: null,
      roomBookings: [],
      showConfirmDialog: false,
      bookingFormRef: null,
      conflictWarning: '',
      hasConflict: false,
      rules: {
        title: [{ required: true, message: '请输入会议标题', trigger: 'blur' }],
        organizer: [{ required: true, message: '请输入组织者', trigger: 'blur' }],
        attendeeCount: [{ required: true, message: '请输入参会人数', trigger: 'blur' }],
        roomId: [{ required: true, message: '请选择会议室', trigger: 'change' }],
        startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
        endTime: [{ required: true, message: '请选择结束时间', trigger: 'change' }]
      }
    }
  },
  computed: {
    canSubmit() {
      return this.bookingForm.title && 
             this.bookingForm.organizer && 
             this.bookingForm.roomId && 
             this.bookingForm.startTime && 
             this.bookingForm.endTime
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
          this.allBookings = response.data.data
          this.filterRoomBookings()
        }
      } catch (error) {
        console.error('加载预约失败')
      }
    },
    filterRoomBookings() {
      if (!this.bookingForm.roomId || !this.allBookings) return
      const today = new Date().toISOString().split('T')[0]
      this.roomBookings = this.allBookings.filter(b => 
        b.roomId === this.bookingForm.roomId && 
        b.status === 'CONFIRMED' &&
        b.startTime.startsWith(today)
      ).sort((a, b) => new Date(a.startTime) - new Date(b.startTime))
    },
    onRoomChange() {
      this.selectedRoomInfo = this.allRooms.find(r => r.id === this.bookingForm.roomId)
      this.selectedRoom = this.selectedRoomInfo
      this.filterRoomBookings()
      this.checkConflict()
      this.checkCapacity()
    },
    checkCapacity() {
      if (!this.selectedRoomInfo) return
      if (this.bookingForm.attendeeCount > this.selectedRoomInfo.capacity) {
        this.$message.warning(`当前会议室容量为${this.selectedRoomInfo.capacity}人，不足以容纳${this.bookingForm.attendeeCount}人`)
      }
    },
    async checkConflict() {
      this.conflictWarning = ''
      this.hasConflict = false
      
      if (!this.bookingForm.roomId || !this.bookingForm.startTime || !this.bookingForm.endTime) {
        return
      }

      const startTime = new Date(this.bookingForm.startTime)
      const endTime = new Date(this.bookingForm.endTime)
      
      if (endTime <= startTime) {
        this.conflictWarning = '结束时间必须晚于开始时间'
        this.hasConflict = true
        return
      }

      try {
        const response = await request.get('/rooms/recommend', {
          params: {
            attendeeCount: this.bookingForm.attendeeCount,
            startTime: this.bookingForm.startTime,
            endTime: this.bookingForm.endTime
          }
        })
        if (response.data.code === 200) {
          const availableRooms = response.data.data
          const isAvailable = availableRooms.some(r => r.id === this.bookingForm.roomId)
          
          if (!isAvailable) {
            const room = this.allRooms.find(r => r.id === this.bookingForm.roomId)
            this.conflictWarning = `${room?.name || '该会议室'}在所选时间段已被占用，请选择其他时间或会议室`
            this.hasConflict = true
          }
        }
      } catch (error) {
        console.error('冲突校验失败')
      }
    },
    async getRecommendations() {
      if (!this.bookingForm.startTime || !this.bookingForm.endTime) {
        this.$message.warning('请先选择开始和结束时间')
        return
      }
      try {
        const response = await request.get('/rooms/recommend', {
          params: {
            attendeeCount: this.bookingForm.attendeeCount,
            startTime: this.bookingForm.startTime,
            endTime: this.bookingForm.endTime
          }
        })
        if (response.data.code === 200) {
          this.recommendedRooms = response.data.data
          if (this.recommendedRooms.length === 0) {
            this.$message.warning('当前时间段没有可用的会议室，请调整时间或参会人数')
          } else {
            this.$message.success(`找到${this.recommendedRooms.length}个可用会议室`)
          }
        }
      } catch (error) {
        this.$message.error('获取推荐失败，请检查后端服务是否启动')
      }
    },
    selectRecommendedRoom(room) {
      this.bookingForm.roomId = room.id
      this.onRoomChange()
      this.showConfirmDialog = true
    },
    async submitBookingDirect() {
      if (this.hasConflict) {
        this.$message.error('存在时间冲突，无法预约')
        return
      }
      this.showConfirmDialog = true
    },
    async submitBooking() {
      const participants = this.participantsInput.split(',').map(p => p.trim()).filter(p => p)
      try {
        const response = await request.post('/bookings', {
          ...this.bookingForm,
          participants: participants
        })
        if (response.data.code === 200) {
          this.$message.success('预约成功！会议室资源已锁定')
          this.showConfirmDialog = false
          this.resetForm()
          this.loadBookings()
        } else {
          this.$message.error(response.data.message)
        }
      } catch (error) {
        this.$message.error('预约失败')
      }
    },
    resetForm() {
      this.bookingForm = {
        title: '',
        organizer: '',
        attendeeCount: 5,
        roomId: null,
        startTime: '',
        endTime: '',
        priority: 'NORMAL',
        participants: []
      }
      this.participantsInput = ''
      this.recommendedRooms = []
      this.selectedRoom = null
      this.selectedRoomInfo = null
      this.roomBookings = []
      this.conflictWarning = ''
      this.hasConflict = false
    },
    formatTime(time) {
      return time ? time.replace('T', ' ').substring(11, 16) : ''
    }
  }
}
</script>
