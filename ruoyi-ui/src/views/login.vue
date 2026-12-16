<template>
  <div class="login">
    <div class="ef-tri-strip"></div>
    <div class="login-left">
      <div class="login-banner">
        <div class="ef-field">
          <span>GeoServer 2.22</span><span>Spring Boot 2.5</span><span>OpenLayers</span>
        </div>
        <h1 class="ef-wordmark">RuoYi<span class="hollow">.GIS</span></h1>
        <p class="banner-slogan">地理信息系统平台</p>
        <p class="banner-desc">
          基于 GeoServer + Spring Boot + Vue + OpenLayers 构建的一站式 GIS 管理平台<br/>
          提供地图服务发布、空间数据管理、图层样式配置、空间分析等全功能 GIS 服务
        </p>
        <div class="banner-features">
          <div class="feature-item">
            <span class="no">01</span>
            <span>图层管理</span>
          </div>
          <div class="feature-item">
            <span class="no">02</span>
            <span>空间分析</span>
          </div>
          <div class="feature-item">
            <span class="no">03</span>
            <span>地图浏览</span>
          </div>
          <div class="feature-item">
            <span class="no">04</span>
            <span>服务管理</span>
          </div>
        </div>
      </div>
    </div>
    <div class="login-right">
      <el-form ref="loginForm" :model="loginForm" :rules="loginRules" class="login-form">
        <div class="login-header">
          <div class="ef-pair">
            <span class="ef-eyebrow">// SIGN IN</span>
            <h3 class="title">欢迎使用 GIS 管理平台</h3>
          </div>
        </div>
        <el-form-item prop="username">
          <el-input
            v-model="loginForm.username"
            type="text"
            auto-complete="off"
            placeholder="账号"
          >
            <svg-icon slot="prefix" icon-class="user" class="el-input__icon input-icon" />
          </el-input>
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="loginForm.password"
            type="password"
            auto-complete="off"
            placeholder="密码"
            @keyup.enter.native="handleLogin"
          >
            <svg-icon slot="prefix" icon-class="password" class="el-input__icon input-icon" />
          </el-input>
        </el-form-item>
        <el-form-item prop="code" v-if="captchaEnabled">
          <el-input
            v-model="loginForm.code"
            auto-complete="off"
            placeholder="验证码"
            style="width: 63%"
            @keyup.enter.native="handleLogin"
          >
            <svg-icon slot="prefix" icon-class="validCode" class="el-input__icon input-icon" />
          </el-input>
          <div class="login-code">
            <img :src="codeUrl" @click="getCode" class="login-code-img"/>
          </div>
        </el-form-item>
        <el-checkbox v-model="loginForm.rememberMe" style="margin:0px 0px 25px 0px;">记住密码</el-checkbox>
        <el-form-item style="width:100%;">
          <el-button
            :loading="loading"
            size="medium"
            type="primary"
            style="width:100%;"
            @click.native.prevent="handleLogin"
          >
            <span v-if="!loading">登 录</span>
            <span v-else>登 录 中...</span>
          </el-button>
          <div style="float: right;" v-if="register">
            <router-link class="link-type" :to="'/register'">立即注册</router-link>
          </div>
        </el-form-item>
      </el-form>
      <div class="el-login-footer">
        <span>{{ footerContent }}</span>
      </div>
    </div>
  </div>
</template>

<script>
import { getCodeImg } from "@/api/login"
import Cookies from "js-cookie"
import { encrypt, decrypt } from '@/utils/jsencrypt'
import defaultSettings from '@/settings'

export default {
  name: "Login",
  data() {
    return {
      title: process.env.VUE_APP_TITLE,
      footerContent: defaultSettings.footerContent,
      codeUrl: "",
      loginForm: {
        username: "admin",
        password: "admin123",
        rememberMe: false,
        code: "",
        uuid: ""
      },
      loginRules: {
        username: [
          { required: true, trigger: "blur", message: "请输入您的账号" }
        ],
        password: [
          { required: true, trigger: "blur", message: "请输入您的密码" }
        ],
        code: [{ required: true, trigger: "change", message: "请输入验证码" }]
      },
      loading: false,
      captchaEnabled: true,
      register: false,
      redirect: undefined
    }
  },
  watch: {
    $route: {
      handler: function(route) {
        this.redirect = route.query && route.query.redirect
      },
      immediate: true
    }
  },
  created() {
    this.getCode()
    this.getCookie()
  },
  methods: {
    getCode() {
      getCodeImg().then(res => {
        this.captchaEnabled = res.captchaEnabled === undefined ? true : res.captchaEnabled
        if (this.captchaEnabled) {
          this.codeUrl = "data:image/gif;base64," + res.img
          this.loginForm.uuid = res.uuid
        }
      })
    },
    getCookie() {
      const username = Cookies.get("username")
      const password = Cookies.get("password")
      const rememberMe = Cookies.get('rememberMe')
      this.loginForm = {
        username: username === undefined ? this.loginForm.username : username,
        password: password === undefined ? this.loginForm.password : decrypt(password),
        rememberMe: rememberMe === undefined ? false : Boolean(rememberMe)
      }
    },
    handleLogin() {
      this.$refs.loginForm.validate(valid => {
        if (valid) {
          this.loading = true
          if (this.loginForm.rememberMe) {
            Cookies.set("username", this.loginForm.username, { expires: 30 })
            Cookies.set("password", encrypt(this.loginForm.password), { expires: 30 })
            Cookies.set('rememberMe', this.loginForm.rememberMe, { expires: 30 })
          } else {
            Cookies.remove("username")
            Cookies.remove("password")
            Cookies.remove('rememberMe')
          }
          this.$store.dispatch("Login", this.loginForm).then(() => {
            this.$router.push({ path: this.redirect || "/" }).catch(()=>{})
          }).catch(() => {
            this.loading = false
            if (this.captchaEnabled) {
              this.getCode()
            }
          })
        }
      })
    }
  }
}
</script>

<style rel="stylesheet/scss" lang="scss" scoped>
.login {
  display: flex;
  height: 100%;
  background: var(--ef-paper, #f4f4f2);
  position: relative;
}

/* 顶部三色条（页面开始，只此一处） */
.ef-tri-strip {
  position: absolute;
  top: 0; left: 0; right: 0;
  height: 3px;
  background: linear-gradient(90deg, #ff00f0 0 33.4%, var(--ef-signal, #fffa00) 33.4% 66.7%, #00ffa2 66.7% 100%);
  transform-origin: left;
  animation: ef-strip 0.6s var(--ef-ease, ease) both;
}
@keyframes ef-strip {
  from { transform: scaleX(0); }
  to { transform: scaleX(1); }
}

/* 左侧展示区：纸底 + 宽体字标（实心+空心），无渐变无发光 */
.login-left {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  overflow: hidden;
}

.login-banner {
  max-width: 520px;
  padding: 40px;
  color: var(--ef-ink, #161616);
  animation: ef-come 0.36s var(--ef-snap, ease) both;
}
@keyframes ef-come {
  from { opacity: 0; transform: translateY(14px); }
  to { opacity: 1; transform: none; }
}

.ef-field {
  display: flex;
  flex-wrap: wrap;
  gap: 0 0.9em;
  font-family: 'Saira', sans-serif;
  font-stretch: 112%;
  font-variant-numeric: tabular-nums;
  font-size: 13px;
  color: var(--ef-ink-2, #5c5c5c);
  margin-bottom: 28px;
}
.ef-field > * + *::before { content: "│"; margin-right: 0.9em; opacity: 0.45; }

.ef-wordmark {
  font-family: 'Saira', sans-serif;
  font-stretch: 125%;
  font-weight: 800;
  font-size: clamp(3rem, 6vw, 5.5rem);
  line-height: 0.95;
  margin: 0 0 12px;
  .hollow {
    display: block;
    font-size: 0.48em;
    color: transparent;
    -webkit-text-stroke: 2px var(--ef-ink, #161616);
  }
}

.banner-slogan {
  display: inline-block;
  background: var(--ef-signal, #fffa00);
  color: var(--ef-on-signal, #161616);
  font-weight: 700;
  font-size: 22px;
  padding: 0.05em 0.5em;
  margin: 0 0 20px;
}

.banner-desc {
  font-size: 14px;
  line-height: 2;
  color: var(--ef-ink-2, #5c5c5c);
  margin-bottom: 40px;
}

.banner-features {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1px;
  background: var(--ef-rule, #d9d9d6);
  border: 1px solid var(--ef-rule, #d9d9d6);

  .feature-item {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 14px 20px;
    background: var(--ef-panel, #fff);
    transition: background 0.2s var(--ef-ease, ease);

    &:hover { background: var(--ef-chip, #e4e4e0); }

    .no {
      font-family: 'Saira', sans-serif;
      font-stretch: 125%;
      font-variant-numeric: tabular-nums;
      font-weight: 700;
      color: var(--ef-ink, #161616);
      background: var(--ef-signal, #fffa00);
      color: var(--ef-on-signal, #161616);
      padding: 0 0.4em;
    }

    span:last-child { font-size: 14px; font-weight: 700; }
  }
}

/* 右侧登录表单：白板 + 顶边粗墨页签 + 朝中心切角 */
.login-right {
  width: 480px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: var(--ef-panel, #fff);
  border-left: 1px solid var(--ef-rule, #d9d9d6);
  flex-shrink: 0;
}

.login-header { margin-bottom: 30px; }

.ef-pair {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.ef-eyebrow {
  font-family: 'Saira', sans-serif;
  font-stretch: 125%;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: var(--ef-ink-2, #5c5c5c);
}

.title {
  margin: 0;
  color: var(--ef-ink, #161616);
  font-size: 22px;
  font-weight: 700;
}

.login-form {
  background: var(--ef-panel, #fff);
  width: 400px;
  padding: 25px 25px 5px 25px;
  z-index: 1;
  .el-input {
    height: 38px;
    input {
      height: 38px;
    }
  }
  .input-icon {
    height: 39px;
    width: 14px;
    margin-left: 2px;
  }
}
.login-code {
  width: 33%;
  height: 38px;
  float: right;
  img {
    cursor: pointer;
    vertical-align: middle;
  }
}
.el-login-footer {
  height: 40px;
  line-height: 40px;
  position: fixed;
  bottom: 0;
  width: 480px;
  text-align: center;
  color: var(--ef-ink-2, #5c5c5c);
  font-family: 'Saira', 'Noto Sans SC', sans-serif;
  font-size: 12px;
  letter-spacing: 0.1em;
}
.login-code-img {
  height: 38px;
}

/* 响应式适配 */
@media (max-width: 1024px) {
  .login-left {
    display: none;
  }
  .login-right {
    width: 100%;
  }
  .el-login-footer {
    width: 100%;
  }
}
</style>
