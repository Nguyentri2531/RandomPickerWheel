import { describe, expect, it } from 'vitest'
import { sliceCenterAngle } from './Wheel'

describe('wheel slices', () => {
  it('centers four labels around the wheel from the top edge', () => {
    expect([0, 1, 2, 3].map((index) => sliceCenterAngle(index, 4))).toEqual([-45, 45, 135, 225])
  })

  it('centers a single remaining label in the full circle', () => {
    expect(sliceCenterAngle(0, 1)).toBe(90)
  })
})
