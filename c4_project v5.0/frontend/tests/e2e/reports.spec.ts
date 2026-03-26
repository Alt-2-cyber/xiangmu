import { test, expect } from '@playwright/test'

test('reports: polling toggle and status visible', async ({ page }) => {
  await page.goto('/reports')
  await expect(page.getByRole('main').getByText('报表中心')).toBeVisible()

  const toggle = page.locator('.el-switch').first()
  await toggle.click()

  await expect(page.getByRole('main').getByText(/运行中|已暂停/)).toBeVisible()
  await page.getByRole('button', { name: '生成报表' }).click()
  await expect(page.getByRole('main').getByText('running')).toBeVisible()
})
