import * as echarts from 'echarts'

// 便于调试/自动化测试时访问图表实例
if (typeof window !== 'undefined') {
  window.__CM_ECHARTS__ = window.__CM_ECHARTS__ || []
}

/**
 * 初始化 ECharts 实例并自动处理 resize / 销毁。
 * 返回 { chart, dispose }
 */
export function initChart(el, option) {
  const chart = echarts.init(el)
  chart.setOption(option)
  if (typeof window !== 'undefined') window.__CM_ECHARTS__.push(chart)
  const onResize = () => chart.resize()
  window.addEventListener('resize', onResize)
  return {
    chart,
    setOption: (opt) => chart.setOption(opt),
    dispose: () => {
      window.removeEventListener('resize', onResize)
      chart.dispose()
    }
  }
}

export { echarts }
