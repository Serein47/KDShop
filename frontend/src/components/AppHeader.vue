<!-- AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md -->
<script setup lang="ts">
import { ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { useCartStore } from '@/stores/cart'
import { useAuthStore } from '@/stores/auth'

const cart = useCartStore()
const auth = useAuthStore()

const router = useRouter()
const keyword = ref('')
const merchantOpen = ref(false)

function search() {
  if (!keyword.value.trim()) return
  router.push({ path: '/products', query: { keyword: keyword.value.trim() } })
}
</script>

<template>
  <div class="promo">
    <div class="container promo__inner">
      <span>满 ¥99 包邮</span>
      <i />
      <span>新人立减 ¥10</span>
      <i />
      <span>定制商品支持工期保障，超时自动赔付</span>
      <RouterLink to="/help" class="promo__help">帮助 / 客服</RouterLink>
    </div>
  </div>

  <header class="head">
    <div class="container head__inner">
      <RouterLink to="/" class="brand">
        <span class="brand__mark">KD</span>
        <span class="brand__text">好物商城</span>
      </RouterLink>

      <nav class="nav">
        <RouterLink to="/products" class="nav__plain">全部商品</RouterLink>
        <a href="/#craft" class="nav__accent">手作专区</a>
        <RouterLink to="/favorites" class="nav__pill">♡ 收藏夹</RouterLink>
        <RouterLink v-if="auth.user" to="/coupons" class="nav__pill">优惠券</RouterLink>
        <a href="/#about" class="nav__plain">关于</a>
      </nav>

      <RouterLink to="/cart" class="cart-link">
        购物车
        <span v-if="cart.count" class="cart-badge">{{ cart.count }}</span>
      </RouterLink>

      <RouterLink v-if="auth.user && !auth.hasRole('MERCHANT')" to="/merchant/apply" class="merchant-link">商家入驻</RouterLink>
      <div v-if="auth.hasRole('MERCHANT')" class="merchant-menu" @mouseenter="merchantOpen = true" @mouseleave="merchantOpen = false">
        <button class="merchant-link" :aria-expanded="merchantOpen" @click="merchantOpen = !merchantOpen">商家中心 ▾</button>
        <div v-if="merchantOpen" class="merchant-menu__list">
          <RouterLink to="/merchant/shop" @click="merchantOpen = false">店铺概览</RouterLink>
          <RouterLink to="/merchant/products" @click="merchantOpen = false">商品管理</RouterLink>
          <RouterLink to="/merchant/orders" @click="merchantOpen = false">本店订单</RouterLink>
          <RouterLink to="/merchant/after-sales" @click="merchantOpen = false">售后处理</RouterLink>
          <RouterLink to="/merchant/refunds" @click="merchantOpen = false">退款处理</RouterLink>
          <RouterLink to="/merchant/settlements" @click="merchantOpen = false">结算单</RouterLink>
        </div>
      </div>
      <RouterLink v-if="auth.hasRole('ADMIN')" to="/admin" class="merchant-link">平台后台</RouterLink>

      <div class="auth">
        <RouterLink v-if="!auth.user" to="/login" class="login-link">登录</RouterLink>
        <template v-else>
          <RouterLink to="/orders" class="order-link">我的订单</RouterLink>
          <RouterLink to="/after-sales" class="order-link">售后</RouterLink>
          <RouterLink to="/account" class="nick">{{ auth.user.nickname }}</RouterLink>
          <button class="logout" @click="auth.logout()">退出</button>
        </template>
      </div>

      <form class="search" @submit.prevent="search">
        <svg viewBox="0 0 24 24" width="16" height="16" aria-hidden="true">
          <circle cx="11" cy="11" r="7" fill="none" stroke="currentColor" stroke-width="2" />
          <path d="M16.5 16.5 21 21" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
        </svg>
        <input v-model="keyword" type="search" placeholder="搜一件商品" aria-label="搜索商品" />
      </form>
    </div>
  </header>
</template>

<style scoped>
.promo {
  background: var(--forest);
  color: #efe6d6;
  font-size: 12px;
  letter-spacing: 0.06em;
}
.merchant-menu { position: relative; }
.merchant-menu > .merchant-link { background: none; border: 0; cursor: pointer; font: inherit; }
.merchant-menu__list {
  position: absolute;
  top: 100%;
  right: 0;
  margin-top: 8px;
  background: #fff;
  border-radius: 12px;
  box-shadow: var(--shadow);
  padding: 6px;
  display: grid;
  min-width: 132px;
  z-index: 60;
}
.merchant-menu__list a {
  padding: 8px 12px;
  border-radius: 8px;
  font-size: 13px;
  color: var(--ink);
  white-space: nowrap;
}
.merchant-menu__list a:hover { background: var(--rust-soft); color: var(--rust); }
.promo__help { margin-left: auto; color: #efe6d6; text-decoration: underline; text-underline-offset: 3px; }
.promo__help:hover { color: #fff; }
.promo__inner {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 14px;
  height: 34px;
}
.promo i { width: 3px; height: 3px; border-radius: 50%; background: rgba(255,255,255,.45); }

.head {
  position: sticky;
  top: 0;
  z-index: 20;
  background: rgba(250, 246, 239, 0.9);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid var(--line);
}
.head__inner { display: flex; align-items: center; gap: 30px; height: 70px; }
.brand { display: flex; align-items: center; gap: 10px; }
.brand__mark {
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  border-radius: 12px;
  background: var(--rust);
  color: #fff;
  font-family: var(--serif);
  font-size: 14px;
  box-shadow: 0 6px 14px rgba(217,72,15,.28);
}
.brand__text { white-space: nowrap; font-family: var(--serif); font-size: 17px; letter-spacing: 0.1em; }
.nav { display: flex; gap: 16px; font-size: 13px; color: var(--ink-soft); white-space: nowrap; }
.nav a { position: relative; padding: 6px 0; }
.nav a::after {
  content: "";
  position: absolute;
  left: 0; right: 0; bottom: 0;
  height: 2px;
  background: var(--rust);
  transform: scaleX(0);
  transition: transform .18s ease;
}
.nav a:hover { color: var(--ink); }
.nav__pill { border: 1px solid var(--line); border-radius: 999px; padding: 5px 12px !important; font-size: 13px; }
.nav__pill:hover { border-color: var(--rust); color: var(--rust) !important; }
.nav__accent { color: var(--rust); }
.nav__accent::before { content: ""; display: inline-block; width: 5px; height: 5px; border-radius: 50%; background: var(--rust); margin-right: 6px; vertical-align: 2px; }
.nav__plain { color: var(--muted); }
.nav a:hover::after { transform: scaleX(1); }

.cart-link { white-space: nowrap;
  position: relative;
  margin-left: auto;
  font-size: 14px;
  color: var(--ink-soft);
  padding: 6px 10px;
  border-radius: 999px;
}
.cart-link:hover { color: var(--rust); }
.cart-badge {
  position: absolute;
  top: -4px;
  right: -8px;
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 999px;
  background: var(--rust);
  color: #fff;
  font-size: 11px;
  line-height: 18px;
  text-align: center;
}
.merchant-link { font-size: 12px; color: var(--muted); padding: 5px 8px; border-radius: 999px; white-space: nowrap; }
.merchant-link:hover { color: var(--rust); }
.auth { display: flex; align-items: center; gap: 8px; font-size: 12px; color: var(--muted); white-space: nowrap; }
.login-link { padding: 6px 14px; border: 1px solid var(--line); border-radius: 999px; color: var(--ink-soft); }
.login-link:hover { border-color: var(--rust); color: var(--rust); }
.nick { color: var(--ink-soft); text-decoration: none; }
.nick:hover { color: var(--rust); }
.order-link { color: var(--ink-soft); padding: 6px 4px; }
.order-link:hover { color: var(--rust); }
.logout { border: 0; background: none; color: var(--muted); cursor: pointer; font-size: 12px; }
.logout:hover { color: var(--rust); }
.search {
  margin-left: 8px;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: #fff;
  color: var(--muted);
  transition: border-color .18s, box-shadow .18s;
}
.search:focus-within {
  border-color: var(--rust);
  box-shadow: 0 0 0 3px var(--rust-soft);
}
.search input {
  border: 0;
  outline: 0;
  width: 180px;
  font-size: 13px;
  background: transparent;
  color: var(--ink);
}
@media (max-width: 900px) {
  .nav { display: none; }
  .search input { width: 120px; }
  .promo__inner span:last-child { display: none; }
}
</style>
