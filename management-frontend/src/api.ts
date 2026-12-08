import axios from "axios";

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL ?? "/api/v1",
  headers: { "Content-Type": "application/json" },
});

export interface Policy {
  id: string;
  name: string;
  algorithm: "TOKEN_BUCKET" | "SLIDING_WINDOW" | "LEAKY_BUCKET";
  status: "ACTIVE" | "DISABLED" | "ARCHIVED";
  limit: number;
  windowSeconds: number;
  capacity: number;
  refillRate: number;
  leakRate: number;
  version: number;
  updatedAt: string;
}

export interface ManagedApplication {
  id: string;
  name: string;
  ownerEmail: string;
  status: "ACTIVE" | "DISABLED";
  createdAt: string;
}

export interface ManagedEnvironment {
  id: string;
  applicationId: string;
  name: string;
  status: "ACTIVE" | "DISABLED";
  createdAt: string;
}

export interface PolicyAssignment {
  id: string;
  applicationId: string;
  environmentId: string | null;
  policyId: string;
  endpointPattern: string;
  keyStrategy: string;
  createdAt: string;
}

export interface ApiCredential {
  id: string;
  name: string;
  keyPrefix: string;
  createdAt: string;
  revokedAt: string | null;
}

export interface CreatedApiCredential {
  id: string;
  name: string;
  keyPrefix: string;
  createdAt: string;
  secret: string;
}

export function setApiCredentials(email: string, password: string) {
  api.defaults.auth = { username: email, password };
}

export function clearApiCredentials() {
  delete api.defaults.auth;
}
