import { BarChart } from '@mantine/charts'
import {
  Alert,
  Group,
  Paper,
  Select,
  SimpleGrid,
  Skeleton,
  Stack,
  Table,
  Text,
  Title,
} from '@mantine/core'
import { useState } from 'react'
import {
  useByCountry,
  useByDepartment,
  useByJobTitle,
  useDistribution,
  useMeta,
  useOverview,
} from '../api/hooks'
import PayBand from '../components/PayBand'
import StatCard from '../components/StatCard'
import { formatMoney, formatNumber } from '../lib/format'

export default function InsightsPage() {
  const meta = useMeta()
  const overview = useOverview()
  const byCountry = useByCountry()
  // One country focus drives every "within a country" view; empty = whole org in USD.
  const [country, setCountry] = useState<string | null>(null)
  const byTitle = useByJobTitle(country ?? undefined)
  const byDept = useByDepartment(country ?? undefined)
  const dist = useDistribution(country ?? undefined)

  const o = overview.data
  const focusName = meta.data?.countries.find((c) => c.code === country)?.name
  const scope = focusName ? `in ${focusName}` : 'across the org (USD)'
  const titleMax = Math.max(0, ...(byTitle.data ?? []).map((g) => g.stats.max ?? 0))
  const error = overview.error ?? byCountry.error ?? byTitle.error ?? byDept.error ?? dist.error

  return (
    <Stack gap="lg">
      <div>
        <Title order={2}>Pay insights</Title>
        <Text c="dimmed" size="sm">
          Within a country figures are in local currency; org-wide figures are converted to USD at
          static rates as of {o?.fx_rates_as_of ?? '…'}.
        </Text>
      </div>
      {error && <Alert color="red">{error.message}</Alert>}

      <SimpleGrid cols={{ base: 2, md: 4 }}>
        {o ? (
          <>
            <StatCard
              label="Headcount"
              value={formatNumber(o.headcount)}
              hint={`${o.countries} countries · ${o.departments} departments`}
            />
            <StatCard
              label="Annual payroll"
              value={formatMoney(o.total_payroll_usd, 'USD', { compact: true })}
              hint="USD equivalent"
            />
            <StatCard
              label="Median salary"
              value={formatMoney(o.salary_usd.median, 'USD')}
              hint="USD equivalent"
            />
            <StatCard
              label="Middle 50% earn"
              value={`${formatMoney(o.salary_usd.p25, 'USD', { compact: true })} – ${formatMoney(o.salary_usd.p75, 'USD', { compact: true })}`}
              hint="p25 – p75, USD"
            />
          </>
        ) : (
          Array.from({ length: 4 }, (_, i) => <Skeleton key={i} h={100} />)
        )}
      </SimpleGrid>

      <Paper withBorder p="md">
        <Title order={4} mb="sm">
          By country
        </Title>
        <Text size="sm" c="dimmed" mb="sm">
          Click a country to focus the sections below on it.
        </Text>
        <Table.ScrollContainer minWidth={800}>
          <Table highlightOnHover>
            <Table.Thead>
              <Table.Tr>
                <Table.Th>Country</Table.Th>
                <Table.Th ta="right">Headcount</Table.Th>
                <Table.Th ta="right">Median (local)</Table.Th>
                <Table.Th ta="right">Range (local)</Table.Th>
                <Table.Th ta="right">Median (USD)</Table.Th>
                <Table.Th ta="right">Payroll (USD)</Table.Th>
              </Table.Tr>
            </Table.Thead>
            <Table.Tbody>
              {byCountry.data?.map((c) => (
                <Table.Tr
                  key={c.country}
                  onClick={() => setCountry(c.country === country ? null : c.country)}
                  bg={c.country === country ? 'var(--mantine-color-indigo-light)' : undefined}
                  style={{ cursor: 'pointer' }}
                >
                  <Table.Td>
                    {c.country_name}{' '}
                    <Text span c="dimmed" size="xs">
                      {c.currency}
                    </Text>
                  </Table.Td>
                  <Table.Td ta="right">{formatNumber(c.local.headcount)}</Table.Td>
                  <Table.Td ta="right">{formatMoney(c.local.median, c.currency)}</Table.Td>
                  <Table.Td ta="right">
                    {formatMoney(c.local.min, c.currency, { compact: true })} –{' '}
                    {formatMoney(c.local.max, c.currency, { compact: true })}
                  </Table.Td>
                  <Table.Td ta="right">{formatMoney(c.usd.median, 'USD')}</Table.Td>
                  <Table.Td ta="right">
                    {formatMoney(c.total_payroll_usd, 'USD', { compact: true })}
                  </Table.Td>
                </Table.Tr>
              ))}
            </Table.Tbody>
          </Table>
        </Table.ScrollContainer>
      </Paper>

      <Group justify="space-between" align="flex-end">
        <Title order={3}>Pay {scope}</Title>
        <Select
          label="Focus country"
          placeholder="Whole org (USD)"
          clearable
          searchable
          data={(meta.data?.countries ?? []).map((c) => ({ value: c.code, label: c.name }))}
          value={country}
          onChange={setCountry}
          w={220}
        />
      </Group>

      <Paper withBorder p="md">
        <Title order={4}>By job title</Title>
        <Text size="sm" c="dimmed" mb="sm">
          Sorted by median. The band shows min–max (line), the middle 50% (bar) and the median
          (tick).
        </Text>
        <Table.ScrollContainer minWidth={900}>
          <Table striped>
            <Table.Thead>
              <Table.Tr>
                <Table.Th>Job title</Table.Th>
                <Table.Th ta="right">Headcount</Table.Th>
                <Table.Th ta="right">Min</Table.Th>
                <Table.Th ta="right">Median</Table.Th>
                <Table.Th ta="right">Average</Table.Th>
                <Table.Th ta="right">Max</Table.Th>
                <Table.Th w={220}>Pay band</Table.Th>
              </Table.Tr>
            </Table.Thead>
            <Table.Tbody>
              {byTitle.data?.map((g) => (
                <Table.Tr key={g.key}>
                  <Table.Td>{g.key}</Table.Td>
                  <Table.Td ta="right">{formatNumber(g.stats.headcount)}</Table.Td>
                  <Table.Td ta="right">{formatMoney(g.stats.min, g.currency)}</Table.Td>
                  <Table.Td ta="right" fw={600}>
                    {formatMoney(g.stats.median, g.currency)}
                  </Table.Td>
                  <Table.Td ta="right">{formatMoney(g.stats.mean, g.currency)}</Table.Td>
                  <Table.Td ta="right">{formatMoney(g.stats.max, g.currency)}</Table.Td>
                  <Table.Td>
                    <PayBand stats={g.stats} currency={g.currency} domainMax={titleMax} />
                  </Table.Td>
                </Table.Tr>
              ))}
            </Table.Tbody>
          </Table>
        </Table.ScrollContainer>
      </Paper>

      <SimpleGrid cols={{ base: 1, lg: 2 }}>
        <Paper withBorder p="md">
          <Title order={4} mb="md">
            Median salary by department
          </Title>
          <BarChart
            h={300}
            data={(byDept.data ?? []).map((g) => ({
              department: g.key,
              median: Math.round(g.stats.median ?? 0),
              headcount: g.stats.headcount,
            }))}
            dataKey="department"
            orientation="vertical"
            yAxisProps={{ width: 130 }}
            series={[
              {
                name: 'median',
                label: `Median (${byDept.data?.[0]?.currency ?? ''})`,
                color: 'indigo.6',
              },
            ]}
            valueFormatter={(v) =>
              formatMoney(v, byDept.data?.[0]?.currency ?? 'USD', { compact: true })
            }
            gridAxis="none"
            barProps={{ radius: 4 }}
          />
        </Paper>
        <Paper withBorder p="md">
          <Title order={4}>Salary distribution</Title>
          <Text size="sm" c="dimmed" mb="md">
            Number of employees per{' '}
            {dist.data
              ? formatMoney(dist.data.bucket_size, dist.data.currency, { compact: true })
              : ''}{' '}
            band
          </Text>
          <BarChart
            h={280}
            data={(dist.data?.buckets ?? []).map((b) => ({
              band: formatMoney(b.lower, dist.data!.currency, { compact: true }),
              employees: b.count,
            }))}
            dataKey="band"
            series={[{ name: 'employees', label: 'Employees', color: 'indigo.6' }]}
            gridAxis="y"
            barProps={{ radius: [4, 4, 0, 0] }}
            barChartProps={{ barCategoryGap: 2 }}
          />
        </Paper>
      </SimpleGrid>
    </Stack>
  )
}
