import { useId } from 'react'
import type { RefObject } from 'react'

const colors = ['#5ea3e3', '#6fd499', '#f5db68', '#a97dc6']
const center = 260
const radius = 248
export const spinTurnMs = 1150
const extraLandingMs = 3000

function point(angle: number) {
  const rad = angle * Math.PI / 180
  return [center + radius * Math.cos(rad), center + radius * Math.sin(rad)].join(' ')
}

export function sliceCenterAngle(index: number, count: number) {
  return (index + 0.5) * 360 / count - 90
}

export function wheelLanding(currentAngle: number, targetAngle: number) {
  const remainingAngle = ((targetAngle - currentAngle) % 360 + 360) % 360
  const normalTravel = 360 + remainingAngle
  const travel = normalTravel + 360
  const duration = normalTravel * 2 * spinTurnMs / 360 + extraLandingMs
  // A full additional turn keeps the target angle. Match the entry speed to the running spin.
  const startControlY = (360 / spinTurnMs) * duration / (3 * travel)
  return {
    angle: currentAngle + travel,
    duration,
    easing: `cubic-bezier(${1 / 3}, ${startControlY}, ${2 / 3}, 1)`,
  }
}

type WheelProps = {
  labels: string[]
  wheel: RefObject<SVGSVGElement | null>
  angle: number
  busy: boolean
  locked: boolean
  revealMode: boolean
  onSpin: () => void
}

export default function Wheel({ labels, wheel, angle, busy, locked, revealMode, onSpin }: WheelProps) {
  const captionId = useId()
  const size = 360 / labels.length
  const fontSize = labels.length <= 8 ? 22 : labels.length <= 16 ? 15 : labels.length <= 24 ? 12 : 10.5
  const action = revealMode ? 'Công bố người chơi' : 'Quay chọn người'

  return (
    <div className="wheel-frame">
      <button type="button" className="wheel-button" onClick={onSpin} disabled={locked} aria-label={action}>
        <svg
          ref={wheel}
          className="wheel-svg"
          viewBox="0 0 520 520"
          style={{ transform: 'rotate(' + angle + 'deg)' }}
          aria-hidden="true"
        >
          {labels.map((label, index) => {
            const start = index * size - 90
            const end = start + size
            const color = colors[index === labels.length - 1 && index > 0 && index % colors.length === 0
              ? 1 : index % colors.length]
            return (
              <g key={index}>
                {labels.length === 1
                  ? <circle cx={center} cy={center} r={radius} fill={color} />
                  : <path d={['M', center, center, 'L', point(start), 'A', radius, radius, 0,
                      size > 180 ? 1 : 0, 1, point(end), 'Z'].join(' ')}
                      fill={color} stroke="#172d3622" />}
                <text
                  x={center + radius * 0.62}
                  y={center}
                  fill="#111827"
                  fontSize={fontSize}
                  fontWeight="500"
                  textAnchor="middle"
                  dominantBaseline="central"
                  transform={'rotate(' + sliceCenterAngle(index, labels.length) + ' 260 260)'}
                >
                  {label.length > 14 ? label.slice(0, 13) + '…' : label}
                </text>
              </g>
            )
          })}
          {labels.length === 0 && <circle cx={center} cy={center} r={radius} fill="#e9eef8" />}
          <circle cx={center} cy={center} r="44" fill="white" stroke="#172d361c" strokeWidth="2" />
        </svg>

        {!busy && !locked && (
          <svg className="wheel-overlay-text" viewBox="0 0 520 520" aria-hidden="true">
            <defs>
              <path id={captionId + '-top'} d="M 126 252 A 134 134 0 0 1 394 252" />
              <path id={captionId + '-bottom'} d="M 104 268 A 156 156 0 0 0 416 268" />
            </defs>
            <text className="arc-caption">
              <textPath href={'#' + captionId + '-top'} startOffset="50%" textAnchor="middle">
                {revealMode ? 'Nhấp để công bố' : 'Nhấp để quay'}
              </textPath>
            </text>
            <text className="arc-caption arc-caption-sub">
              <textPath href={'#' + captionId + '-bottom'} startOffset="50%" textAnchor="middle">
                hoặc nhấn Ctrl+Enter
              </textPath>
            </text>
          </svg>
        )}
      </button>
      <div className="wheel-pointer" aria-hidden="true" />
    </div>
  )
}
