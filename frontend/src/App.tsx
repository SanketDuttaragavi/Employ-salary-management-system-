import { AppShell, Center, Group, Loader, NavLink, Text, ThemeIcon } from '@mantine/core'
import { IconChartBar, IconCoin, IconUsers } from '@tabler/icons-react'
import { Navigate, Route, Routes, useLocation, useNavigate } from 'react-router-dom'
import EmployeesPage from './pages/EmployeesPage'
import { lazy, Suspense } from 'react'

// Charts (recharts) are only needed on the insights page: load them on demand.
const InsightsPage = lazy(() => import('./pages/InsightsPage'))

const NAV = [
  { to: '/employees', label: 'Employees', icon: IconUsers },
  { to: '/insights', label: 'Pay insights', icon: IconChartBar },
]

export default function App() {
  const { pathname } = useLocation()
  const navigate = useNavigate()
  return (
    <AppShell header={{ height: 56 }} navbar={{ width: 220, breakpoint: 'sm' }} padding="lg">
      <AppShell.Header>
        <Group h="100%" px="md" gap="xs">
          <ThemeIcon variant="light" size="lg">
            <IconCoin size={20} />
          </ThemeIcon>
          <Text fw={700}>ACME Salary Management</Text>
        </Group>
      </AppShell.Header>
      <AppShell.Navbar p="xs">
        {NAV.map(({ to, label, icon: Icon }) => (
          <NavLink
            key={to}
            label={label}
            leftSection={<Icon size={18} />}
            active={pathname.startsWith(to)}
            onClick={() => navigate(to)}
          />
        ))}
      </AppShell.Navbar>
      <AppShell.Main>
        <Routes>
          <Route path="/" element={<Navigate to="/employees" replace />} />
          <Route path="/employees" element={<EmployeesPage />} />
          <Route
            path="/insights"
            element={
              <Suspense
                fallback={
                  <Center p="xl">
                    <Loader />
                  </Center>
                }
              >
                <InsightsPage />
              </Suspense>
            }
          />
          <Route path="*" element={<Navigate to="/employees" replace />} />
        </Routes>
      </AppShell.Main>
    </AppShell>
  )
}
