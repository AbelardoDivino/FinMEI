import { describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { DemoProvider, sumReceived, useDemoData } from "./store";

function Harness() {
  const store = useDemoData();
  return (
    <div>
      <span data-testid="tx-count">{store.transactions.length}</span>
      <span data-testid="income">{sumReceived(store).income}</span>
      <span data-testid="consent-analytics">{String(store.consent.analytics)}</span>
      <span data-testid="user">{store.user ? "sim" : "nao"}</span>
      <button onClick={() => store.markReceivableReceived("demo-rec-1")}>receber</button>
      <button onClick={() => store.setConsent("analytics", true)}>consentir</button>
      <button onClick={() => store.signOut()}>sair</button>
    </div>
  );
}

describe("provedor de demonstração", () => {
  it("não duplica entrada ao marcar recebível como recebido duas vezes", async () => {
    const user = userEvent.setup();
    render(<DemoProvider><Harness /></DemoProvider>);

    expect(screen.getByTestId("tx-count")).toHaveTextContent("5");
    await user.click(screen.getByRole("button", { name: "receber" }));
    expect(screen.getByTestId("tx-count")).toHaveTextContent("6");
    await user.click(screen.getByRole("button", { name: "receber" }));
    expect(screen.getByTestId("tx-count")).toHaveTextContent("6");
  });

  it("não conta recebível pendente como receita recebida", () => {
    render(<DemoProvider><Harness /></DemoProvider>);
    // R$ 1.200 + R$ 800 recebidos; R$ 450 a receber NÃO entra.
    expect(screen.getByTestId("income")).toHaveTextContent("2000.00");
  });

  it("consentimentos opcionais começam desativados", () => {
    render(<DemoProvider><Harness /></DemoProvider>);
    expect(screen.getByTestId("consent-analytics")).toHaveTextContent("false");
  });

  it("logout remove dados privados da interface", async () => {
    const user = userEvent.setup();
    render(<DemoProvider><Harness /></DemoProvider>);
    await user.click(screen.getByRole("button", { name: "sair" }));
    expect(screen.getByTestId("user")).toHaveTextContent("nao");
    expect(screen.getByTestId("tx-count")).toHaveTextContent("0");
  });
});
