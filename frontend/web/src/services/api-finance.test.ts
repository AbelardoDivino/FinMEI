import { beforeEach, describe, expect, it, vi } from "vitest";
import { renderHook, waitFor } from "@testing-library/react";
import { apiFetch } from "@/lib/api";
import { createTransaction, deleteTransaction, updateTransaction, useTransactions } from "./api-finance";

vi.mock("@/lib/api", () => ({
  apiFetch: vi.fn(),
}));

const mockedFetch = vi.mocked(apiFetch);

const payload = {
  type: "INCOME" as const,
  description: "Serviço",
  amount: "150.00",
  categoryId: "cat1",
  status: "RECEIVED" as const,
  transactionDate: "2026-12-22",
};

describe("api-finance — fluxo de movimentações", () => {
  beforeEach(() => {
    mockedFetch.mockReset();
  });

  it("envia filtros de tipo, status, categoria e período na consulta", async () => {
    mockedFetch.mockResolvedValue({ items: [], totalElements: 0, totalPages: 1 } as never);

    renderHook(() => useTransactions({
      type: "EXPENSE",
      status: "PAID",
      categoryId: "cat1",
      from: "2026-12-01",
      to: "2026-12-31",
      page: 2,
      size: 8,
    }));

    await waitFor(() => expect(mockedFetch).toHaveBeenCalled());
    const path = String(mockedFetch.mock.calls[0][0]);
    expect(path).toContain("type=EXPENSE");
    expect(path).toContain("status=PAID");
    expect(path).toContain("categoryId=cat1");
    expect(path).toContain("from=2026-12-01");
    expect(path).toContain("to=2026-12-31");
    expect(path).toContain("page=2");
    expect(path).toContain("size=8");
  });

  it("não envia filtros vazios ou ALL", async () => {
    mockedFetch.mockResolvedValue({ items: [], totalElements: 0, totalPages: 1 } as never);

    renderHook(() => useTransactions({ type: "ALL", status: "ALL", categoryId: "ALL" }));

    await waitFor(() => expect(mockedFetch).toHaveBeenCalled());
    const path = String(mockedFetch.mock.calls[0][0]);
    expect(path).not.toContain("type=");
    expect(path).not.toContain("status=");
    expect(path).not.toContain("categoryId=");
    expect(path).not.toContain("from=");
  });

  it("cria, atualiza e exclui movimentação pelos métodos e rotas corretos", async () => {
    mockedFetch.mockResolvedValue({} as never);

    await createTransaction(payload);
    expect(mockedFetch).toHaveBeenNthCalledWith(1, "/transactions", {
      method: "POST",
      body: JSON.stringify(payload),
    });

    await updateTransaction("tx1", payload);
    expect(mockedFetch).toHaveBeenNthCalledWith(2, "/transactions/tx1", {
      method: "PUT",
      body: JSON.stringify(payload),
    });

    await deleteTransaction("tx1");
    expect(mockedFetch).toHaveBeenNthCalledWith(3, "/transactions/tx1", {
      method: "DELETE",
    });
  });
});
