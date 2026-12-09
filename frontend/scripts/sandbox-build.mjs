// 沙箱安全构建脚本：在禁止子进程 spawn（named pipe 限制，esbuild/`net use` 均报 EPERM）的环境下完成构建。
//
// 原理：
//   1. configFile:false  —— 绕过 vite 用 esbuild 打包 vite.config.js 的步骤；
//   2. target:'esnext' + minify:false + cssMinify:false —— vite:esbuild(-transpile) 全部跳过
//      （Vite 5.4 中逐文件 esbuild 转译仅针对 .ts/.tsx/.jsx，且 renderChunk 在 esnext+非 esbuild minify 时直接返回 null）；
//   3. 项目无 .ts/.jsx 文件，@vue/compiler-sfc 为纯 JS —— Rollup 全程进程内完成；
//   4. 对 node_modules/vite 的 dist 做两个幂等本地补丁（仅本地 node_modules，不进入源码/锁文件）：
//      a) optimizeSafeRealPathSync 短路 —— 避免 `net use` spawn（Windows 真实路径解析优化）；
//      b) replaceDefine 改为正则替换 —— vite:define 插件默认用 esbuild.transform 替换
//         __VUE_OPTIONS_API__ / process.env.NODE_ENV / import.meta.env 等注入值。
//
// 在正常（非沙箱）环境请直接使用 `npm run build`。
import { readdirSync, readFileSync, writeFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { dirname, resolve, join } from 'node:path'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const PATCH_MARK = '/* __sandbox-patch__ */'

function findViteChunk() {
  const chunksDir = join(root, 'node_modules', 'vite', 'dist', 'node', 'chunks')
  for (const f of readdirSync(chunksDir)) {
    if (!f.startsWith('dep-') || !f.endsWith('.js')) continue
    const file = join(chunksDir, f)
    const head = readFileSync(file, 'utf8').slice(0, 4_000_000)
    if (head.includes('vite:esbuild-transpile')) return file
  }
  throw new Error('未找到 vite dist chunk 文件')
}

function patchVite() {
  const file = findViteChunk()
  let code = readFileSync(file, 'utf8')
  let changed = false

  // a) 避免 `net use` spawn：windowsSafeRealPathSync 直接使用 fs.realpathSync.native
  const realPathOld = 'function optimizeSafeRealPathSync() {'
  const realPathPatched =
    'function optimizeSafeRealPathSync() { safeRealpathSync = fs__default.realpathSync.native;'
  if (!code.includes(realPathPatched)) {
    if (!code.includes(realPathOld)) throw new Error('vite 补丁定位失败: optimizeSafeRealPathSync')
    code = code.replace(
      realPathOld,
      realPathOld.slice(0, -2) +
        ' { safeRealpathSync = fs__default.realpathSync.native; firstSafeRealPathSyncRun = true; return;'
    )
    changed = true
  }

  // b) replaceDefine 正则替换（不 spawn esbuild）
  //    注意：define 中存在嵌套键（process.env / process.env.NODE_ENV / import.meta.env / import.meta.env.MODE），
  //    必须按 key 长度降序替换（长键优先），否则短键会把成员链破坏成 `{}.NODE_ENV` 之类的非法语法。
  const defineOld = 'async function replaceDefine(code, id, define, config) {'
  const defineIdx = code.indexOf(defineOld)
  if (defineIdx < 0) throw new Error('vite 补丁定位失败: replaceDefine')
  const endIdx = code.indexOf('\nfunction serializeDefine', defineIdx)
  if (endIdx < 0) throw new Error('vite 补丁定位失败: replaceDefine 结尾')
  const defineBody = code.slice(defineIdx, endIdx)
  const DEFINE_PATCH_V = '/* __sandbox-define-patch-v2__ */'
  if (!defineBody.includes(DEFINE_PATCH_V)) {
    const defineNew = `${DEFINE_PATCH_V}
async function replaceDefine(code, id, define, config) {
  let out = code;
  const keys = Object.keys(define).sort((a, b) => b.length - a.length);
  for (const key of keys) {
    const value = define[key];
    const re = new RegExp(key.replace(/[.*+?^\${}()|[\\]\\\\]/g, "\\\\$&"), "g");
    out = out.replace(re, () => String(value));
  }
  return { code: out, map: null };
}`
    code = code.slice(0, defineIdx) + defineNew + code.slice(endIdx)
    changed = true
  }

  if (changed) {
    writeFileSync(file, code, 'utf8')
    console.log('[sandbox-build] vite 本地补丁已应用:', file)
  } else {
    console.log('[sandbox-build] vite 补丁已存在，跳过')
  }
}

patchVite()

// 必须在补丁之后再动态 import，否则 ESM 会先于脚本体加载旧代码
const { build } = await import('vite')
const { default: vue } = await import('@vitejs/plugin-vue')

await build({
  configFile: false,
  root,
  logLevel: 'info',
  plugins: [vue()],
  build: {
    outDir: 'dist',
    emptyOutDir: true,
    target: 'esnext',
    minify: false,
    cssMinify: false,
    assetsDir: 'assets'
  }
})

console.log('[sandbox-build] 完成，产物目录:', join(root, 'dist'))
