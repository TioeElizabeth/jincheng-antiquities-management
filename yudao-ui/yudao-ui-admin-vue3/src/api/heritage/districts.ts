export const jinchengDistricts = ['城区', '泽州县', '高平市', '阳城县', '陵川县', '沁水县'] as const

/** 台账历史记录可能带有市级前缀或缺少县、市后缀。 */
export function districtName(value: string) {
  const name = value
    .trim()
    .replace(/^山西省/, '')
    .replace(/^晋城市?/, '')
    .trim()
  const oldNames: Record<string, string> = {
    阳城: '阳城县',
    沁水: '沁水县',
    高平: '高平市',
    泽州: '泽州县',
    陵川: '陵川县',
  }
  return oldNames[name] || name
}
