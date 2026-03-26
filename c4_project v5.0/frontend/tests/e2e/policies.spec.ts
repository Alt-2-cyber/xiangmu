import { test, expect } from '@playwright/test'

test('policies: open version dialog and copy content button clickable', async ({ page }) => {
  await page.goto('/policies')
  await expect(page.getByText('策略名称')).toBeVisible()

  const versionBtn = page.getByRole('button', { name: '版本' }).first()
  await versionBtn.click()

  await expect(page.getByText('版本历史与回滚')).toBeVisible()
  const copyBtn = page.getByRole('button', { name: '复制版本内容' })
  await expect(copyBtn).toBeVisible()
  await copyBtn.click()
})
