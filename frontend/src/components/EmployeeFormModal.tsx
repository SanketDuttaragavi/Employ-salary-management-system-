import {
  Alert,
  Autocomplete,
  Button,
  Group,
  Modal,
  NumberInput,
  Select,
  Stack,
  TextInput,
} from '@mantine/core'
import { useForm } from '@mantine/form'
import { notifications } from '@mantine/notifications'
import { useCreateEmployee, useMeta, useUpdateEmployee } from '../api/hooks'
import type { Employee, EmployeeInput, EmployeeUpdate } from '../api/types'
import { email, notInFuture, positiveSalary, required, todayIso } from '../lib/validation'

interface Props {
  opened: boolean
  onClose: () => void
  /** When given the modal edits this employee, otherwise it creates one. */
  employee?: Employee | null
}

type FormValues = Omit<EmployeeInput, 'salary'> & { salary: number | string }

const empty: FormValues = {
  full_name: '',
  email: '',
  job_title: '',
  department: '',
  country: '',
  salary: '',
  hire_date: '',
}

export default function EmployeeFormModal({ opened, onClose, employee }: Props) {
  // Remount per employee so initial values are fresh.
  return (
    <Modal
      opened={opened}
      onClose={onClose}
      title={employee ? `Edit ${employee.full_name}` : 'Add employee'}
      size="lg"
    >
      {opened && <EmployeeForm key={employee?.id ?? 'new'} employee={employee} onDone={onClose} />}
    </Modal>
  )
}

function EmployeeForm({ employee, onDone }: { employee?: Employee | null; onDone: () => void }) {
  const meta = useMeta()
  const create = useCreateEmployee()
  const update = useUpdateEmployee()
  const isEdit = !!employee
  const currencyOf = (code: string) => meta.data?.countries.find((c) => c.code === code)?.currency

  const form = useForm<FormValues>({
    initialValues: employee
      ? {
          full_name: employee.full_name,
          email: employee.email,
          job_title: employee.job_title,
          department: employee.department,
          country: employee.country,
          salary: employee.salary,
          hire_date: employee.hire_date,
        }
      : empty,
    validate: {
      full_name: required('Name'),
      email: (v) => required('Email')(v) ?? email(v),
      job_title: required('Job title'),
      department: required('Department'),
      country: required('Country'),
      salary: (v, values) => (salaryEditable(values) ? positiveSalary(v) : null),
      hire_date: notInFuture(todayIso()),
    },
  })

  const newCurrency = currencyOf(form.values.country)
  // In edit mode, salary is only editable here when a relocation changes the currency;
  // otherwise it goes through "Change salary" so that a reason is recorded.
  const currencyChanges = isEdit && !!newCurrency && newCurrency !== employee!.currency
  function salaryEditable(values: FormValues) {
    return !isEdit || currencyOf(values.country) !== employee!.currency
  }

  const mutation = isEdit ? update : create
  const submit = form.onSubmit(async (values) => {
    try {
      if (isEdit) {
        const body: EmployeeUpdate = {}
        for (const k of Object.keys(values) as (keyof FormValues)[]) {
          if (k !== 'salary' && values[k] !== employee![k]) Object.assign(body, { [k]: values[k] })
        }
        if (currencyChanges) body.salary = Number(values.salary)
        await update.mutateAsync({ id: employee!.id, body })
        notifications.show({ color: 'green', message: `${values.full_name} updated` })
      } else {
        const created = await create.mutateAsync({ ...values, salary: Number(values.salary) })
        notifications.show({
          color: 'green',
          message: `${created.full_name} added as ${created.employee_code}`,
        })
      }
      onDone()
    } catch {
      /* error rendered below from mutation.error */
    }
  })

  const countryOptions = (meta.data?.countries ?? []).map((c) => ({
    value: c.code,
    label: `${c.name} (${c.currency})`,
  }))

  return (
    <form onSubmit={submit} noValidate>
      <Stack>
        <Group grow align="flex-start">
          <TextInput label="Full name" withAsterisk {...form.getInputProps('full_name')} />
          <TextInput label="Work email" withAsterisk {...form.getInputProps('email')} />
        </Group>
        <Group grow align="flex-start">
          <Autocomplete
            label="Job title"
            withAsterisk
            data={meta.data?.job_titles ?? []}
            {...form.getInputProps('job_title')}
          />
          <Autocomplete
            label="Department"
            withAsterisk
            data={meta.data?.departments ?? []}
            {...form.getInputProps('department')}
          />
        </Group>
        <Group grow align="flex-start">
          <Select
            label="Country"
            withAsterisk
            searchable
            data={countryOptions}
            {...form.getInputProps('country')}
          />
          <TextInput
            label="Hire date"
            type="date"
            withAsterisk
            max={todayIso()}
            {...form.getInputProps('hire_date')}
          />
        </Group>
        {(!isEdit || currencyChanges) && (
          <NumberInput
            label={`Annual salary${newCurrency ? ` (${newCurrency})` : ''}`}
            description={
              currencyChanges
                ? `Moving to a ${newCurrency} country: enter the new salary in ${newCurrency}. It will be recorded as a relocation.`
                : 'Base annual salary in the local currency of the country.'
            }
            withAsterisk
            min={1}
            step={1000}
            thousandSeparator=","
            allowDecimal={false}
            {...form.getInputProps('salary')}
          />
        )}
        {mutation.error && (
          <Alert color="red" title="Could not save">
            {mutation.error.message}
          </Alert>
        )}
        <Group justify="flex-end">
          <Button variant="default" onClick={onDone}>
            Cancel
          </Button>
          <Button type="submit" loading={mutation.isPending}>
            {isEdit ? 'Save changes' : 'Add employee'}
          </Button>
        </Group>
      </Stack>
    </form>
  )
}
