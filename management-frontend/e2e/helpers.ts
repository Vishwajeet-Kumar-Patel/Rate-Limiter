import { expect, type Page } from "@playwright/test";

export function uniqueValue(prefix: string) {
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
}

export async function registerAccount(page: Page) {
  const email = `${uniqueValue("e2e")}@example.test`;
  const password = "e2e-test-password-2026";

  await page.goto("/");
  await page.getByRole("button", { name: /create an account/i }).click();
  await page.getByLabel("Email").fill(email);
  await page.getByLabel("Password").fill(password);
  await page.getByRole("button", { name: /create account/i }).click();
  await expect(page.getByRole("heading", { name: "Overview" })).toBeVisible();

  return { email, password };
}

export async function createPolicy(page: Page, name = uniqueValue("e2e-policy")) {
  await page.getByRole("link", { name: /policies/i }).click();
  await page.getByRole("button", { name: /new policy/i }).click();
  await page.getByLabel("Policy name").fill(name);
  await page.getByLabel("Algorithm").selectOption("TOKEN_BUCKET");
  await page.getByLabel("Maximum requests").fill("25");
  await page.getByLabel("Window (seconds)").fill("60");
  await page.getByLabel("Capacity").fill("25");
  await page.getByLabel("Refill rate / second").fill("5");
  await page.locator("form.modal").getByRole("button", { name: "Create policy" }).click();
  await expect(page.getByRole("status").filter({ hasText: "Policy created" })).toBeVisible();
  await expect(page.getByRole("row").filter({ hasText: name })).toContainText("active");

  return name;
}
