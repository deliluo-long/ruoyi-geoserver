<template>
  <div class="sidebar-logo-container" :class="{'collapse':collapse}">
    <transition name="sidebarLogoFade">
      <router-link v-if="collapse" key="collapse" class="sidebar-logo-link" to="/">
        <svg class="logo-svg" viewBox="0 0 48 48" fill="none" xmlns="http://www.w3.org/2000/svg">
          <circle cx="24" cy="24" r="20" stroke="#42a5f5" stroke-width="2.5"/>
          <ellipse cx="24" cy="24" rx="20" ry="8" stroke="#42a5f5" stroke-width="2"/>
          <ellipse cx="24" cy="24" rx="8" ry="20" stroke="#42a5f5" stroke-width="2"/>
          <line x1="4" y1="24" x2="44" y2="24" stroke="#42a5f5" stroke-width="2"/>
          <circle cx="24" cy="24" r="20" fill="#1565c0" fill-opacity="0.15"/>
        </svg>
      </router-link>
      <router-link v-else key="expand" class="sidebar-logo-link" to="/">
        <svg class="logo-svg" viewBox="0 0 48 48" fill="none" xmlns="http://www.w3.org/2000/svg">
          <circle cx="24" cy="24" r="20" stroke="#42a5f5" stroke-width="2.5"/>
          <ellipse cx="24" cy="24" rx="20" ry="8" stroke="#42a5f5" stroke-width="2"/>
          <ellipse cx="24" cy="24" rx="8" ry="20" stroke="#42a5f5" stroke-width="2"/>
          <line x1="4" y1="24" x2="44" y2="24" stroke="#42a5f5" stroke-width="2"/>
          <circle cx="24" cy="24" r="20" fill="#1565c0" fill-opacity="0.15"/>
        </svg>
        <h1 class="sidebar-title">{{ shortTitle }} </h1>
      </router-link>
    </transition>
  </div>
</template>

<script>
export default {
  name: 'SidebarLogo',
  props: {
    collapse: {
      type: Boolean,
      required: true
    }
  },
  computed: {
    shortTitle() {
      return 'GIS Server'
    }
  }
}
</script>

<style lang="scss" scoped>
.sidebarLogoFade-enter-active {
  transition: opacity 1.5s;
}

.sidebarLogoFade-enter,
.sidebarLogoFade-leave-to {
  opacity: 0;
}

.sidebar-logo-container {
  position: relative;
  height: 50px;
  line-height: 50px;
  background: #161616;
  overflow: hidden;
  padding: 0 16px;
  border-bottom: 1px solid #2e2e2e;

  & .sidebar-logo-link {
    height: 100%;
    width: 100%;
    display: flex !important;
    align-items: center;

    & .logo-svg {
      width: 26px;
      height: 26px;
      flex-shrink: 0;
    }

    & .sidebar-title {
      margin: 0 0 0 8px;
      color: #ededed;
      font-weight: 700;
      line-height: 50px;
      font-size: 15px;
      font-family: 'Saira', 'Noto Sans SC', sans-serif;
      letter-spacing: 0.02em;
      font-family: Avenir, Helvetica Neue, Arial, Helvetica, sans-serif;
      vertical-align: middle;
      letter-spacing: 0.5px;
    }
  }

  &.collapse {
    .sidebar-logo-link {
      justify-content: center;
      padding: 0;
    }
  }
}
</style>
