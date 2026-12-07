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
  ])('lands from %s° on %s° without increasing speed', (current, target) => {
    const stop = wheelLanding(current, target)
    const distance = stop.angle - current

    expect(distance).toBeGreaterThanOrEqual(360)
    expect(distance).toBeLessThan(720)
    expect((stop.angle - target) % 360).toBeCloseTo(0)
    expect(2 * distance / stop.duration).toBeCloseTo(360 / spinTurnMs)
  })
})
