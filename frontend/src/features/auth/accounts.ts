import { AuthCredentials } from "../../api/http/httpClient";

export const demoAccounts: Record<"user1" | "admin", AuthCredentials> = {
  user1: {
    username: "user1",
    password: "password",
    role: "USER"
  },
  admin: {
    username: "admin",
    password: "password",
    role: "ADMIN"
  }
};

export type DemoAccountKey = keyof typeof demoAccounts;

export const DEMO_ACCOUNT_STORAGE_KEY = "ai-ticket-triage-account";
