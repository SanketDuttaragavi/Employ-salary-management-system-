import {
  Alert,
  Button,
  Center,
  Group,
  Pagination,
  Paper,
  Select,
  Stack,
  Table,
  Text,
  TextInput,
  Title,
  UnstyledButton,
} from '@mantine/core'
import { useDebouncedCallback } from '@mantine/hooks'
import {
  IconChevronDown,
  IconChevronUp,
  IconPlus,
  IconSearch,
  IconSelector,
  IconX,
} from '@tabler/icons-react'
import { useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { useEmployees, useMeta } from '../api/hooks'
import type { Employee, SortField } from '../api/types'
import EmployeeDrawer from '../components/EmployeeDrawer'
import EmployeeFormModal from '../components/EmployeeFormModal'
import SalaryChangeModal from '../components/SalaryChangeModal'
import {
  parseFilters,
  toSearchParams,
  toggleSort,
  updateFilters,
  type EmployeeFilters,
} from '../lib/employeeQuery'
import { formatDate, formatMoney, formatNumber } from '../lib/format'

export default function EmployeesPage() {
  const [params, setParams] = useSearchParams()
  const filters = useMemo(() => parseFilters(params), [params])
  const setFilters = (patch: Partial<EmployeeFilters>) =>
    setParams(toSearchParams(updateFilters(filters, patch)))

  const meta = useMeta()
  const { data, error, isFetching } = useEmployees(filters)

  const [selected, setSelected] = useState<Employee | null>(null)
  const [editing, setEditing] = useState<Employee | null>(null)
  const [creating, setCreating] = useState(false)
  const [salaryFor, setSalaryFor] = useState<Employee | null>(null)

  const [searchText, setSearchText] = useState(filters.search ?? '')
  const pushSearch = useDebouncedCallback(
    (v: string) => setFilters({ search: v || undefined }),
    300,
  )

  const hasFilters = !!(
    filters.search ||
    filters.country ||
    filters.department ||
    filters.job_title
  )
  const totalPages = data ? Math.max(1, Math.ceil(data.total / filters.page_size)) : 1
  const first = data && data.total ? (filters.page - 1) * filters.page_size + 1 : 0
  const last = data ? Math.min(filters.page * filters.page_size, data.total) : 0

  const sortHeader = (field: SortField, label: string, align?: 'right') => (
    <Table.Th style={{ textAlign: align }}>
      <UnstyledButton
        onClick={() => setParams(toSearchParams(toggleSort(filters, field)))}
        aria-label={`Sort by ${label}`}
      >
        <Group gap={4} justify={align === 'right' ? 'flex-end' : undefined} wrap="nowrap">
          <Text fw={600} size="sm">
            {label}
          </Text>
          {filters.sort !== field ? (
            <IconSelector size={14} opacity={0.5} />
          ) : filters.order === 'asc' ? (
            <IconChevronUp size={14} />
          ) : (
            <IconChevronDown size={14} />
          )}
        </Group>
      </UnstyledButton>
    </Table.Th>
  )

  return (
    <Stack>
      <Group justify="space-between">
        <div>
          <Title order={2}>Employees</Title>
          <Text c="dimmed" size="sm">
            {data ? `${formatNumber(data.total)} ${hasFilters ? 'matching' : 'total'}` : ' '}
          </Text>
        </div>
        <Button leftSection={<IconPlus size={16} />} onClick={() => setCreating(true)}>
          Add employee
        </Button>
      </Group>

      <Group align="flex-end">
        <TextInput
          placeholder="Search name, email or ACME code"
          leftSection={<IconSearch size={16} />}
          value={searchText}
          onChange={(e) => {
            setSearchText(e.currentTarget.value)
            pushSearch(e.currentTarget.value)
          }}
          w={300}
          aria-label="Search employees"
        />
        <Select
          placeholder="All countries"
          aria-label="Country filter"
          clearable
          searchable
          data={(meta.data?.countries ?? []).map((c) => ({ value: c.code, label: c.name }))}
          value={filters.country ?? null}
          onChange={(v) => setFilters({ country: v ?? undefined })}
          w={180}
        />
        <Select
          placeholder="All departments"
          aria-label="Department filter"
          clearable
          data={meta.data?.departments ?? []}
          value={filters.department ?? null}
          onChange={(v) => setFilters({ department: v ?? undefined })}
          w={190}
        />
        <Select
          placeholder="All job titles"
          aria-label="Job title filter"
          clearable
          searchable
          data={meta.data?.job_titles ?? []}
          value={filters.job_title ?? null}
          onChange={(v) => setFilters({ job_title: v ?? undefined })}
          w={240}
        />
        {hasFilters && (
          <Button
            variant="subtle"
            leftSection={<IconX size={14} />}
            onClick={() => {
              setSearchText('')
              setParams(new URLSearchParams())
            }}
          >
            Clear
          </Button>
        )}
      </Group>

      {error && (
        <Alert color="red" title="Could not load employees">
          {error.message}
        </Alert>
      )}

      <Paper withBorder style={{ opacity: isFetching ? 0.7 : 1, transition: 'opacity 150ms' }}>
        <Table.ScrollContainer minWidth={900}>
          <Table highlightOnHover verticalSpacing="xs">
            <Table.Thead>
              <Table.Tr>
                {sortHeader('employee_code', 'Code')}
                {sortHeader('full_name', 'Name')}
                {sortHeader('job_title', 'Job title')}
                {sortHeader('department', 'Department')}
                {sortHeader('country', 'Country')}
                {sortHeader('salary_usd', 'Salary', 'right')}
                {sortHeader('hire_date', 'Hired')}
              </Table.Tr>
            </Table.Thead>
            <Table.Tbody>
              {data?.items.map((e) => (
                <Table.Tr key={e.id} onClick={() => setSelected(e)} style={{ cursor: 'pointer' }}>
                  <Table.Td>
                    <Text size="sm" ff="monospace">
                      {e.employee_code}
                    </Text>
                  </Table.Td>
                  <Table.Td>
                    <Text size="sm" fw={500}>
                      {e.full_name}
                    </Text>
                    <Text size="xs" c="dimmed">
                      {e.email}
                    </Text>
                  </Table.Td>
                  <Table.Td>{e.job_title}</Table.Td>
                  <Table.Td>{e.department}</Table.Td>
                  <Table.Td>{e.country}</Table.Td>
                  <Table.Td style={{ textAlign: 'right' }}>
                    <Text size="sm" fw={500}>
                      {formatMoney(e.salary, e.currency)}
                    </Text>
                    {e.currency !== 'USD' && (
                      <Text size="xs" c="dimmed">
                        ≈ {formatMoney(e.salary_usd, 'USD')}
                      </Text>
                    )}
                  </Table.Td>
                  <Table.Td>{formatDate(e.hire_date)}</Table.Td>
                </Table.Tr>
              ))}
            </Table.Tbody>
          </Table>
        </Table.ScrollContainer>
        {data && data.items.length === 0 && (
          <Center p="xl">
            <Text c="dimmed">No employees match these filters.</Text>
          </Center>
        )}
      </Paper>

      <Group justify="space-between">
        <Text size="sm" c="dimmed">
          {data &&
            data.total > 0 &&
            `Showing ${formatNumber(first)}–${formatNumber(last)} of ${formatNumber(data.total)}`}
        </Text>
        <Group>
          <Select
            aria-label="Rows per page"
            data={['10', '25', '50', '100']}
            value={String(filters.page_size)}
            onChange={(v) => setFilters({ page_size: Number(v) })}
            w={80}
            allowDeselect={false}
          />
          <Pagination
            total={totalPages}
            value={filters.page}
            onChange={(page) => setFilters({ page })}
            siblings={1}
          />
        </Group>
      </Group>

      <EmployeeDrawer
        employee={selected}
        onClose={() => setSelected(null)}
        onEdit={setEditing}
        onChangeSalary={setSalaryFor}
      />
      <EmployeeFormModal
        opened={creating || !!editing}
        employee={editing}
        onClose={() => {
          setCreating(false)
          setEditing(null)
        }}
      />
      <SalaryChangeModal employee={salaryFor} onClose={() => setSalaryFor(null)} />
    </Stack>
  )
}
