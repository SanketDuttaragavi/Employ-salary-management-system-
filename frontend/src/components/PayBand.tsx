import { Box, Tooltip } from '@mantine/core'
import type { Stats } from '../api/types'
import { formatMoney } from '../lib/format'

/**
 * A compact box-plot style band: the thin line spans min..max, the bar spans the
 * interquartile range (p25..p75) and the tick marks the median. All bands in a table share
 * one scale (`domainMax`) so rows are visually comparable.
 */
export default function PayBand({
  stats,
  currency,
  domainMax,
}: {
  stats: Stats
  currency: string
  domainMax: number
}) {
  if (stats.min === null || stats.max === null || !domainMax) return null
  const pct = (v: number | null) => `${((v ?? 0) / domainMax) * 100}%`
  const label = `min ${formatMoney(stats.min, currency)} · p25 ${formatMoney(stats.p25, currency)} · median ${formatMoney(stats.median, currency)} · p75 ${formatMoney(stats.p75, currency)} · max ${formatMoney(stats.max, currency)}`
  return (
    <Tooltip label={label} withArrow>
      <Box pos="relative" h={14} miw={160} aria-label={label}>
        <Box
          pos="absolute"
          top={6}
          h={2}
          left={pct(stats.min)}
          w={`calc(${pct(stats.max)} - ${pct(stats.min)})`}
          bg="gray.4"
        />
        <Box
          pos="absolute"
          top={2}
          h={10}
          left={pct(stats.p25)}
          w={`calc(${pct(stats.p75)} - ${pct(stats.p25)})`}
          bg="indigo.3"
          style={{ borderRadius: 4 }}
        />
        <Box pos="absolute" top={0} h={14} w={2} left={pct(stats.median)} bg="indigo.8" />
      </Box>
    </Tooltip>
  )
}
