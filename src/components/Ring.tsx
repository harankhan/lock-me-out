export default function Ring({
  size = 250,
  stroke = 12,
  progress = 0,
  label,
  sub,
}: {
  size?: number
  stroke?: number
  progress?: number
  label?: string
  sub?: string
}) {
  const r = (size - stroke) / 2
  const c = 2 * Math.PI * r
  const p = Math.max(0, Math.min(1, progress))
  const off = c * (1 - p)
  return (
    <div className="ring" style={{ width: size, height: size }}>
      <svg width={size} height={size}>
        <circle
          cx={size / 2}
          cy={size / 2}
          r={r}
          stroke="var(--line)"
          strokeWidth={stroke}
          fill="none"
        />
        <circle
          cx={size / 2}
          cy={size / 2}
          r={r}
          stroke="var(--accent)"
          strokeWidth={stroke}
          fill="none"
          strokeLinecap="round"
          strokeDasharray={c}
          strokeDashoffset={off}
          transform={`rotate(-90 ${size / 2} ${size / 2})`}
          style={{ transition: 'stroke-dashoffset .3s linear' }}
        />
      </svg>
      <div className="ringcenter">
        <div className="ringtime">{label}</div>
        {sub && <div className="ringsub">{sub}</div>}
      </div>
    </div>
  )
}
