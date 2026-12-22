import { expect, test } from "@playwright/test";
import { createPolicy, registerAccount, uniqueValue } from "./helpers";

test("register an app, add environment, assign policy, issue and revoke credential", async ({ page }) => {
  const account = await registerAccount(page);
  const policyName = await createPolicy(page);
  const applicationName = uniqueValue("e2e-app");
  const environmentName = uniqueValue("staging");
  const credentialName = uniqueValue("e2e-key");
  const endpointPattern = "/api/e2e/**";

  await page.getByRole("link", { name: /applications/i }).click();
  await page.locator(".page-heading").getByRole("button", { name: "Register application" }).click();
  await page.getByLabel("Application name").fill(applicationName);
  await page.getByLabel("Owner email").fill(account.email);
  await page.getByRole("button", { name: /register application/i }).last().click();
  await expect(page.getByRole("status").filter({ hasText: "Application created" })).toBeVisible();
  const applicationRow = page.getByRole("row").filter({ hasText: applicationName });
  await expect(applicationRow).toBeVisible();

  await applicationRow.getByRole("button", { name: "Environments" }).click();
  await page.getByLabel("New environment").fill(environmentName);
  await page.getByRole("button", { name: "Add" }).click();
  await expect(page.locator(".app-list").getByText(environmentName, { exact: true })).toBeVisible();

  await page.getByLabel("Policy").selectOption({ label: policyName });
  await page.getByRole("combobox").nth(1).selectOption({ label: environmentName });
  await page.getByLabel("Endpoint pattern").fill(endpointPattern);
  await page.getByLabel("Key strategy").fill("API_KEY");
  await page.getByRole("button", { name: /assign policy/i }).click();
  const assignment = page.getByText(`${endpointPattern} · ${environmentName} · API_KEY`);
  await expect(assignment).toBeVisible();

  await page.getByRole("button", { name: "Remove" }).click();
  await expect(assignment).toHaveCount(0);
  await page.getByRole("button", { name: "Close" }).last().click();

  await applicationRow.getByRole("button", { name: "Credentials" }).click();
  await page.getByLabel("Credential name").fill(credentialName);
  await page.getByRole("button", { name: /^create$/i }).click();
  await expect(page.getByText("Copy this secret now")).toBeVisible();
  const secret = await page.locator(".secret-notice code").textContent();
  expect(secret).toBeTruthy();
  await page.getByRole("button", { name: "Dismiss secret" }).click();
  await expect(page.getByText("Copy this secret now")).toHaveCount(0);

  const credentialRow = page.locator(".app-row").filter({ hasText: credentialName });
  await expect(credentialRow).toContainText("active");
  await credentialRow.getByRole("button", { name: "Revoke" }).click();
  await expect(credentialRow).toContainText("revoked");
  await expect(credentialRow.getByRole("button", { name: "Revoke" })).toHaveCount(0);
});
