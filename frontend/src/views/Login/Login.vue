<template>
  <div
    :class="prefixCls"
    class="relative min-h-[100dvh] w-full overflow-y-auto px-10px sm:px-20px"
  >
    <div class="mx-auto flex min-h-[100dvh] w-full">
      <!-- 左栏：品牌叙事区（>=1280px 显示） -->
      <div :class="`${prefixCls}__left relative flex-1 overflow-x-hidden lt-xl:hidden`">
        <!-- 悬浮装饰卡片：纯视觉，不参与可访问性树与交互 -->
        <div class="df-login-deco" aria-hidden="true">
          <div class="df-login-float-card df-login-float-card--1">
            <i class="df-login-bar df-login-bar--title"></i>
            <i class="df-login-bar df-login-bar--a"></i>
            <i class="df-login-bar df-login-bar--b"></i>
            <i class="df-login-bar df-login-bar--c"></i>
          </div>
          <div class="df-login-float-card df-login-float-card--2">
            <i class="df-login-bar df-login-bar--title"></i>
            <i class="df-login-bar df-login-bar--a"></i>
            <i class="df-login-bar df-login-bar--b"></i>
          </div>
          <div class="df-login-float-card df-login-float-card--3">
            <i class="df-login-bar df-login-bar--title"></i>
            <i class="df-login-bar df-login-bar--a"></i>
            <i class="df-login-bar df-login-bar--b"></i>
            <i class="df-login-bar df-login-bar--c"></i>
          </div>
        </div>

        <div class="relative z-2 flex min-h-[100dvh] flex-col p-30px">
          <!-- 品牌锁口：旁有系统名，Logo 为装饰性 -->
          <div class="relative flex items-center gap-10px text-white">
            <img alt="" class="h-48px w-48px" src="@/assets/imgs/logo.svg" />
            <div class="flex flex-col">
              <span class="text-20px font-600 leading-tight">
                {{ underlineToHump(appStore.getTitle) }}
              </span>
              <span class="df-login-eyebrow">LOW-CODE FORM PLATFORM</span>
            </div>
          </div>

          <!-- 品牌文案 -->
          <Transition appear name="df-login-fade">
            <div class="relative flex flex-1 items-center py-40px">
              <div class="max-w-520px">
                <h1 class="df-login-headline">
                  让表单有<span class="df-login-accent">结构</span>，让场景有秩序。
                </h1>
                <p class="df-login-subtitle">
                  以可视化方式搭建表单，用场景字典统一数据语言，让每一个业务流程都清晰、可控、可复用。
                </p>
                <div class="mt-28px flex flex-wrap gap-10px">
                  <span class="df-login-pill"><i></i>可视化表单</span>
                  <span class="df-login-pill"><i></i>场景字典</span>
                  <span class="df-login-pill"><i></i>流程引擎</span>
                </div>
              </div>
            </div>
          </Transition>

          <!-- 页脚 -->
          <div class="df-login-footer">© 2026 通用管理系统</div>
        </div>
      </div>

      <!-- 右栏：认证区 -->
      <div
        :class="`${prefixCls}__right relative flex-1 p-30px lt-sm:p-10px`"
        style="color: var(--el-text-color-primary)"
      >
        <!-- 顶部工具行：窄屏展示品牌锁口 -->
        <div class="flex items-center justify-between at-xl:justify-end at-2xl:justify-end">
          <div class="flex items-center gap-8px at-xl:hidden at-2xl:hidden">
            <img
              alt="通用管理系统"
              class="h-40px w-40px"
              src="@/assets/imgs/logo.svg"
            />
            <span class="text-18px font-600 lt-sm:text-16px">
              {{ underlineToHump(appStore.getTitle) }}
            </span>
          </div>
          <div class="flex h-48px items-center justify-end gap-10px">
            <ThemeSwitch />
            <LocaleDropdown />
          </div>
        </div>

        <!-- 表单卡片外壳：全断点统一 -->
        <div class="flex min-h-[calc(100dvh-108px)] items-center justify-center py-24px">
          <Transition appear name="df-login-fade">
            <div class="df-login-card">
              <!-- 账号登录 -->
              <LoginForm class="m-auto h-auto" />
              <!-- 手机登录 -->
              <MobileForm class="m-auto h-auto" />
              <!-- 二维码登录 -->
              <QrCodeForm class="m-auto h-auto" />
              <!-- 注册 -->
              <RegisterForm class="m-auto h-auto" />
              <!-- 三方登录 -->
              <SSOLoginVue class="m-auto h-auto" />
              <!-- 忘记密码 -->
              <ForgetPasswordForm class="m-auto h-auto" />
            </div>
          </Transition>
        </div>
      </div>
    </div>
  </div>
</template>
<script lang="ts" setup>
import { underlineToHump } from '@/utils'

import { useDesign } from '@/hooks/web/useDesign'
import { useAppStore } from '@/store/modules/app'
import { ThemeSwitch } from '@/layout/components/ThemeSwitch'
import { LocaleDropdown } from '@/layout/components/LocaleDropdown'

import {
  LoginForm,
  MobileForm,
  QrCodeForm,
  RegisterForm,
  SSOLoginVue,
  ForgetPasswordForm
} from './components'

defineOptions({ name: 'Login' })

const appStore = useAppStore()
const { getPrefixCls } = useDesign()
const prefixCls = getPrefixCls('login')
</script>

<style lang="scss" scoped>
$prefix-cls: #{$namespace}-login;

.#{$prefix-cls} {
  overflow-y: auto;

  &__left {
    background: linear-gradient(
      150deg,
      var(--login-left-bg-start) 0%,
      #112a52 55%,
      var(--login-left-bg-end) 100%
    );

    /* 右上光晕 */
    &::before {
      position: absolute;
      inset: 0;
      z-index: 0;
      background: radial-gradient(600px 400px at 78% 18%, var(--login-left-glow), transparent 70%);
      content: '';
      pointer-events: none;
    }

    /* 40px 网格细线，径向淡出 */
    &::after {
      position: absolute;
      inset: 0;
      z-index: 0;
      background-image:
        linear-gradient(to right, rgba(255, 255, 255, 0.045) 1px, transparent 1px),
        linear-gradient(to bottom, rgba(255, 255, 255, 0.045) 1px, transparent 1px);
      background-size: 40px 40px;
      content: '';
      mask-image: radial-gradient(ellipse at 42% 42%, #000 18%, transparent 78%);
      -webkit-mask-image: radial-gradient(ellipse at 42% 42%, #000 18%, transparent 78%);
      pointer-events: none;
    }
  }

  &__right {
    background: var(--login-right-bg);
  }
}

.dark .#{$prefix-cls}__right {
  background: var(--login-bg-color);
}

/* ---------- 左栏品牌叙事 ---------- */
.df-login-eyebrow {
  margin-top: 6px;
  color: rgba(255, 255, 255, 0.45);
  font-size: 11px;
  font-weight: 500;
  letter-spacing: 0.18em;
}

.df-login-headline {
  color: #fff;
  font-size: clamp(28px, 2.6vw, 40px);
  font-weight: 600;
  line-height: 1.35;
  letter-spacing: 0.01em;
}

.df-login-accent {
  color: var(--login-left-accent);
}

.df-login-subtitle {
  max-width: 380px;
  margin-top: 20px;
  color: var(--login-left-muted);
  font-size: 15px;
  line-height: 1.8;
}

.df-login-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  border: 1px solid rgba(255, 255, 255, 0.16);
  border-radius: 999px;
  color: #fff;
  font-size: 12px;
  line-height: 1.4;

  i {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background: var(--login-left-accent);
    box-shadow: 0 0 8px var(--login-left-accent);
  }
}

.df-login-footer {
  padding-top: 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
  color: rgba(255, 255, 255, 0.35);
  font-size: 12px;
}

/* ---------- 悬浮装饰卡片 ---------- */
.df-login-deco {
  position: absolute;
  inset: 0;
  z-index: 1;
  overflow: hidden;
  pointer-events: none;
}

.df-login-float-card {
  position: absolute;
  display: flex;
  width: 176px;
  flex-direction: column;
  gap: 9px;
  padding: 14px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.05);
  backdrop-filter: blur(8px);
  box-shadow: 0 18px 40px rgba(2, 12, 30, 0.22);
  animation: df-login-float 6s ease-in-out infinite;
  will-change: transform;

  &--1 {
    top: 16%;
    right: 7%;
    transform: rotate(-5deg);
  }

  &--2 {
    top: 43%;
    right: 15%;
    width: 150px;
    animation-delay: 0.6s;
    transform: rotate(4deg);
  }

  &--3 {
    right: 6%;
    bottom: 20%;
    width: 164px;
    animation-delay: 1.2s;
    transform: rotate(-3deg);
  }
}

.df-login-bar {
  display: block;
  height: 5px;
  border-radius: 3px;
  background: rgba(255, 255, 255, 0.34);

  &--title {
    width: 58%;
    height: 7px;
    background: rgba(255, 255, 255, 0.6);
  }

  &--a {
    width: 88%;
  }

  &--b {
    width: 70%;
    background: rgba(255, 255, 255, 0.22);
  }

  &--c {
    width: 42%;
    background: var(--login-left-accent);
  }
}

@keyframes df-login-float {
  0%,
  100% {
    translate: 0 0;
  }

  50% {
    translate: 0 -6px;
  }
}

/* ---------- 右栏认证卡片 ---------- */
.df-login-card {
  position: relative;
  width: 100%;
  max-width: 440px;
  padding: 32px 36px;
  border: 1px solid var(--login-card-border);
  border-radius: var(--login-card-radius);
  background: var(--login-card-bg);
  box-shadow:
    var(--login-card-shadow),
    0 2px 8px rgba(16, 42, 86, 0.04);

  /* 顶部蓝青渐变条 */
  &::before {
    position: absolute;
    top: 0;
    right: 0;
    left: 0;
    z-index: 2;
    height: 3px;
    border-radius: var(--login-card-radius) var(--login-card-radius) 0 0;
    background: linear-gradient(90deg, #3b6df6, #16a394);
    content: '';
  }
}

.dark .df-login-card {
  border-color: rgba(255, 255, 255, 0.08);
  background: #16233a;
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.28);
}

@media (max-width: 639px) {
  .df-login-card {
    width: calc(100% - 32px);
    padding: 24px 20px;
    border-radius: 12px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .df-login-float-card {
    animation: none;
    will-change: auto;
  }

  .#{$prefix-cls} *,
  .#{$prefix-cls} *::before,
  .#{$prefix-cls} *::after {
    scroll-behavior: auto !important;
    transition-duration: 100ms !important;
  }
}
</style>

<style lang="scss">
/* 入场动效：300ms fade + translateY(8px)，替代 animate__bounceIn* */
.df-login-fade-enter-active {
  transition:
    opacity 300ms cubic-bezier(0.22, 1, 0.36, 1),
    transform 300ms cubic-bezier(0.22, 1, 0.36, 1);
}

.df-login-fade-enter-from {
  opacity: 0;
  transform: translateY(8px);
}

@media (prefers-reduced-motion: reduce) {
  .df-login-fade-enter-active {
    transition:
      opacity 100ms linear,
      transform 100ms linear;
  }

  .df-login-fade-enter-from {
    transform: none;
  }

  .df-login-float-card {
    animation: none !important;
  }
}

.dark .login-form {
  .el-divider__text {
    background-color: var(--login-bg-color);
  }

  .el-card {
    background-color: var(--login-bg-color);
  }
}
</style>
