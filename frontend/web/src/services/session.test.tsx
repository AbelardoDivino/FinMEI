import { describe, expect, it, vi } from "vitest";
import { render, screen, waitFor } from "@testing-library/react";
import { apiFetch } from "@/lib/api";
import { SessionProvider, useSession } from "./session";

const user = {
  id: "u1",
  name: "Renovado",
  email: "renovado@teste.com",
  taxRegime: "MEI" as const,
  accountStatus: "ACTIVE" as const,
};

vi.mock("@/lib/api", () => ({
  bootstrapCsrf: vi.fn().mockResolvedValue(undefined),
  apiFetch: vi.fn(async (path: string) => (path === "/auth/session" ? user : null)),
}));

function Harness() {
  const { user: current, loading } = useSession();
  return (
    <div>
      <span data-testid="loading">{String(loading)}</span>
      <span data-testid="user">{current?.name ?? "nenhum"}</span>
    </div>
  );
}

describe("SessionProvider", () => {
  it("usa /auth/session e deixa a renovação a cargo do backend", async () => {
    render(<SessionProvider><Harness /></SessionProvider>);

    await waitFor(() =>
      expect(screen.getByTestId("user")).toHaveTextContent("Renovado"),
    );
    expect(apiFetch).toHaveBeenCalledWith("/auth/session");
    expect(apiFetch).not.toHaveBeenCalledWith("/auth/refresh", { method: "POST" });
    expect(screen.getByTestId("loading")).toHaveTextContent("false");
  });
});
