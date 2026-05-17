import { createRouter, createWebHashHistory } from 'vue-router'
import Booking from '../views/Booking.vue'
import BookingList from '../views/BookingList.vue'
import RoomList from '../views/RoomList.vue'
import Statistics from '../views/Statistics.vue'

const routes = [
  { path: '/', redirect: '/booking' },
  { path: '/booking', component: Booking },
  { path: '/bookings', component: BookingList },
  { path: '/rooms', component: RoomList },
  { path: '/statistics', component: Statistics }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

export default router
