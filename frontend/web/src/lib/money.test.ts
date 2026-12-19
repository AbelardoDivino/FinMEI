import { describe, expect, it } from "vitest";
import {
  add,
  compare,
  formatBRL,
  fromCents,
  isPositive,
  isZero,
  negate,
  subtract,
  toCents,
} from "./money";

describe("money (precisão decimal sem float)", () => {
  it("converte strings decimais para centavos exatos", () => {
    expect(toCents("0.01")).toBe(1n);
    expect(toCents("1234.56")).toBe(123456n);
    expect(toCents("-50.10")).toBe(-5010n);
    expect(toCents("7")).toBe(700n);
  });

  it("rejeita valores com mais de duas casas decimais", () => {
    expect(() => toCents("1.234")).toThrow(/inválido/);
    expect(() => toCents("abc")).toThrow(/inválido/);
  });

  it("soma e subtrai sem erro de ponto flutuante", () => {
    expect(add("0.10", "0.20")).toBe("0.30");
    expect(subtract("1000.00", "0.01")).toBe("999.99");
    expect(add("1234567890123.45", "0.01")).toBe("1234567890123.46");
  });

  it("compara, nega e detecta zero/positivo", () => {
    expect(compare("1.00", "0.99")).toBe(1);
    expect(compare("1.00", "1.00")).toBe(0);
    expect(negate("10.00")).toBe("-10.00");
    expect(isZero("0.00")).toBe(true);
    expect(isPositive("0.01")).toBe(true);
    expect(isPositive("0.00")).toBe(false);
  });

  it("formata BRL com agrupamento e sinal", () => {
    expect(formatBRL("1234.56")).toBe("R$ 1.234,56");
    expect(formatBRL("0.00")).toBe("R$ 0,00");
    expect(formatBRL("-50.10")).toBe("-R$ 50,10");
    expect(formatBRL("10.00", { sign: true })).toBe("+R$ 10,00");
  });

  it("faz ida e volta centavos <-> decimal", () => {
    expect(fromCents(123456n)).toBe("1234.56");
    expect(fromCents(-1n)).toBe("-0.01");
  });
});
