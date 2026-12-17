import {
  Alert,
  Autocomplete,
  Button,
  Group,
  Modal,
  NumberInput,
  Stack,
  Text,
  TextInput,
} from '@mantine/core'
import { useForm } from '@mantine/form'
import { notifications } from '@mantine/notifications'
import { useChangeSalary } from '../api/hooks'
import type { Employee } from '../api/types'
import { formatChange, formatMoney } from '../lib/format'
import { applyRaise, positiveSalary, required, todayIso } from '../lib/validation'

const REASONS = ['Annual review', 'Promotion', 'Market adjustment', 'Correction', 'Retention']
const QUICK_RAISES = [3, 5, 10]

interface Props {
  employee: Employee | null
  onClose: () => void
}

export default function SalaryChangeModal({ employee, onClose }: Props) {
  return (
    <Modal opened={!!employee} onClose={onClose} title="Change salary">
      {employee && <SalaryForm key={employee.id} employee={employee} onDone={onClose} />}
    </Modal>
  )
}

function SalaryForm({ employee, onDone }: { employee: Employee; onDone: () => void }) {
  const change = useChangeSalary()
  const form = useForm({
    initialValues: {
      salary: employee.salary as number | string,
      reason: '',
      effective_date: todayIso(),
    },
    validate: {
      salary: (v) =>
        positiveSalary(v) ?? (Number(v) === employee.salary ? 'Salary is unchanged' : null),
      reason: required('Reason'),
      effective_date: (v) =>
        !v ? 'Date is required' : v < employee.hire_date ? 'Cannot be before the hire date' : null,
    },
  })
  const next = Number(form.values.salary)
  const changed = !Number.isNaN(next) && next > 0 && next !== employee.salary

  const submit = form.onSubmit(async (v) => {
    try {
      await change.mutateAsync({
        id: employee.id,
        body: { salary: Number(v.salary), reason: v.reason, effective_date: v.effective_date },
      })
      notifications.show({ color: 'green', message: `Salary updated for ${employee.full_name}` })
      onDone()
    } catch {
      /* shown below */
    }
  })

  return (
    <form onSubmit={submit} noValidate>
      <Stack>
        <Text size="sm">
          {employee.full_name} · {employee.job_title} · current{' '}
          <b>{formatMoney(employee.salary, employee.currency)}</b>
        </Text>
        <NumberInput
          label={`New annual salary (${employee.currency})`}
          withAsterisk
          min={1}
          step={1000}
          thousandSeparator=","
          allowDecimal={false}
          data-autofocus
          {...form.getInputProps('salary')}
        />
        <Group gap="xs">
          {QUICK_RAISES.map((pct) => (
            <Button
              key={pct}
              size="compact-xs"
              variant="light"
              onClick={() => form.setFieldValue('salary', applyRaise(employee.salary, pct))}
            >
              +{pct}%
            </Button>
          ))}
          {changed && (
            <Text size="sm" c={next > employee.salary ? 'teal' : 'red'} ml="auto">
              {formatChange(employee.salary, next)} (
              {formatMoney(next - employee.salary, employee.currency)})
            </Text>
          )}
        </Group>
        <Autocomplete
          label="Reason"
          withAsterisk
          data={REASONS}
          placeholder="e.g. Annual review"
          {...form.getInputProps('reason')}
        />
        <TextInput
          label="Effective date"
          type="date"
          min={employee.hire_date}
          {...form.getInputProps('effective_date')}
        />
        {change.error && <Alert color="red">{change.error.message}</Alert>}
        <Group justify="flex-end">
          <Button variant="default" onClick={onDone}>
            Cancel
          </Button>
          <Button type="submit" loading={change.isPending}>
            Save salary
          </Button>
        </Group>
      </Stack>
    </form>
  )
}
