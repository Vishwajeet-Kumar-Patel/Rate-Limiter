import { expect, test } from "@playwright/test";
import { createPolicy, registerAccount, uniqueValue } from "./helpers";

test("create, search, archive, and verify a policy", async ({ page }) => {
  await registerAccount(page);
  const policyName = await createPolicy(page, uniqueValue("e2e-policy"));

  await page.getByPlaceholder("Filter policies…").fill(policyName);
  const policyRow = page.getByRole("row").filter({ hasText: policyName });
  await expect(policyRow).toContainText("token bucket");
  await expect(policyRow).toContainText("25 / 60s");
  await policyRow.getByRole("button", { name: "Archive" }).click();
  await expect(policyRow).toContainText("archived");
  await expect(policyRow.getByRole("button", { name: "Archive" })).toBeDisabled();
});
