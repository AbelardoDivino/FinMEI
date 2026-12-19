import { describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import { Field, MetricCard, StatusBadge } from "./index";

describe("componentes de UI", () => {
  it("não exibe valor inventado quando o indicador está indisponível", () => {
    render(
      <MetricCard
        title="Salário virtual"
        indicator={{ available: false, value: null, note: "Requer backend." }}
      />,
    );
    expect(screen.getByLabelText("Salário virtual: indisponível")).toBeInTheDocument();
    expect(screen.getByText("Requer backend.")).toBeInTheDocument();
  });

  it("formata indicador disponível em BRL", () => {
    render(
      <MetricCard title="Entradas" indicator={{ available: true, value: "1234.50" }} />,
    );
    expect(screen.getByText("R$ 1.234,50")).toBeInTheDocument();
  });

  it("associa erro de campo ao input", () => {
    render(
      <Field label="Valor" htmlFor="valor" error="Obrigatório">
        <input id="valor" aria-invalid aria-describedby="valor-error" />
      </Field>,
    );
    expect(screen.getByRole("alert")).toHaveTextContent("Obrigatório");
    expect(screen.getByLabelText("Valor")).toHaveAttribute("aria-invalid");
  });

  it("usa rótulos legíveis para status", () => {
    render(<StatusBadge status="TO_RECEIVE" />);
    expect(screen.getByText("A receber")).toBeInTheDocument();
  });
});
