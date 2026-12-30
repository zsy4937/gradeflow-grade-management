<script setup>
import { auth } from '../stores/auth'
const home = () => auth.isLoggedIn ? auth.homePath() : '/login'
</script>
<template><div style="min-height:100vh;display:grid;place-items:center;text-align:center;padding:24px;background:radial-gradient(circle at 50% 30%,#e6edff,transparent 55%),#f3f5fa"><div><div style="font:500 100px/1 Georgia,serif;color:#3156d9;letter-spacing:-.07em">404<span style="color:#b9c8f3">.</span></div><h1 style="font-size:25px;margin:22px 0 8px">这一页，不在课程表里</h1><p style="color:var(--muted);margin-bottom:24px">你访问的页面不存在或已被移动，回到首页继续吧。</p><router-link :to="home()" class="btn btn-primary">返回首页</router-link></div></div></template>
