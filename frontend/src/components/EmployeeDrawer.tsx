import {
  Alert,
  Badge,
  Button,
  Divider,
  Drawer,
  Group,
  Loader,
  Modal,
  SimpleGrid,
  Stack,
  Text,
  Timeline,
  Title,
} from '@mantine/core'
import { notifications } from '@mantine/notifications'
import { IconCoin, IconPencil, IconTrash } from '@tabler/icons-react'
import { useState } from 'react'
import { useDeleteEmployee, useEmployee, useMeta, useSalaryHistory } from '../api/hooks'
import type { Employee } from '../api/types'
import { formatChange, formatDate, formatMoney } from '../lib/format'

interface Props {
  employee: Employee | null
  onClose: () => void
  onEdit: (e: Employee) => void
  onChangeSalary: (e: Employee) => void
}

export default function EmployeeDrawer({
  employee: initial,
  onClose,
  onEdit,
  onChangeSalary,
}: Props) {
  const fresh = useEmployee(initial?.id ?? null)
  const employee = fresh.data && fresh.data.id === initial?.id ? fresh.data : initial
  const history = useSalaryHistory(initial?.id ?? null)
  const meta = useMeta()
  const remove = useDeleteEmployee()
  const [confirming, setConfirming] = useState(false)
  if (!employee) return <Drawer opened={false} onClose={onClose} />

  const countryName = meta.data?.countries.find((c) => c.code === employee.country)?.name
  // newest-first; each entry is compared with the next (older) one to show the change
  const entries = history.data ?? []

  async function handleDelete() {
    try {
      await remove.mutateAsync(employee!.id)
      notifications.show({ message: `${employee!.full_name} deleted` })
      setConfirming(false)
      onClose()
    } catch {
      /* shown in the confirm dialog */
    }
  }

  return (
    <Drawer opened onClose={onClose} position="right" size="md" title={employee.employee_code}>
      <Stack>
        <div>
          <Title order={3}>{employee.full_name}</Title>
          <Text c="dimmed" size="sm">
            {employee.email}
          </Text>
        </div>
        <SimpleGrid cols={2} spacing="sm">
          <Field label="Job title" value={employee.job_title} />
          <Field label="Department" value={employee.department} />
          <Field label="Country" value={countryName ?? employee.country} />
          <Field label="Hire date" value={formatDate(employee.hire_date)} />
          <Field label="Annual salary" value={formatMoney(employee.salary, employee.currency)} />
          <Field label="In USD" value={`≈ ${formatMoney(employee.salary_usd, 'USD')}`} />
        </SimpleGrid>
        <Group>
          <Button leftSection={<IconCoin size={16} />} onClick={() => onChangeSalary(employee)}>
            Change salary
          </Button>
          <Button
            variant="default"
            leftSection={<IconPencil size={16} />}
            onClick={() => onEdit(employee)}
          >
            Edit
          </Button>
          <Button
            variant="subtle"
            color="red"
            leftSection={<IconTrash size={16} />}
            onClick={() => setConfirming(true)}
          >
            Delete
          </Button>
        </Group>
        <Divider label="Salary history" labelPosition="left" />
        {history.isLoading && <Loader size="sm" />}
        {history.error && <Alert color="red">{history.error.message}</Alert>}
        <Timeline active={0} bulletSize={18} lineWidth={2}>
          {entries.map((h, i) => {
            const prev = entries[i + 1]
            const sameCurrency = prev && prev.currency === h.currency
            return (
              <Timeline.Item
                key={h.id}
                title={
                  <Group gap="xs">
                    <Text fw={600}>{formatMoney(h.salary, h.currency)}</Text>
                    {sameCurrency && (
                      <Badge
                        size="sm"
                        variant="light"
                        color={h.salary >= prev.salary ? 'teal' : 'red'}
                      >
                        {formatChange(prev.salary, h.salary)}
                      </Badge>
                    )}
                  </Group>
                }
              >
                <Text size="sm">{h.reason}</Text>
                <Text size="xs" c="dimmed">
                  {formatDate(h.effective_date)}
                </Text>
              </Timeline.Item>
            )
          })}
        </Timeline>
      </Stack>
      <Modal opened={confirming} onClose={() => setConfirming(false)} title="Delete employee?">
        <Stack>
          <Text size="sm">
            This permanently removes <b>{employee.full_name}</b> and their salary history.
          </Text>
          {remove.error && <Alert color="red">{remove.error.message}</Alert>}
          <Group justify="flex-end">
            <Button variant="default" onClick={() => setConfirming(false)}>
              Cancel
            </Button>
            <Button color="red" loading={remove.isPending} onClick={handleDelete}>
              Delete
            </Button>
          </Group>
        </Stack>
      </Modal>
    </Drawer>
  )
}

function Field({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <Text size="xs" c="dimmed" tt="uppercase" fw={600}>
        {label}
      </Text>
      <Text size="sm">{value}</Text>
    </div>
  )
}
