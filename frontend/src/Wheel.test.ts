import { describe, expect, it } from 'vitest'
import { sliceCenterAngle, spinTurnMs, wheelLanding } from './Wheel'

describe('wheel slices', () => {
  it('centers four labels around the wheel from the top edge', () => {
    expect([0, 1, 2, 3].map((index) => sliceCenterAngle(index, 4))).toEqual([-45, 45, 135, 225])
  })

  it('centers a single remaining label in the full circle', () => {
    expect(sliceCenterAngle(0, 1)).toBe(90)
  })
})

describe('wheel landing', () => {
  it.each([
    [45, 45],
    [373, 45],
    [85, -45],
  ])('takes three extra seconds to land from %s° on %s°', (current, target) => {
    const stop = wheelLanding(current, target)
    const distance = stop.angle - current
    const [startX, startY, endX, endY] = stop.easing.slice('cubic-bezier('.length, -1).split(',').map(Number)

    expect(distance).toBeGreaterThanOrEqual(720)
    expect(distance).toBeLessThan(1080)
    expect((stop.angle - target) % 360).toBeCloseTo(0)
    expect(stop.duration - 2 * (distance - 360) * spinTurnMs / 360).toBeCloseTo(3000)
    expect(distance / stop.duration * startY / startX).toBeCloseTo(360 / spinTurnMs)
    expect((1 - endY) / (1 - endX)).toBe(0)
    expect(startY).toBeGreaterThanOrEqual(1 - startY)
  })
})
