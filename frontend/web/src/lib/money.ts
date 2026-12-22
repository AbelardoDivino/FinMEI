/**
 * Utilitários monetários.
 *
 * Regra: NUNCA usar `number`/float para cálculo financeiro.
 * Valores são transportados como strings decimais ("1234.56") e
 * convertidos para centavos inteiros (BigInt) antes de qualquer operação.
 */

export type Decimal = string;

const DECIMAL_PATTERN = /^-?\d+(?:\.\d{1,2})?$/;

/** Converte uma string decimal em centavos inteiros, sem ponto flutuante. */
export function toCents(value: Decimal | number): bigint {
  if (typeof value === "number") {
    if (!Number.isFinite(value)) throw new Error("Valor numérico inválido");
    // Números são aceitos apenas para integração com APIs legadas;
    // arredondamos com base na representação decimal textual.
    return toCents(value.toFixed(2));
  }
  // A interface usa separador de vírgula (pt-BR); normalizamos para o formato
  // decimal canônico antes devalidar e converter para centavos.
  const raw = value.trim().replace(",", ".");
  if (!DECIMAL_PATTERN.test(raw)) {
    throw new Error("Valor monetário inválido. Use até duas casas decimais.");
  }
  const negative = raw.startsWith("-");
  const unsigned = negative ? raw.slice(1) : raw;
  const [integer, fraction = ""] = unsigned.split(".");
  const centsPart = (fraction + "00").slice(0, 2);
  const cents = BigInt(integer) * 100n + BigInt(centsPart);
  return negative ? -cents : cents;
}

/** Converte centavos inteiros de volta para string decimal. */
export function fromCents(cents: bigint): Decimal {
  const negative = cents < 0n;
  const absolute = negative ? -cents : cents;
  const integer = absolute / 100n;
  const fraction = absolute % 100n;
  const sign = negative ? "-" : "";
  return `${sign}${integer}.${fraction.toString().padStart(2, "0")}`;
}

/** Soma decimal segura. */
export function add(a: Decimal, b: Decimal): Decimal {
  return fromCents(toCents(a) + toCents(b));
}

/** Subtração decimal segura. */
export function subtract(a: Decimal, b: Decimal): Decimal {
  return fromCents(toCents(a) - toCents(b));
}

/** Negação decimal segura. */
export function negate(a: Decimal): Decimal {
  return fromCents(-toCents(a));
}

/** Comparação decimal segura: -1 (a<b), 0 (a==b), 1 (a>b). */
export function compare(a: Decimal, b: Decimal): -1 | 0 | 1 {
  const x = toCents(a);
  const y = toCents(b);
  return x < y ? -1 : x > y ? 1 : 0;
}

export function isPositive(a: Decimal): boolean {
  return toCents(a) > 0n;
}

export function isZero(a: Decimal): boolean {
  return toCents(a) === 0n;
}

/** Agrupa os dígitos inteiros com ponto de milhar, sem usar Number. */
function groupThousands(digits: string): string {
  return digits.replace(/\B(?=(\d{3})+(?!\d))/g, ".");
}

/** Formata como BRL usando apenas aritmética de strings/BigInt. */
export function formatBRL(value: Decimal, options?: { sign?: boolean }): string {
  const cents = toCents(value);
  const negative = cents < 0n;
  const absolute = negative ? -cents : cents;
  const integer = (absolute / 100n).toString();
  const fraction = (absolute % 100n).toString().padStart(2, "0");
  const sign = negative ? "-" : options?.sign ? "+" : "";
  return `${sign}R$ ${groupThousands(integer)},${fraction}`;
}

/** Formata centavos diretamente, evitando conversões desnecessárias. */
export function formatBRLCents(cents: bigint, options?: { sign?: boolean }): string {
  return formatBRL(fromCents(cents), options);
}

/** Máscara simples para input: aceita dígitos e vírgula/ponto como separador. */
export function normalizeDecimalInput(input: string): Decimal {
  const cleaned = input.replace(/[^\d,.-]/g, "").replace(",", ".");
  const negative = cleaned.startsWith("-");
  const digits = cleaned.replace(/[^\d.]/g, "");
  const parts = digits.split(".");
  const integer = parts[0] || "0";
  const fraction = (parts[1] ?? "").slice(0, 2);
  const result = `${negative ? "-" : ""}${integer}${fraction ? "." + fraction : ""}`;
  return toCents(result).toString().includes("-") ? fromCents(toCents(result)) : result;
}
