<template>
  <div class="min-h-screen flex flex-col">
    <!-- Header -->
    <header class="border-b border-zinc-800 bg-zinc-900/80 backdrop-blur sticky top-0 z-50">
      <div class="max-w-6xl mx-auto px-4 h-14 flex items-center justify-between">
        <router-link to="/" class="flex items-center gap-2 no-underline">
          <span class="text-xl">⚡</span>
          <span class="text-lg font-bold text-white tracking-tight">AI Tech Radar</span>
        </router-link>
        <nav class="flex items-center gap-4 text-sm text-zinc-400">
          <a href="https://github.com" target="_blank" class="hover:text-white transition-colors">GitHub</a>
          <span class="text-zinc-700">|</span>
          <span class="text-xs text-zinc-600">v0.1.0</span>
        </nav>
      </div>
    </header>

    <!-- Main -->
    <main class="flex-1">
      <router-view />
    </main>

    <!-- Footer -->
    <footer class="border-t border-zinc-800 py-4 text-center text-xs text-zinc-600">
      AI Tech Radar · 聚合 arXiv / GitHub / HuggingFace / 官方博客 · 无登录 · 开箱即用
    </footer>
  </div>
</template>

<script setup lang="ts">
</script>
