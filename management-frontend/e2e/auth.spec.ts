import { expect, test } from "@playwright/test";
import { registerAccount } from "./helpers";

test("register, sign out, reject a bad password, and sign in again", async ({ page }) => {
  const account = await registerAccount(page);

  await expect(page.getByText("Connected to management API")).toBeVisible();
  await page.getByRole("button", { name: new RegExp(account.email) }).click();
  await page.getByRole("button", { name: /already registered\? sign in/i }).click();
  await expect(page.getByRole("heading", { name: "Welcome back" })).toBeVisible();

  await page.getByLabel("Email").fill(account.email);
  await page.getByLabel("Password").fill("incorrect-password");
  await page.getByRole("button", { name: /sign in/i }).click();
  await expect(page.getByText("Could not sign in. Check your account and API availability.")).toBeVisible();

  await page.getByLabel("Password").fill(account.password);
  await page.getByRole("button", { name: /sign in/i }).click();
  await expect(page.getByRole("heading", { name: "Overview" })).toBeVisible();
});
