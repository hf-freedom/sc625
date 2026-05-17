<template>
  <div id="app">
    <el-container>
      <el-header style="background: #409EFF; color: white; font-size: 24px; display: flex; align-items: center;">
        会议室预约冲突管理系统
      </el-header>
      <el-container>
        <el-aside width="200px" style="background: #f5f5f5;">
          <el-menu :router="true" default-active="/booking">
            <el-menu-item index="/booking">
              <span>会议室预约</span>
            </el-menu-item>
            <el-menu-item index="/bookings">
              <span>预约列表</span>
            </el-menu-item>
            <el-menu-item index="/rooms">
              <span>会议室管理</span>
            </el-menu-item>
            <el-menu-item index="/statistics">
              <span>统计报表</span>
            </el-menu-item>
          </el-menu>
        </el-aside>
        <el-main style="padding: 20px;">
          <router-view />
        </el-main>
      </el-container>
    </el-container>
  </div>
</template>

<script>
export default {
  name: 'App'
}
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}
html, body, #app {
  height: 100%;
}
</style>
