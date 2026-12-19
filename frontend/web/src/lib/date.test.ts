import { describe, expect, it } from "vitest";
import { daysBetweenISO, formatDateBR, formatDateTimeBR, monthLabel } from "./date";

describe("datas pt-BR", () => {
  it("formata data civil sem deslocar o dia por fuso", () => {
    expect(formatDateBR("2026-12-18")).toBe("18/12/2026");
    expect(formatDateBR("invalid")).toBe("—");
  });

  it("formata data e hora em UTC", () => {
    expect(formatDateTimeBR("2026-12-18T23:30:00Z")).toContain("18/12/2026");
  });

  it("calcula dias corridos entre datas", () => {
    expect(daysBetweenISO("2026-12-18", "2026-12-20")).toBe(2);
  });

  it("gera rótulo de mês por extenso", () => {
    expect(monthLabel(2026, 12)).toBe("dezembro de 2026");
  });
});
