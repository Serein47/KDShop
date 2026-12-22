<!-- AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md -->
<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createAddress, fetchAddresses, fetchPreview, type Address, type CheckoutPreview } from '@/api/checkout'
import { createOrder } from '@/api/order'
import { createPayment } from '@/api/payment'
import { useCartStore } from '@/stores/cart'
import { yuan } from '@/api/catalog'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const cart = useCartStore()
const router = useRouter()

const preview = ref<CheckoutPreview | null>(null)
const addresses = ref<Address[]>([])
const addressId = ref<number | undefined>()
const couponId = ref<number | undefined>()
const loading = ref(true)
const showForm = ref(false)
const form = ref({ receiver: '', phone: '', province: '', city: '', district: '', detail: '' })
const submitting = ref(false)
const flawAck = ref(false)
const isGift = ref(false)
const giftWrap = ref(false)
const giftMessage = ref('')
const buyNowItems = ref<{ skuId: number; quantity: number; options?: { optionId: number; value: string }[] }[] | null>(null)

const needsFlawAck = computed(() =>
  (preview.value?.subOrders ?? []).some((sub) => sub.items.some((line) => line.requiresFlawAck)),
)

const flawNotes = computed(() => {
  const notes = new Set<string>()
  for (const sub of preview.value?.subOrders ?? []) {
    for (const line of sub.items) {
      if (line.requiresFlawAck && line.flawNote) notes.add(line.flawNote)
    }
  }
  return [...notes]
})

/**
 * HTTP 环境（非 localhost）不是安全上下文，crypto.randomUUID 不存在，
 * 直接用会抛 TypeError，表现就是「下单失败」且没有任何请求发出。
 */
function idempotencyKey(): string {
  const c = globalThis.crypto as Crypto | undefined
  if (c && typeof c.randomUUID === 'function') return c.randomUUID()
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (ch) => {
    const r = (Math.random() * 16) | 0
    const v = ch === 'x' ? r : (r & 0x3) | 0x8
    return v.toString(16)
  })
}

const selectedCoupon = computed(() => preview.value?.coupons.usable.find((c) => c.couponId === couponId.value))
const isPreorder = computed(() => !!preview.value && preview.value.summary.orderType !== 'NORMAL')
const depositLabel = computed(() => (preview.value?.summary.orderType === 'CUSTOM' ? '定制' : '预售'))

async function load(preserve = true) {
  loading.value = true
  try {
    preview.value = await fetchPreview({
      addressId: preserve ? addressId.value : undefined,
      couponId: couponId.value,
      items: buyNowItems.value ?? undefined,
    })
  } catch (e: any) {
    if (e?.response?.data?.code === 40003) {
      ElMessage.warning('购物车是空的')
      router.push('/cart')
      return
    }
    ElMessage.error(e?.response?.data?.message || '结算信息加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  if (!auth.ready) await auth.fetchMe()
  if (!auth.user) {
    router.push({ path: '/login', query: { redirect: '/checkout' } })
    return
  }
  addresses.value = await fetchAddresses()
  addressId.value = addresses.value.find((a) => a.isDefault === 1)?.id ?? addresses.value[0]?.id
  const raw = sessionStorage.getItem('kdshop:buynow')
  if (raw) {
    try {
      buyNowItems.value = JSON.parse(raw).items ?? null
    } catch {
      buyNowItems.value = null
    }
  }
  await load()
})

watch([addressId, couponId], () => load())

async function goPay() {
  if (!created.value) return
  paying.value = true
  try {
    const payment = await createPayment(created.value.orderNo)
    router.push(payment.payUrl)
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '创建支付失败')
  } finally {
    paying.value = false
  }
}

async function submitAddress() {
  if (!form.value.receiver || !form.value.phone || !form.value.detail) {
    ElMessage.warning('请填写收货人、手机号与详细地址')
    return
  }
  submitting.value = true
  try {
    const created = await createAddress({ ...form.value, isDefault: !addresses.value.length })
    addresses.value = await fetchAddresses()
    addressId.value = created.id
    showForm.value = false
    form.value = { receiver: '', phone: '', province: '', city: '', district: '', detail: '' }
    ElMessage.success('地址已保存')
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  } finally {
    submitting.value = false
  }
}

const created = ref<{ orderNo: string; payAmount: number } | null>(null)
const paying = ref(false)

async function placeOrder() {
  if (!addressId.value || !preview.value) return
  if (needsFlawAck.value && !flawAck.value) {
    ElMessage.warning('请先确认商品的手作痕迹说明')
    return
  }
  submitting.value = true
  try {
    const result = await createOrder(
      {
        addressId: addressId.value,
        couponId: couponId.value,
        items: buyNowItems.value ?? undefined,
        flawAck: needsFlawAck.value ? true : undefined,
        isGift: isGift.value || undefined,
        giftWrap: isGift.value ? giftWrap.value : undefined,
        giftMessage: isGift.value && giftMessage.value.trim() ? giftMessage.value.trim() : undefined,
      },
      idempotencyKey(),
    )
    sessionStorage.removeItem('kdshop:buynow')
    buyNowItems.value = null
    created.value = { orderNo: result.orderNo, payAmount: result.payAmount }
    await cart.load()
    ElMessage.success('下单成功')
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '下单失败')
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="checkout container">
    <header class="head">
      <div>
        <p class="eyebrow">Checkout</p>
        <h1>确认订单</h1>
      </div>
      <RouterLink to="/cart" class="more">返回购物车</RouterLink>
    </header>

    <div v-if="loading" class="state">正在计算金额…</div>

    <div v-if="created" class="done">
      <p class="eyebrow">Order created</p>
      <h2>下单成功</h2>
      <p class="done__no">{{ created.orderNo }}</p>
      <p class="done__amount">本次应付 ¥{{ yuan(created.payAmount) }}</p>
      <p class="done__hint">
        {{ isPreorder ? '订单已生成，先支付定金，商家开始制作；尾款在发货前支付。' : '订单已生成，去支付即可完成流程。' }}
      </p>
      <button class="btn btn--solid" :disabled="paying" @click="goPay">
        {{ isPreorder ? '支付定金' : '去支付' }}
      </button>
      <RouterLink :to="`/orders/${created.orderNo}`" class="btn btn--ghost">查看订单</RouterLink>
      <RouterLink to="/products" class="btn btn--ghost">继续逛逛</RouterLink>
    </div>

    <div v-else-if="preview" class="layout">
      <div class="main">
        <section class="block">
          <div class="block__head">
            <h2>收货地址</h2>
            <button class="link" @click="showForm = !showForm">{{ showForm ? '取消' : '新增地址' }}</button>
          </div>

          <div v-if="showForm" class="form">
            <div class="form__row">
              <input v-model="form.receiver" placeholder="收货人" />
              <input v-model="form.phone" placeholder="手机号" />
            </div>
            <div class="form__row">
              <input v-model="form.province" placeholder="省" />
              <input v-model="form.city" placeholder="市" />
              <input v-model="form.district" placeholder="区/县" />
            </div>
            <input v-model="form.detail" placeholder="详细地址（街道、门牌号）" />
            <button class="btn btn--solid" :disabled="submitting" @click="submitAddress">保存地址</button>
          </div>

          <div class="addresses">
            <button
              v-for="addr in addresses"
              :key="addr.id"
              class="address"
              :class="{ on: addressId === addr.id }"
              @click="addressId = addr.id"
            >
              <strong>{{ addr.receiver }}</strong>
              <span>{{ addr.phone }}</span>
              <span>{{ addr.province }}{{ addr.city }}{{ addr.district }}{{ addr.detail }}</span>
              <em v-if="addr.isDefault === 1">默认</em>
            </button>
            <p v-if="!addresses.length" class="empty">还没有收货地址，先添加一个。</p>
          </div>
        </section>

        <section class="block">
          <div class="block__head">
            <h2>商品</h2>
            <span class="muted">{{ preview.subOrders.length }} 个包裹</span>
          </div>
          <div v-for="sub in preview.subOrders" :key="sub.merchantId" class="shop">
            <p class="shop__name">{{ sub.shopName }}</p>
            <div v-for="line in sub.items" :key="line.skuId" class="line">
              <span class="line__name">
                {{ line.name }}
                <em v-if="line.options.length">
                  {{ line.options.map((o) => `${o.name}：${o.value}`).join(' · ') }}
                </em>
              </span>
              <span class="line__spec">{{ Object.values(line.spec).join(' · ') || '标准规格' }}</span>
              <span class="line__qty">×{{ line.quantity }}</span>
              <span class="line__amount">¥{{ yuan(line.subtotal) }}</span>
            </div>
            <div class="shop__foot">
              <span>运费 ¥{{ yuan(sub.shippingFee) }}</span>
              <span v-if="sub.discount">优惠 −¥{{ yuan(sub.discount) }}</span>
              <span>小计 ¥{{ yuan(sub.payAmount) }}</span>
            </div>
          </div>
        </section>

        <section class="block gift">
          <div class="block__head">
            <h2>礼物选项</h2>
            <span class="muted">不影响金额与库存</span>
          </div>
          <label class="gift__check">
            <input v-model="isGift" type="checkbox" />
            这是一份礼物（可加礼物包装与贺卡）
          </label>
          <template v-if="isGift">
            <label class="gift__check">
              <input v-model="giftWrap" type="checkbox" />
              礼物包装
            </label>
            <label class="gift__msg">
              贺卡内容（{{ giftMessage.length }}/100）
              <textarea v-model="giftMessage" maxlength="100" rows="2"
                placeholder="写下想说的话，会随包裹一起寄出" />
            </label>
          </template>
        </section>

        <section v-if="needsFlawAck" class="block flaw">
          <div class="block__head">
            <h2>手作痕迹确认</h2>
            <span class="muted">必须确认后才能下单</span>
          </div>
          <p v-for="note in flawNotes" :key="note" class="flaw__note">{{ note }}</p>
          <label class="flaw__ack">
            <input v-model="flawAck" type="checkbox" />
            我已了解手作痕迹，接受商品可能与图片略有不同
          </label>
        </section>

        <section class="block">
          <div class="block__head">
            <h2>优惠券</h2>
            <span class="muted">共 {{ preview.coupons.usable.length }} 张可用</span>
          </div>
          <div class="coupons">
            <button class="coupon" :class="{ on: !couponId }" @click="couponId = undefined">不使用</button>
            <button
              v-for="coupon in preview.coupons.usable"
              :key="coupon.couponId"
              class="coupon"
              :class="{ on: couponId === coupon.couponId }"
              @click="couponId = coupon.couponId"
            >
              <strong>{{ coupon.name }}</strong>
              <span>{{ coupon.minAmount ? '满 ¥' + yuan(coupon.minAmount) + ' 可用' : '无门槛' }}</span>
            </button>
          </div>
          <p v-if="preview.coupons.unusable.length" class="muted small">
            {{ preview.coupons.unusable.length }} 张不可用（未达门槛或已过期）
          </p>
        </section>
      </div>

      <aside class="summary">
        <h2>订单金额</h2>
        <div class="row"><span>商品金额</span><span>¥{{ yuan(preview.summary.goodsAmount) }}</span></div>
        <div class="row"><span>运费</span><span>¥{{ yuan(preview.summary.shippingFee) }}</span></div>
        <div class="row"><span>优惠{{ selectedCoupon ? '（' + selectedCoupon.name + '）' : '' }}</span>
          <span>−¥{{ yuan(preview.summary.discount) }}</span>
        </div>
        <div class="row total"><span>合计</span><strong>¥{{ yuan(preview.summary.payAmount) }}</strong></div>
        <template v-if="isPreorder">
          <div class="row deposit"><span>{{ depositLabel }}定金（本次支付）</span>
            <span>¥{{ yuan(preview.summary.deposit) }}</span>
          </div>
          <div class="row"><span>尾款（发货前支付）</span><span>¥{{ yuan(preview.summary.balance) }}</span></div>
        </template>

        <button class="btn btn--solid submit"
          :disabled="!addressId || submitting || (needsFlawAck && !flawAck)" @click="placeOrder">
          {{ submitting ? '提交中…' : addressId ? (isPreorder ? '提交并支付定金' : '提交订单') : '请选择收货地址' }}
        </button>
        <p class="hint">
          {{ isPreorder
            ? '预售/定制商品提交后锁定库存与优惠券，本次只支付定金；尾款金额 = 合计 − 定金。'
            : '提交后会锁定库存并占用优惠券；支付在下一版开放。' }}
        </p>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.checkout { padding-top: 48px; }
.head { display: flex; justify-content: space-between; align-items: flex-end; margin-bottom: 28px; }
.head h1 { font-size: 34px; margin-top: 4px; }
.more { font-size: 13px; color: var(--muted); }
.more:hover { color: var(--rust); }

.layout { display: grid; grid-template-columns: 1fr 340px; gap: 32px; align-items: start; }
.block { background: #fff; border-radius: 18px; padding: 22px 24px; box-shadow: var(--shadow-sm); margin-bottom: 18px; }
.block__head { display: flex; justify-content: space-between; align-items: baseline; margin-bottom: 16px; }
.block__head h2 { font-size: 18px; }
.link { border: 0; background: none; color: var(--rust); font-size: 13px; cursor: pointer; }
.muted { color: var(--muted); font-size: 12px; }

.form { display: grid; gap: 10px; margin-bottom: 16px; }
.form__row { display: grid; grid-template-columns: 1fr 1fr 1fr; gap: 10px; }
.form input { padding: 10px 12px; border: 1px solid var(--line); border-radius: 10px; font-size: 14px; }
.form input:focus { outline: none; border-color: var(--rust); box-shadow: 0 0 0 3px var(--rust-soft); }
.form .btn { justify-self: start; }

.addresses { display: grid; gap: 10px; }
.address {
  display: grid;
  grid-template-columns: auto auto 1fr auto;
  gap: 10px;
  align-items: baseline;
  text-align: left;
  padding: 14px 16px;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: none;
  cursor: pointer;
  font-size: 13px;
  color: var(--ink-soft);
}
.address.on { border-color: var(--rust); box-shadow: 0 0 0 3px var(--rust-soft); }
.address strong { font-size: 15px; color: var(--ink); }
.address em { font-style: normal; font-size: 11px; color: var(--rust); border: 1px solid var(--rust); border-radius: 999px; padding: 1px 8px; }
.empty { color: var(--muted); font-size: 13px; }

.shop { border-top: 1px dashed var(--line); padding-top: 14px; margin-top: 14px; }
.shop:first-of-type { border-top: 0; margin-top: 0; padding-top: 0; }
.shop__name { margin: 0 0 8px; font-size: 14px; color: var(--ink-soft); }
.line { display: grid; grid-template-columns: 1fr auto auto auto; gap: 14px; font-size: 13px; padding: 6px 0; }
.line__spec { color: var(--muted); }
.line__name em { display: block; font-style: normal; font-size: 11px; color: var(--rust); margin-top: 2px; }
.line__qty { color: var(--muted); }
.line__amount { color: var(--ink); }
.shop__foot { display: flex; gap: 18px; justify-content: flex-end; font-size: 12px; color: var(--muted); border-top: 1px dashed var(--line); margin-top: 8px; padding-top: 8px; }

.coupons { display: flex; flex-wrap: wrap; gap: 10px; }
.coupon {
  display: grid;
  gap: 2px;
  padding: 12px 16px;
  border: 1px dashed var(--line);
  border-radius: 12px;
  background: none;
  text-align: left;
  cursor: pointer;
  font-size: 12px;
  color: var(--muted);
}
.coupon strong { color: var(--ink); font-size: 14px; }
.coupon.on { border-style: solid; border-color: var(--rust); background: var(--rust-soft); }
.small { font-size: 12px; }

.summary {
  position: sticky;
  top: 96px;
  background: #fff;
  border-radius: 18px;
  padding: 22px 24px;
  box-shadow: var(--shadow);
}
.summary h2 { font-size: 18px; margin-bottom: 16px; }
.row { display: flex; justify-content: space-between; font-size: 13px; color: var(--muted); padding: 7px 0; }
.row.total { border-top: 1px solid var(--line); margin-top: 8px; padding-top: 14px; color: var(--ink); align-items: baseline; }
.row.total strong { font-size: 26px; color: var(--rust); }
.row.deposit { color: var(--ink); padding-top: 12px; }
.row.deposit span:last-child { color: var(--rust); font-weight: 600; }
.flaw { border-left: 3px solid var(--rust); }
.flaw__note { font-size: 13px; color: var(--ink-soft); line-height: 1.8; margin: 0 0 8px; }
.flaw__ack { display: flex; gap: 8px; align-items: flex-start; font-size: 13px; color: var(--ink); cursor: pointer; }
.flaw__ack input { margin-top: 3px; }
.gift__check { display: flex; gap: 8px; align-items: center; font-size: 13px; color: var(--ink); cursor: pointer; margin-bottom: 8px; }
.gift__msg { display: grid; gap: 6px; font-size: 12px; color: var(--muted); }
.gift__msg textarea {
  padding: 10px 12px; border: 1px solid var(--line); border-radius: 10px;
  font-family: inherit; font-size: 14px; resize: vertical;
}
.submit { width: 100%; justify-content: center; margin-top: 18px; }
.hint { font-size: 11px; color: var(--muted); margin-top: 10px; line-height: 1.6; }
.state { padding: 90px 0; text-align: center; color: var(--muted); }
.done {
  max-width: 520px;
  margin: 40px auto;
  padding: 48px 32px;
  background: #fff;
  border-radius: 22px;
  box-shadow: var(--shadow);
  text-align: center;
}
.done h2 { font-size: 28px; margin: 8px 0 12px; }
.done__no { font-family: var(--serif); font-size: 18px; letter-spacing: 0.04em; margin: 0 0 6px; }
.done__amount { color: var(--rust); font-size: 22px; font-weight: 700; margin: 0 0 6px; }
.done__hint { color: var(--muted); font-size: 13px; margin: 0 0 22px; }
@media (max-width: 900px) {
  .layout { grid-template-columns: 1fr; }
  .summary { position: static; }
  .form__row { grid-template-columns: 1fr; }
}
</style>
