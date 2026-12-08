import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { BrowserRouter } from "react-router-dom";
import { AxiosHeaders, type AxiosAdapter } from "axios";
import { afterEach, describe, expect, it } from "vitest";
import App from "./App";
import { api, clearApiCredentials } from "./api";

const application = {
  id: "app-1",
  name: "Checkout API",
  ownerEmail: "team@example.com",
  status: "ACTIVE" as const,
  createdAt: "2025-01-01T00:00:00Z",
};
const policy = {
  id: "policy-1",
  name: "Orders",
  algorithm: "TOKEN_BUCKET" as const,
  status: "ACTIVE" as const,
  limit: 100,
  windowSeconds: 60,
  capacity: 100,
  refillRate: 10,
  leakRate: 10,
  version: 1,
  updatedAt: "2025-01-01T00:00:00Z",
};

describe("management dashboard", () => {
  afterEach(() => {
    cleanup();
    clearApiCredentials();
    api.defaults.adapter = undefined;
  });

  it("shows a sign-in screen before protected data", () => {
    const queryClient = new QueryClient();
    render(
      <QueryClientProvider client={queryClient}>
        <BrowserRouter>
          <App />
        </BrowserRouter>
      </QueryClientProvider>,
    );

    expect(screen.getByRole("heading", { name: "Welcome back" })).toBeInTheDocument();
    expect(screen.getByLabelText("Email")).toBeInTheDocument();
    expect(screen.getByLabelText("Password")).toBeInTheDocument();
  });

  it("creates policy assignments and reveals newly issued credentials once", async () => {
    const environments = [{
      id: "environment-1",
      applicationId: application.id,
      name: "production",
      status: "ACTIVE" as const,
      createdAt: "2025-01-01T00:00:00Z",
    }];
    const assignments: object[] = [];
    const credentials: object[] = [];
    const adapter: AxiosAdapter = async (config) => {
      const url = config.url ?? "";
      const method = config.method?.toUpperCase();
      let data: unknown = {};
      if (method === "GET" && url === "/policies") data = [policy];
      else if (method === "GET" && url === "/applications") data = [application];
      else if (method === "GET" && url.endsWith("/environments")) data = environments;
      else if (method === "GET" && url.endsWith("/assignments")) data = assignments;
      else if (method === "GET" && url.endsWith("/credentials")) data = credentials;
      else if (method === "POST" && url.endsWith("/assignments")) {
        const request = JSON.parse(String(config.data));
        assignments.push({ id: "assignment-1", applicationId: application.id, ...request });
        data = assignments[assignments.length - 1];
      } else if (method === "POST" && url.endsWith("/credentials")) {
        const createdCredential = {
          id: "credential-1",
          name: JSON.parse(String(config.data)).name,
          keyPrefix: "secretpr",
          secret: "secret-private-once",
          createdAt: "2025-01-01T00:00:00Z",
        };
        data = createdCredential;
        credentials.push(createdCredential);
      }
      return { data, status: 200, statusText: "OK", headers: new AxiosHeaders(), config };
    };
    api.defaults.adapter = adapter;
    const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={queryClient}>
        <BrowserRouter>
          <App />
        </BrowserRouter>
      </QueryClientProvider>,
    );

    fireEvent.change(screen.getByLabelText("Email"), { target: { value: "team@example.com" } });
    fireEvent.change(screen.getByLabelText("Password"), { target: { value: "a-secure-password" } });
    fireEvent.click(screen.getByRole("button", { name: /sign in/i }));
    fireEvent.click(await screen.findByRole("link", { name: /applications/i }));
    fireEvent.click(await screen.findByRole("button", { name: "Environments" }));

    fireEvent.change(screen.getByLabelText("Policy"), { target: { value: policy.id } });
    fireEvent.change(screen.getByLabelText("Endpoint pattern"), { target: { value: "/api/orders/**" } });
    fireEvent.change(screen.getByLabelText("Key strategy"), { target: { value: "API_KEY" } });
    fireEvent.click(screen.getByRole("button", { name: /assign policy/i }));
    expect(await screen.findByText("/api/orders/** · All environments · API_KEY")).toBeInTheDocument();

    fireEvent.click(screen.getByText("Close", { selector: "button" }));
    fireEvent.click(await screen.findByRole("button", { name: "Credentials" }));
    fireEvent.change(screen.getByLabelText("Credential name"), { target: { value: "production key" } });
    fireEvent.click(screen.getByRole("button", { name: /^create$/i }));
    expect(await screen.findByText("secret-private-once")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Dismiss secret" }));
    await waitFor(() => expect(screen.queryByText("secret-private-once")).not.toBeInTheDocument());
  });
});
