import confetti from 'canvas-confetti'

const COLORS = ['#ffc53d', '#ff4f8b', '#2de2e6', '#8b5cf6', '#a3e635']

export function celebrate() {
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return
  const end = Date.now() + 1600
  const frame = () => {
    confetti({ particleCount: 5, angle: 60, spread: 70, origin: { x: 0, y: 0.7 }, colors: COLORS })
    confetti({ particleCount: 5, angle: 120, spread: 70, origin: { x: 1, y: 0.7 }, colors: COLORS })
    if (Date.now() < end) requestAnimationFrame(frame)
  }
  frame()
}
